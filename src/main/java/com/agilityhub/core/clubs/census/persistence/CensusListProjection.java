package com.agilityhub.core.clubs.census.persistence;

import com.agilityhub.core.platform.application.ClubConfigService;
import com.agilityhub.core.clubs.followup.application.AttachmentService;
import com.agilityhub.core.shared.application.*;
import com.agilityhub.core.shared.application.lists.*;
import com.agilityhub.core.shared.domain.TenantEntity;
import com.agilityhub.core.shared.persistence.TenantRepository;
import java.util.*;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Repository;

/** Census list projection over the Member/Dog aggregate schema. Every join binds clubId. */
@Repository
public class CensusListProjection extends TenantRepository<CensusListProjection.Projection> {
    public record Projection(String id, String clubId) implements TenantEntity { }
    private final ClubConfigService configs;
    private final ClubClock clock;
    private final AttachmentService attachments;
    public CensusListProjection(MongoTemplate mongo, ClubConfigService configs, ClubClock clock, AttachmentService attachments) {
        super(mongo, Projection.class); this.configs = configs; this.clock = clock; this.attachments = attachments;
    }
    public ListDataset dataset(ListDefinition definition, boolean members, boolean admin) {
        var stages = members ? memberStages() : dogStages(true);
        // AUTHZ-02 (S03 R-03-31): an INSTRUCTOR's members are the ACTIVE and PENDING ones, for the page, the counts and the filter
        // values alike; first, so that no ex-member reaches a join.
        if (members && !admin) {
            stages.addFirst(new Document("$match", new Document("status", new Document("$in", com.agilityhub.core.clubs.census.domain.CensusRules.INSTRUCTOR_VISIBLE_STATUSES))));
        }
        Map<String, Object> fields = members ? memberFields(admin) : dogFields();
        fields.keySet().retainAll(definition.fields());
        var dataset = new ListDataset(definition, members ? "members" : "dogs", stages, fields, members ? Set.of() : Set.of("freeTraining.override"), this::label, this::signPhotos);
        // S03 R-03-24 (E5-T29 round 2, review #3): the dogs export's «Titular» cell is the owner's full name; the list keeps the owner object.
        return members ? dataset : dataset.withExportProjection(Map.of("owner", "$owner.fullName"));
    }
    private List<Document> memberStages() {
        var stages = new ArrayList<Document>();
        stages.add(dateFields("birthDate", "leaveDate", "nextInvoiceDate"));
        // R-04-06 (E38, INC-33): a pending readmission is listed with what it submitted, as D2 and N-01 show it: the name, the
        // payment method («Compte no informat») and an image consent entry it brings; the LEFT record's values otherwise.
        Object readmission = expr("$and", expr("$eq", "$status", "PENDING"), expr("$ne", fallback("$readmissionRequest", null), null));
        stages.add(new Document("$set", new Document("firstName", condition(readmission, "$readmissionRequest.submitted.firstName", "$firstName"))
                .append("lastName1", condition(readmission, "$readmissionRequest.submitted.lastName1", "$lastName1"))
                .append("lastName2", condition(readmission, "$readmissionRequest.submitted.lastName2", "$lastName2"))
                .append("paymentMethod", condition(readmission, "$readmissionRequest.submitted.paymentMethod", "$paymentMethod"))
                .append("submittedImage", condition(readmission, expr("$arrayElemAt", new Document("$filter", new Document("input", fallback("$readmissionRequest.submitted.consents", List.of()))
                        .append("as", "entry").append("cond", expr("$eq", "$$entry.type", "IMAGE_USE"))), -1), "$$REMOVE"))));
        if (configs.get(TenantContext.require()).modules().contains(com.agilityhub.core.platform.application.Module.INACTIVITY)) {
            String month = java.time.YearMonth.from(clock.today(TenantContext.require())).toString();
            stages.add(join("inactivity_periods", "$_id", "memberId", "inactivity", List.of(
                    new Document("$match", new Document("fromMonth", new Document("$lte", month)).append("state", new Document("$in", List.of("APPROVED", "ACTIVE")))
                            .append("$or", List.of(new Document("toMonth", null), new Document("toMonth", new Document("$gte", month))))))));

        }
        stages.add(join("leave_requests", "$leaveRequestId", "_id", "plannedLeave", List.of()));
        stages.add(join("leave_requests", "$_id", "memberId", "pendingLeaves", List.of(new Document("$match", new Document("state", "PENDING")))));
        if (configs.get(TenantContext.require()).modules().contains(com.agilityhub.core.platform.application.Module.INACTIVITY)) {
            stages.add(join("inactivity_periods", "$_id", "memberId", "pendingInactivity", List.of(new Document("$match", new Document("state", "REQUESTED")))));
        } else { stages.add(new Document("$set", new Document("pendingInactivity", List.of()))); }
        Object endMonth = expr("$arrayElemAt", fallback("$inactivity.toMonth", List.of()), 0);
        Object end = new Document("$dateToString", new Document("date", new Document("$dateSubtract", new Document("startDate", new Document("$dateAdd", new Document("startDate", new Document("$dateFromString", new Document("dateString", expr("$concat", endMonth, "-01")).append("onNull", null)))
                .append("unit", "month").append("amount", 1))).append("unit", "day").append("amount", 1))).append("format", "%Y-%m-%d").append("onNull", null));
        stages.add(new Document("$set", new Document("inactivityUntil", end).append("leaveSource", fallback(expr("$arrayElemAt", "$plannedLeave.source", 0), condition(expr("$ne", fallback("$leaveDate", null), null), "MIGRATED", null)))
                .append("hasPendingRequest", expr("$or", expr("$gt", expr("$size", "$pendingLeaves"), 0), expr("$gt", expr("$size", "$pendingInactivity"), 0)))));
        var dogs = dogStages(false);
        // E38 (E3-T17): the reused dog of a pending readmission shows its submitted name.
        dogs.add(new Document("$set", new Document("name", condition(expr("$and", expr("$eq", "$status", "PENDING"), expr("$ne", fallback("$readmissionRequest", null), null)),
                fallback("$readmissionRequest.submitted.name", "$name"), "$name"))));
        stages.add(join("dogs", "$_id", "memberId", "dogs", dogs));
        stages.add(join("plans", "$planId", "_id", "plan", List.of()));
        stages.add(join("family_groups", "$familyGroupId", "_id", "familyGroup", List.of()));
        stages.add(join("memberships", "$_id", "memberId", "membership", List.of()));
        stages.add(new Document("$set", new Document("fullName", fullName("$"))
                .append("lastName", expr("$concat", fallback("$lastName1", ""), " ", fallback("$lastName2", "")))
                .append("plan", expr("$arrayElemAt", "$plan", 0)).append("familyGroup", expr("$arrayElemAt", "$familyGroup", 0))
                .append("roles", fallback(expr("$arrayElemAt", "$membership.roles", 0), List.of()))
                .append("hasPendingDocuments", expr("$in", true, "$dogs.hasPendingDocuments"))
                .append("displayStatus", memberStatus())));
        Object ledger=new Document("$isArray","$consents");
        Object latestImage=expr("$arrayElemAt",new Document("$filter",new Document("input","$consents").append("as","consent").append("cond",expr("$eq","$$consent.type","IMAGE_USE"))),-1);
        stages.add(new Document("$set",new Document("consents",new Document("$cond",List.of(ledger,new Document("imageRights",latestImage),fallback("$consents",new Document()))))
                .append("pendingDogs",new Document("$filter",new Document("input","$dogs").append("as","dog").append("cond",expr("$eq","$$dog.status","PENDING"))))));
        stages.add(new Document("$set",new Document("consents.imageRights",new Document("$cond",java.util.Arrays.asList(expr("$ne",fallback("$submittedImage",null),null),"$submittedImage","$consents.imageRights")))));
        stages.add(new Document("$set", new Document("consents.imageRights.granted", ConsentProjection.granted("$consents.imageRights"))
                .append("consents.imageRights.at", fallback("$consents.imageRights.at", "$consents.imageRights.acceptedAt"))));
        // S04 §3 (E3-T10): an add-dog submission keeps its block on its dog. For an ACTIVE member the signup of the list (its
        // `submittedAt`, its READMISSION warning) is the oldest pending dog's block; the public signup otherwise.
        Object oldestPending=expr("$arrayElemAt",new Document("$sortArray",new Document("input",fallback("$pendingDogs.signup",List.of())).append("sortBy",new Document("submittedAt",1))),0);
        stages.add(new Document("$set",new Document("signup",new Document("$cond",List.of(expr("$and",expr("$eq","$status","ACTIVE"),expr("$gt",expr("$size","$pendingDogs"),0)),
                fallback(oldestPending,"$signup"),"$signup")))));
        stages.add(join("upfront_payments","$_id","memberId","signupPayments",List.of()));
        stages.add(new Document("$set",new Document("signupPending",expr("$in","PENDING","$dogs.status"))));
        var warnings=new ArrayList<Object>();
        warnings.add(new Document("$cond",List.of(expr("$ne",fallback("$consents.imageRights.granted",false),true),List.of("NO_IMAGE_CONSENT"),List.of())));
        warnings.add(new Document("$cond",List.of(expr("$in",true,"$pendingDogs.hasPendingDocuments"),List.of("DOCUMENT_PENDING"),List.of())));
        var config=configs.get(TenantContext.require());
        if(config.modules().contains(com.agilityhub.core.platform.application.Module.BILLING)) {
            // R-04-18 (E3-T10): a migrated SEPA member has only `ibanLast4` (the IBAN is encrypted); it is not «Compte no informat».
            warnings.add(new Document("$cond",List.of(expr("$and",expr("$eq","$paymentMethod.type","SEPA_DD"),expr("$eq",fallback("$paymentMethod.iban",""),""),
                    expr("$eq",fallback("$paymentMethod.ibanLast4",""),"")),List.of("ACCOUNT_NOT_PROVIDED"),List.of())));
            Object unpaid=new Document("$filter",new Document("input","$signupPayments").append("as","payment").append("cond",expr("$and",expr("$in","$$payment.status",List.of("DUE","PARTIAL","CHECKOUT_PENDING")),expr("$in","$$payment.dogId","$pendingDogs._id"))));
            warnings.add(new Document("$cond",List.of(expr("$gt",expr("$size",unpaid),0),List.of("UPFRONT_UNPAID"),List.of())));
        }
        if(config.modules().contains(com.agilityhub.core.platform.application.Module.FAMILY_GROUP)) warnings.add(new Document("$cond",List.of(expr("$eq","$familyGroupClaim.status","NOT_FOUND_PENDING"),List.of("FAMILY_HOLDER_NOT_FOUND"),List.of())));
        warnings.add(new Document("$cond",List.of(expr("$eq","$signup.readmission",true),List.of("READMISSION"),List.of())));
        stages.add(new Document("$set",new Document("warnings",new Document("$cond",List.of("$signupPending",new Document("$concatArrays",warnings),List.of())))));
        return stages;
    }
    private List<Document> dogStages(boolean owner) {
        var stages = new ArrayList<Document>();
        stages.add(dateFields("birthDate"));
        stages.add(join("levels", "$levelId", "_id", "level", List.of()));
        stages.add(join("dog_documents", "$_id", "dogId", "documents", List.of()));
        stages.add(new Document("$set", new Document("level", expr("$arrayElemAt", "$level", 0))
                .append("licenses", fallback("$licenses", List.of()))
                .append("pendingDocuments", new Document("$setDifference", List.of(requiredDocumentTypes(),
                        map(new Document("$filter", new Document("input", "$documents").append("as", "doc")
                                .append("cond", expr("$eq", "$$doc.state", "RECEIVED"))), "doc", "$$doc.type"))))));
        var config = configs.get(TenantContext.require());
        boolean enabled = Boolean.TRUE.equals(config.get("levels.enabled", Boolean.class));
        Object allowed = fallback("$freeTrainingOverride", enabled ? fallback("$level.grantsFreeTraining", false) : false);
        Object licensed = expr("$anyElementTrue", map("$licenses", "license",
                expr("$and", nonBlankString("$$license.organisation"), nonBlankString("$$license.number"))));
        if (Boolean.TRUE.equals(config.get("training.freeTrainingRequiresLicense", Boolean.class))) {
            allowed = expr("$and", allowed, licensed);
        }
        stages.add(new Document("$set", new Document("freeTrainingAllowed", allowed)
                .append("hasPendingDocuments", expr("$gt", expr("$size", "$pendingDocuments"), 0))
                .append("hasLicense", licensed)
                .append("displayStatus", status("$status", "$deactivatedAt"))));
        if (owner) {
            stages.add(join("members", "$memberId", "_id", "owner", List.of(new Document("$set", new Document("fullName", fullName("$"))))));
            stages.add(new Document("$set", new Document("owner", expr("$arrayElemAt", "$owner", 0))));
        }
        return stages;
    }
    private Map<String, Object> memberFields(boolean admin) {
        var fields = fields("memberNumber", "fullName", "displayStatus", "joinedAt", "leaveDate", "roles", "birthDate", "gender", "leaveSource", "inactivityUntil", "hasPendingRequest");
        fields.put("version", fallback("$version", 0));
        fields.put("dogs", map("$dogs", "dog", new Document("id", "$$dog._id").append("name", "$$dog.name").append("photoUrl", photoReference("$$dog."))
                .append("photoThumbnailUrl", thumbnailReference("$$dog.")).append("level", level("$$dog.level"))));
        fields.put("bookingBlocked", fallback("$bookingBlock.active", false));
        fields.put("contact", new Document("emails", emails()).append("phones", phones()));
        fields.put("plan", reference("$plan")); fields.put("familyGroup", reference("$familyGroup"));
        fields.put("familyGroupHolder", expr("$and", expr("$eq", "$familyGroup.status", "ACTIVE"), expr("$eq", "$familyGroup.holderMemberId", "$_id")));
        fields.put("paymentMethod", new Document("type", "$paymentMethod.type")
                // R-03-27 (E5-T28 round 2): a migrated account (`ibanLast4`) is masked in the one format too.
                .append("maskedAccount", masked(fallback("$paymentMethod.ibanLast4", fallback("$paymentMethod.sepa.iban", "$paymentMethod.iban")), false))
                .append("holderName", fallback("$paymentMethod.sepa.holderName", "$paymentMethod.holderName"))
                .append("channel", fallback("$paymentMethod.manual.channel", "$paymentMethod.channel")));
        fields.put("nextInvoiceDate", "$nextInvoiceDate");
        fields.put("imageRights", new Document("granted", "$consents.imageRights.granted").append("at", "$consents.imageRights.at")
                .append("version", "$consents.imageRights.version").append("byAccountId", "$consents.imageRights.byAccountId"));
        fields.put("city", "$address.city"); fields.put("postalCode", "$address.postalCode");
        fields.put("pendingDocuments", new Document("$reduce", new Document("input", "$dogs.pendingDocuments").append("initialValue", List.of())
                .append("in", expr("$setUnion", "$$value", "$$this"))));
        fields.put("freeTraining", expr("$in", true, "$dogs.freeTrainingAllowed"));
        fields.put("idDocument", masked("$idDocument.number", true));
        if (admin) {
            birthFields(fields, true);
            fields.put("signupPending","$signupPending");fields.put("warnings","$warnings");fields.put("signup",new Document("submittedAt","$signup.submittedAt"));
            fields.put("pendingDogs",map("$pendingDogs","dog",new Document("id","$$dog._id").append("name","$$dog.name").append("level",level("$$dog.level"))));
        }
        if (!admin) {
            fields.putAll(fields("firstName", "lastName1", "lastName2", "status"));
            // AUTHZ-02 (S03 R-03-31): never the postal address, nor its city and postal code columns.
            fields.put("contactEmails", emails()); fields.put("phones", phones());
            fields.remove("city"); fields.remove("postalCode");
        }
        return fields;
    }
    private void birthFields(Map<String, Object> fields, boolean includeBirthday) {
        var today = clock.today(TenantContext.require());
        Object birth = new Document("$convert", new Document("input", "$birthDate").append("to", "date").append("onError", null).append("onNull", null));
        Object monthDay = new Document("$dateToString", new Document("date", birth).append("format", "%m-%d").append("timezone", "UTC"));
        Object valid = expr("$and", expr("$ne", birth, null), expr("$lte", "$birthDate", today.toString()));
        Object years = expr("$subtract", today.getYear(), new Document("$year", birth));
        Object upcoming = expr("$gt", monthDay, today.toString().substring(5));
        fields.put("age", condition(valid, expr("$subtract", years, condition(upcoming, 1, 0)), null));
        if (includeBirthday) {
            fields.put("birthday", condition(valid, monthDay, null));
        }
    }
    private Map<String, Object> dogFields() {
        var fields = fields("name", "breed", "sex", "birthDate", "chip", "handlerName", "handlerIsMember", "pendingDocuments", "levelAssignedAt", "registeredAt", "displayStatus");
        fields.put("photoUrl", photoReference("$"));
        fields.put("photoThumbnailUrl", thumbnailReference("$"));
        fields.put("version", fallback("$version", 0));
        fields.put("level", level("$level"));
        // E5-T29 (S10 R-10-00): the owner's first name whole, so the instructor's «{guia} + {gos}» never cuts «Joan Antoni».
        fields.put("owner", new Document("id", "$owner._id").append("fullName", "$owner.fullName").append("firstName", fallback("$owner.firstName", ""))
                .append("memberNumber", "$owner.memberNumber").append("status", "$owner.status"));
        fields.put("handler", new Document("$cond", Arrays.asList(expr("$ne", "$handlerName", "$owner.fullName"), "$handlerName", null)));
        fields.put("freeTraining", new Document("allowed", "$freeTrainingAllowed")
                .append("source", new Document("$cond", List.of(expr("$eq", fallback("$freeTrainingOverride", "LEVEL"), "LEVEL"), "LEVEL", "MANUAL")))
                .append("override", fallback("$freeTrainingOverride", null)));
        fields.put("licenses", map("$licenses", "license", new Document("organisation", "$$license.organisation").append("number", "$$license.number")
                .append("grade", "$$license.grade").append("category", "$$license.category").append("division", "$$license.division")));
        birthFields(fields, false);
        // PackSummary, only for a dog with a pack (E5-T22: an empty `pack: {}` broke the schema). No stage sets `$pack` yet: the
        // pack balances are not stored before S12, as in the dog's detail.
        fields.put("pack", new Document("$cond", List.of(expr("$ne", fallback("$pack.id", ""), ""), new Document("id", "$pack.id")
                .append("consumed", fallback("$pack.consumed", 0)).append("remaining", "$pack.remaining").append("total", "$pack.total")
                .append("expiresOn", "$pack.expiresOn"), "$$REMOVE")));
        return fields;
    }
    private static Document photoReference(String prefix) {
        return new Document("key", prefix + "photoFileKey").append("name", prefix + "name");
    }
    /** WEB-05: the photo's rendition for the list rows, signed like the photo (absent without one). */
    private static Document thumbnailReference(String prefix) {
        return new Document("key", prefix + "photoThumbnailFileKey").append("name", prefix + "name");
    }
    /** Sign only the projected page, without another query per dog. Never return internal file keys. */
    private Map<String, Object> signPhotos(Map<String, Object> row) {
        signPhoto(row);
        for (String field : List.of("dogs", "pendingDogs")) {
            if (row.get(field) instanceof List<?> dogs) {
                for (Object dog : dogs) {
                    if (dog instanceof Map<?, ?> value) {
                        @SuppressWarnings("unchecked") var child = (Map<String, Object>) value;
                        signPhoto(child);
                    }
                }
            }
        }
        return row;
    }
    private void signPhoto(Map<String, Object> row) {
        for (String field : List.of("photoUrl", "photoThumbnailUrl")) {
            Object reference = row.remove(field);
            if (reference instanceof Map<?, ?> photo && photo.get("key") instanceof String key && !key.isBlank()) {
                row.put(field, attachments.url(key, Objects.toString(photo.get("name"), "Dog photo")));
            }
        }
    }
    private Document join(String collection, Object local, String foreign, String as, List<Document> rest) {
        var pipeline = new ArrayList<Document>();
        pipeline.add(new Document("$match", new Document("clubId", TenantContext.require())
                .append("$expr", expr("$eq", "$" + foreign, "$$reference"))));
        pipeline.addAll(rest);
        return new Document("$lookup", new Document("from", collection).append("let", new Document("reference", fallback(local, "")))
                .append("pipeline", pipeline).append("as", as));
    }
    private Object level(String path) {
        if (!Boolean.TRUE.equals(configs.get(TenantContext.require()).get("levels.enabled", Boolean.class))) { return "$$REMOVE"; }
        return optional(path, new Document("id", path + "._id").append("code", path + ".code").append("name", localized(path + ".name"))
                .append("color", path + ".color"));
    }
    private Object reference(String path) { return optional(path, new Document("id", path + "._id").append("name", localized(path + ".name"))); }
    private static Object optional(String path, Object value) { return new Document("$cond", List.of(expr("$ne", fallback(path + "._id", ""), ""), value, "$$REMOVE")); }
    private Object localized(String path) {
        String fallbackLocale = configs.get(TenantContext.require()).club().defaultLocale();
        return fallback(path + ".values." + LocaleContext.current().getLanguage(), fallback(path + "." + LocaleContext.current().getLanguage(), fallback(path + ".values." + fallbackLocale, fallback(path + "." + fallbackLocale, ""))));
    }
    private String label(String field, Object value) {
        String collection = switch (field) { case "planId" -> "plans"; case "priceId" -> "prices"; case "levelId", "dogLevelId" -> "levels"; default -> null; };
        if (collection == null) { return value.toString(); }
        var row = mongo.findOne(tenantQuery().addCriteria(org.springframework.data.mongodb.core.query.Criteria.where("_id").is(value)), Document.class, collection);
        if (row == null || !(row.get("name") instanceof Map<?, ?> names)) { return value.toString(); }
        if (names.get("values") instanceof Map<?, ?> values) { names = values; }
        Object translated = names.get(LocaleContext.current().getLanguage());
        if (translated == null) { translated = names.get(configs.get(TenantContext.require()).club().defaultLocale()); }
        return translated == null ? value.toString() : translated.toString();
    }
    private List<String> requiredDocumentTypes() {
        return com.agilityhub.core.clubs.census.application.CensusValues.rows(configs.get(TenantContext.require()).get("census.dogDocumentTypes", List.class)).stream()
                .filter(row -> Boolean.TRUE.equals(row.get("required"))).map(row -> row.get("key").toString()).toList();
    }
    private Object memberStatus() {
        Object inactive = "$inactivityUntil";
        Object scheduled = status("$status", "$leaveDate");
        Object activeInactivity = new Document("$cond", List.of(expr("$and", expr("$eq", "$status", "ACTIVE"), expr("$gt", expr("$size", fallback("$inactivity", List.of())), 0)),
                new Document("kind", "INACTIVE_PERIOD").append("label", "INACTIVE_PERIOD").append("date", inactive), scheduled));
        return new Document("$cond", List.of(expr("$ne", fallback("$erasedAt", ""), ""), new Document("kind", "ERASED").append("label", "ERASED"), activeInactivity));
    }
    private Object status(String status, String date) {
        Object kind = new Document("$cond", List.of(expr("$and", expr("$eq", status, "ACTIVE"),
                expr("$ne", fallback(date, null), null)), "LEAVE_SCHEDULED", status));
        return new Document("kind", kind).append("label", kind).append("date", date);
    }
    private static Document dateFields(String... names) {
        var fields = new Document();
        for (String name : names) {
            fields.put(name, new Document("$cond", List.of(expr("$eq", new Document("$type", "$" + name), "date"),
                    new Document("$dateToString", new Document("date", "$" + name).append("format", "%Y-%m-%d").append("timezone", "UTC")), "$" + name)));
        }
        return new Document("$set", fields);
    }
    private static Object fullName(String path) { return new Document("$trim", new Document("input", expr("$concat", fallback(path + "firstName", ""), " ", fallback(path + "lastName1", ""), " ", fallback(path + "lastName2", "")))); }
    private static Object emails() { return map(fallback("$contactEmails", List.of()), "email", new Document("email", "$$email.email").append("bounced", fallback("$$email.bounced", false))); }
    private static Object phones() { return map(fallback("$phones", List.of()), "phone", new Document("prefix", "$$phone.prefix").append("number", "$$phone.number").append("label", "$$phone.label")); }
    private static Object masked(Object path, boolean document) {
        Object input = fallback(path, "");
        Object length = new Document("$strLenCP", input);
        Object tail = expr("$substrCP", input, expr("$max", 0, expr("$subtract", length, document ? 2 : 4)), document ? 2 : 4);
        return new Document("$cond", Arrays.asList(expr("$gt", length, 0), document
                ? expr("$concat", expr("$substrCP", input, 0, 2), "······", tail)
                : expr("$concat", "···· ···· ···· ···· ", tail), null));
    }
    private static Map<String, Object> fields(String... names) { var result = new LinkedHashMap<String, Object>(); for (String name : names) { result.put(name, "$" + name); } return result; }
    private static Document nonBlankString(String field) {
        Object text = condition(expr("$eq", new Document("$type", field), "string"), field, "");
        return expr("$ne", new Document("$trim", new Document("input", text)), "");
    }
    private static Document map(Object input, String as, Object in) { return new Document("$map", new Document("input", input).append("as", as).append("in", in)); }
    private static Document expr(String op, Object... values) { return new Document(op, Arrays.asList(values)); }
    private static Document fallback(Object value, Object fallback) { return expr("$ifNull", value, fallback); }
    private static Document condition(Object test, Object yes, Object no) { return expr("$cond", test, yes, no); }
}

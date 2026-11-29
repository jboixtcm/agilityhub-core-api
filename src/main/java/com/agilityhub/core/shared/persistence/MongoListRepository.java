package com.agilityhub.core.shared.persistence;

import com.agilityhub.core.shared.application.contract.ApiContracts.*;
import com.agilityhub.core.shared.application.lists.*;
import com.agilityhub.core.shared.domain.TenantEntity;
import java.util.*;
import java.util.regex.Pattern;
import java.util.concurrent.TimeUnit;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.stereotype.Repository;

@Repository
public class MongoListRepository extends TenantRepository<MongoListRepository.ListRecord> {
    public record ListRecord(String id, String clubId) implements TenantEntity { }
    public MongoListRepository(MongoTemplate mongo) { super(mongo, ListRecord.class); }

    public ListPage<Map<String, Object>> page(ListDataset data, ListQuery query) {
        var selection = pageSelection(data, query);
        var pipeline = selection == null ? pipeline(data, query) : selection;
        var items = new ArrayList<Document>();
        items.add(new Document("$sort", sort(data, query)));
        items.add(new Document("$skip", (long) query.page() * query.size()));
        items.add(new Document("$limit", query.size()));
        if (selection != null) {
            // Reload/enrich the selected ids together instead of opening a source lookup for every row.
            // Reapply the same stable ordering after the join; count and selection stay in one aggregate.
            var presentation = new ArrayList<Document>();
            presentation.add(new Document("$match", tenantQuery().getQueryObject()));
            presentation.addAll(query.size() >= 200 && Set.of("members", "dogs").contains(data.definition().key())
                    ? batchCensusJoins(data.stages()) : data.stages());
            presentation.add(new Document("$sort", sort(data, query)));
            presentation.add(project(data, query.fields()));
            items.add(new Document("$group", new Document("_id", null).append("ids", new Document("$push", "$_id"))));
            items.add(new Document("$lookup", new Document("from", data.collection()).append("localField", "ids")
                    .append("foreignField", "_id").append("as", "rows").append("pipeline", presentation)));
            items.add(new Document("$unwind", "$rows"));
            items.add(new Document("$replaceWith", "$rows"));
        } else { items.add(project(data, query.fields())); }
        pipeline.add(new Document("$facet", new Document("items", items)
                .append("total", List.of(new Document("$count", "count")))));
        var result = aggregate(data, pipeline).getFirst();
        var totals = result.getList("total", Document.class);
        long total = totals.isEmpty() ? 0 : ((Number) totals.getFirst().get("count")).longValue();
        var rows = result.getList("items", Document.class).stream().map(row -> publicRow(data, row)).toList();
        return new ListPage<>(rows, query.page(), query.size(), total,
                (int) Math.min(Integer.MAX_VALUE, (total + query.size() - 1) / query.size()), query.filters());
    }
    public List<Map<String, Object>> rows(ListDataset data, ListQuery query, long skip, int limit, List<String> fields) {
        var pipeline = pipeline(data, query);
        pipeline.add(new Document("$sort", sort(data, query)));
        pipeline.add(new Document("$skip", skip));
        pipeline.add(new Document("$limit", limit));
        pipeline.add(project(data, fields));
        return aggregate(data, pipeline).stream().map(row -> publicRow(data, row)).toList();
    }
    public long exportCount(ListDataset data, ListQuery query, int limit) {
        var stages = countPipeline(data, query);
        stages.add(new Document("$limit", limit));
        stages.add(new Document("$count", "count"));
        var result = aggregate(data, stages);
        return result.isEmpty() ? 0 : ((Number) result.getFirst().get("count")).longValue();
    }
    /** The cursor owns its server resources and must be closed by the renderer's caller. */
    public java.util.stream.Stream<Map<String, Object>> exportStream(ListDataset data, ListQuery query, List<String> fields, int limit) {
        var stages = pipeline(data, query);
        stages.add(new Document("$sort", sort(data, query)));
        stages.add(new Document("$limit", limit));
        stages.add(project(data, fields, data.exportProjection()));
        var cursor = mongo.getCollection(data.collection()).aggregate(stages).allowDiskUse(true)
                .maxTime(5, TimeUnit.MINUTES).batchSize(200).iterator();
        return java.util.stream.StreamSupport.stream(java.util.Spliterators.spliteratorUnknownSize(cursor, Spliterator.ORDERED), false)
                .map(row -> publicRow(data, row)).onClose(cursor::close);
    }
    public List<FilterValue> facets(ListDataset data, ListQuery query, String field) {
        var selected = selection(data, query, new HashSet<>(Set.of(data.definition().field(field).path())));
        var pipeline = selected == null ? pipeline(data, query) : selected;
        String path = "$" + data.definition().field(field).path();
        pipeline.add(new Document("$project", new Document("values", path)));
        pipeline.add(new Document("$unwind", "$values"));
        pipeline.add(new Document("$match", new Document("values", new Document("$ne", null))));
        // Count documents, not duplicated elements in an array (e.g. two dogs at one level).
        pipeline.add(new Document("$group", new Document("_id", new Document("id", "$_id").append("value", "$values"))));
        pipeline.add(new Document("$group", new Document("_id", "$_id.value").append("count", new Document("$sum", 1))));
        pipeline.add(new Document("$sort", new Document("count", -1).append("_id", 1)));
        pipeline.add(new Document("$limit", 50));
        return aggregate(data, pipeline).stream().map(row -> {
            Object value = normalize(row.get("_id"), Set.of(), "");
            return new FilterValue(value, data.label().apply(field, value), ((Number) row.get("count")).longValue());
        }).toList();
    }
    /** Defer census and audit presentation joins until after pagination; preserve computed filters and search. */
    private List<Document> pageSelection(ListDataset data, ListQuery query) {
        return selection(data, query, new HashSet<>(sort(data, query).keySet()));
    }
    /** Only fields used to select, order or group rows need enrichment before pagination/faceting. */
    private List<Document> selection(ListDataset data, ListQuery query, Set<String> needed) {
        if (!Set.of("members", "dogs", "audit-entries", "bookings").contains(data.definition().key()) || data.scope() != null || data.search() != null) return null;
        query.filters().forEach(filter -> needed.add(data.definition().field(filter.field()).path()));
        if (!query.q().isEmpty()) needed.addAll(data.definition().searchable());
        var selected = selectStages(data.stages(), needed);
        if (selected == null) return null;
        var stages = new ArrayList<Document>();
        stages.add(new Document("$match", tenantQuery().getQueryObject()));
        stages.addAll(selected); match(data, query, stages); return stages;
    }
    private List<Document> selectStages(List<Document> source, Set<String> needed) {
        var selected = new LinkedList<Document>();
        for (int index = source.size() - 1; index >= 0; index--) {
            var stage = source.get(index);
            if (stage.size() == 1 && stage.get("$set") instanceof Document fields) {
                var required = new Document();
                fields.forEach((field, expression) -> {
                    if (needed.stream().anyMatch(path -> overlaps(path, field))) required.put(field, expression);
                });
                if (!required.isEmpty()) {
                    // All expressions in a $set read the document before that stage.
                    var inputs = new HashSet<String>();
                    required.forEach((field, expression) -> setReferences(field, expression, needed, inputs));
                    needed.removeIf(path -> required.keySet().stream().anyMatch(field -> path.equals(field) || path.startsWith(field + ".")));
                    needed.addAll(inputs);
                    selected.addFirst(new Document("$set", required));
                }
            } else if (stage.size() == 1 && stage.get("$lookup") instanceof Document lookup) {
                String target = lookup.getString("as");
                if (needed.stream().anyMatch(path -> overlaps(path, target))) {
                    var narrowed = selectLookup(lookup, needed);
                    needed.removeIf(path -> path.equals(target) || path.startsWith(target + "."));
                    references(lookup.get("let"), needed);
                    if (lookup.get("localField") instanceof String field) needed.add(field);
                    selected.addFirst(new Document("$lookup", narrowed));
                }
            } else return null; // Never reorder stages that can change row membership or cardinality.
        }
        return selected;
    }
    /** A name/level search needs the dog's relevant fields, not its documents and every presentation join. */
    private Document selectLookup(Document lookup, Set<String> needed) {
        String target = lookup.getString("as");
        // Reading a whole object/array requires its complete original projection.
        if (needed.stream().anyMatch(path -> path.equals(target) || target.startsWith(path + "."))) return lookup;
        var pipeline = lookup.getList("pipeline", Document.class);
        if (pipeline == null || pipeline.isEmpty()) return lookup;
        int prefix = 0;
        // Keep the leading tenant/reference predicates exactly as supplied. Later matches, unwind, group,
        // project and other membership/cardinality-changing stages cause selectStages to decline the rewrite.
        while (prefix < pipeline.size() && pipeline.get(prefix).size() == 1 && pipeline.get(prefix).containsKey("$match")) prefix++;
        var fields = new HashSet<String>();
        needed.stream().filter(path -> path.startsWith(target + ".")).forEach(path -> fields.add(path.substring(target.length() + 1)));
        var selected = selectStages(pipeline.subList(prefix, pipeline.size()), fields);
        if (selected == null) return lookup;
        var stages = new ArrayList<>(pipeline.subList(0, prefix)); stages.addAll(selected);
        return new Document(lookup).append("pipeline", stages);
    }
    /** A filtered array's selected children also need its predicate fields, not every presentation field. */
    private static void setReferences(String field, Object expression, Set<String> needed, Set<String> inputs) {
        if (expression instanceof Document outer && outer.size() == 1 && outer.get("$filter") instanceof Document filter
                && filter.get("input") instanceof String input && input.startsWith("$") && !input.startsWith("$$")
                && needed.stream().filter(path -> overlaps(path, field)).allMatch(path -> path.startsWith(field + "."))) {
            String source = input.substring(1), alias = "$$" + filter.getString("as");
            var predicate = new Document(filter); predicate.remove("input"); predicate.remove("as");
            // Only rewrite the simple field-equality predicate used by pendingDogs. Other expressions keep the full input.
            if (predicate.size() == 1 && predicate.get("cond") instanceof Document condition && condition.size() == 1
                    && condition.get("$eq") instanceof List<?> values && values.size() == 2
                    && values.getFirst() instanceof String value && value.startsWith(alias + ".")
                    && values.getLast() instanceof String literal && !literal.startsWith("$")) {
                needed.stream().filter(path -> path.startsWith(field + "."))
                        .forEach(path -> inputs.add(source + path.substring(field.length())));
                inputs.add(source + value.substring(alias.length()));
                return;
            }
        }
        references(expression, inputs);
    }
    private static boolean overlaps(String a, String b) { return a.equals(b) || a.startsWith(b + ".") || b.startsWith(a + "."); }
    /** Large pages share related-row reads across their selected ids instead of executing every join per row. */
    private List<Document> batchCensusJoins(List<Document> stages) {
        var result = new ArrayList<Document>();
        for (var stage : stages) {
            if (!(stage.get("$lookup") instanceof Document lookup) || !(lookup.get("let") instanceof Document variables)
                    || variables.size() != 1 || !(variables.get("reference") instanceof Document reference) || reference.size() != 1
                    || !(reference.get("$ifNull") instanceof List<?> source) || source.size() != 2
                    || !"".equals(source.getLast())
                    || !(source.getFirst() instanceof String local) || !local.startsWith("$") || local.startsWith("$$")) {
                result.add(stage); continue;
            }
            var pipeline = lookup.getList("pipeline", Document.class);
            if (pipeline == null || pipeline.isEmpty() || !(pipeline.getFirst().get("$match") instanceof Document match)
                    || match.size() != 2 || !Objects.equals(match.get("clubId"), tenantQuery().getQueryObject().get("clubId"))
                    || !(match.get("$expr") instanceof Document expression) || expression.size() != 1
                    || !(expression.get("$eq") instanceof List<?> equality) || equality.size() != 2
                    || !(equality.getFirst() instanceof String field) || !field.startsWith("$") || field.startsWith("$$")
                    || !"$$reference".equals(equality.getLast())) {
                result.add(stage); continue;
            }
            String foreign = field.substring(1);
            var rest = pipeline.subList(1, pipeline.size());
            if (rest.stream().anyMatch(s -> !batchJoinStageSafe(s, foreign) || usesReferenceVariable(s))) {
                result.add(stage); continue;
            }
            var related = new ArrayList<Document>();
            related.add(new Document("$match", new Document("clubId", match.get("clubId"))));
            related.addAll(batchCensusJoins(rest));
            related.add(new Document("$group", new Document("_id", field).append("rows", new Document("$push", "$$ROOT"))));
            result.add(new Document("$group", new Document("_id", null).append("__batchRows", new Document("$push", "$$ROOT"))));
            result.add(new Document("$set", new Document("__batchRefs", new Document("$map", new Document("input", "$__batchRows")
                    .append("as", "row").append("in", prefixReferences(reference, "$$row."))))));
            result.add(new Document("$lookup", new Document("from", lookup.getString("from")).append("localField", "__batchRefs")
                    .append("foreignField", foreign).append("as", "__batchJoined").append("pipeline", related)));
            result.add(new Document("$unwind", "$__batchRows"));
            var index = new Document("$indexOfArray", List.of("$__batchJoined._id", prefixReferences(reference, "$__batchRows.")));
            var rows = new Document("$let", new Document("vars", new Document("index", index)).append("in", new Document("$cond", List.of(
                    new Document("$gte", List.of("$$index", 0)), new Document("$arrayElemAt", List.of("$__batchJoined.rows", "$$index")), List.of()))));
            result.add(new Document("$set", new Document("__batchRows." + lookup.getString("as"), rows)));
            result.add(new Document("$replaceWith", "$__batchRows"));
        }
        return result;
    }
    private static boolean batchJoinStageSafe(Document stage, String foreign) {
        if (stage.size() != 1) return false;
        if (stage.get("$match") instanceof Document) return true;
        if (stage.get("$set") instanceof Document fields) return fields.keySet().stream().noneMatch(path -> overlaps(path, foreign));
        return stage.get("$lookup") instanceof Document lookup && !overlaps(lookup.getString("as"), foreign);
    }
    private static boolean usesReferenceVariable(Object value) {
        if (value instanceof String text) return text.equals("$$reference") || text.startsWith("$$reference.");
        if (value instanceof Document stage && stage.get("$lookup") instanceof Document lookup
                && lookup.get("let") instanceof Document variables && variables.containsKey("reference")) {
            var outer = new Document(lookup); outer.remove("pipeline"); // This lookup's pipeline binds its own reference.
            return usesReferenceVariable(outer);
        }
        if (value instanceof Map<?, ?> map) return map.values().stream().anyMatch(MongoListRepository::usesReferenceVariable);
        return value instanceof Iterable<?> items && java.util.stream.StreamSupport.stream(items.spliterator(), false).anyMatch(MongoListRepository::usesReferenceVariable);
    }
    private static Object prefixReferences(Object value, String prefix) {
        if (value instanceof String text && text.startsWith("$") && !text.startsWith("$$")) return prefix + text.substring(1);
        if (value instanceof Document document) {
            var copy = new Document(); document.forEach((key, item) -> copy.put(key, prefixReferences(item, prefix))); return copy;
        }
        if (value instanceof List<?> values) return values.stream().map(item -> prefixReferences(item, prefix)).toList();
        return value;
    }
    private static void references(Object value, Set<String> paths) {
        if (value instanceof String text && text.startsWith("$") && !text.startsWith("$$")) paths.add(text.substring(1));
        else if (value instanceof Map<?, ?> map) map.values().forEach(item -> references(item, paths));
        else if (value instanceof Iterable<?> items) items.forEach(item -> references(item, paths));
    }
    private List<Document> pipeline(ListDataset data, ListQuery query) {
        var stages = new ArrayList<Document>();
        stages.add(new Document("$match", tenantQuery().getQueryObject()));
        stages.addAll(data.stages());
        var scope = data.scope() == null ? null : data.scope().apply(query);
        if (scope != null && !scope.isEmpty()) { stages.add(new Document("$match", scope)); }
        match(data, query, stages);
        return stages;
    }
    /** Skip row enrichment only when it cannot change the selected rows or their filter values. */
    private List<Document> countPipeline(ListDataset data, ListQuery query) {
        // A list's own scope may read any field its stages compute.
        if (data.scope() != null) { return pipeline(data, query); }
        var paths = new HashSet<String>();
        query.filters().forEach(filter -> paths.add(data.definition().field(filter.field()).path()));
        // A list's own search may read any field its stages compute.
        if (!query.q().isEmpty() && data.search() != null) { return pipeline(data, query); }
        if (!query.q().isEmpty()) { paths.addAll(data.definition().searchable()); }
        for (Document stage : data.stages()) {
            Set<String> written;
            if (stage.size() == 1 && stage.get("$set") instanceof Document fields) { written = fields.keySet(); }
            else if (stage.size() == 1 && stage.get("$lookup") instanceof Document lookup) { written = Set.of(lookup.getString("as")); }
            // A provider's match, unwind, projection or other stage may change membership/cardinality.
            else { return pipeline(data, query); }
            if (written.stream().anyMatch(field -> paths.stream().anyMatch(path ->
                    path.equals(field) || path.startsWith(field + ".") || field.startsWith(path + ".")))) {
                // Joined/computed filters must retain their original semantics, including date normalization.
                return pipeline(data, query);
            }
        }
        var stages = new ArrayList<Document>();
        stages.add(new Document("$match", tenantQuery().getQueryObject()));
        match(data, query, stages);
        return stages;
    }
    private void match(ListDataset data, ListQuery query, List<Document> stages) {
        var predicates = new ArrayList<Document>();
        for (Filter filter : query.filters()) { predicates.add(criteria(data.definition(), filter).getCriteriaObject()); }
        if (!query.q().isEmpty()) { predicates.add(search(data, query.q())); }
        if (!predicates.isEmpty()) { stages.add(new Document("$match", new Document("$and", predicates))); }
    }
    /** `q`: the list's own search (`ListDataset.search`, D14), else any searchable path containing it, case-insensitive and literal. */
    private static Document search(ListDataset data, String q) {
        if (data.search() != null) { return data.search().apply(q); }
        return new Criteria().orOperator(data.definition().searchable().stream()
                .map(path -> Criteria.where(path).regex(Pattern.quote(q), "i")).toList()).getCriteriaObject();
    }
    private Criteria criteria(ListDefinition definition, Filter filter) {
        var field = definition.field(filter.field());
        var criterion = Criteria.where(field.path());
        Object value = mongoValue(field.type(), filter.value());
        return switch (filter.op()) {
            case eq -> criterion.is(value);
            case ne -> criterion.ne(value);
            case in -> criterion.in((List<?>) value);
            case nin -> criterion.nin((List<?>) value);
            case lt -> criterion.lt(value);
            case lte -> criterion.lte(value);
            case gt -> criterion.gt(value);
            case gte -> criterion.gte(value);
            case exists -> criterion.exists((Boolean) value);
            case contains -> criterion.regex(Pattern.quote((String) value), "i");
            case startsWith -> criterion.regex("^" + Pattern.quote((String) value), "i");
            case between -> criterion.gte(((List<?>) value).get(0)).lte(((List<?>) value).get(1));
        };
    }
    private Object mongoValue(ListDefinition.Type type, Object value) {
        if (value instanceof List<?> values) { return values.stream().map(v -> mongoValue(type, v)).toList(); }
        if (value instanceof Boolean) { return value; }
        if (type == ListDefinition.Type.INSTANT) { return Date.from(java.time.Instant.parse(value.toString())); }
        // INC-38 (E11-T10): a stored query holds its numbers as strings (`big-decimal: string`).
        if (type == ListDefinition.Type.NUMBER) { return new org.bson.types.Decimal128(value instanceof java.math.BigDecimal number ? number : new java.math.BigDecimal(value.toString())); }
        return value;
    }
    private Document sort(ListDataset data, ListQuery query) {
        var sort = new Document(data.leadingSort());
        for (String term : query.sort()) {
            var parts = term.split(",");
            sort.put(data.definition().sorts().get(parts[0]), parts[1].equals("desc") ? -1 : 1);
        }
        sort.putIfAbsent("_id", 1);
        return sort;
    }
    private Document project(ListDataset data, List<String> fields) { return project(data, fields, Map.of()); }
    /** {@code overrides}: an export's own expression for a column (`ListDataset.exportProjection`, S03 R-03-24). */
    private Document project(ListDataset data, List<String> fields, Map<String, Object> overrides) {
        var projection = new Document("_id", 0).append("id", "$_id");
        data.projection().forEach((name, expression) -> {
            if (fields.isEmpty() || fields.contains(name)) { projection.put(name, overrides.getOrDefault(name, expression)); }
        });
        return new Document("$project", projection);
    }
    private List<Document> aggregate(ListDataset data, List<Document> pipeline) {
        return mongo.execute(data.collection(), collection -> collection.aggregate(pipeline)
                .allowDiskUse(true).maxTime(30, TimeUnit.SECONDS).into(new ArrayList<>()));
    }
    @SuppressWarnings("unchecked")
    private Map<String, Object> publicRow(ListDataset data, Document document) { return data.sanitize().apply((Map<String, Object>) normalize(document, data.nullablePaths(), "")); }
    private Object normalize(Object value, Set<String> nullable, String path) {
        if (value instanceof Date date) { return date.toInstant().toString(); }
        if (value instanceof Map<?, ?> map) {
            var copy = new LinkedHashMap<String, Object>();
            map.forEach((key, item) -> {
                String next = path.isEmpty() ? key.toString() : path + "." + key;
                if (item != null) { copy.put(key.toString(), normalize(item, nullable, next)); }
                else if (nullable.contains(next)) { copy.put(key.toString(), com.fasterxml.jackson.databind.node.NullNode.instance); }
            });
            return copy;
        }
        if (value instanceof List<?> list) { return list.stream().map(item -> normalize(item, nullable, path + "[]")).toList(); }
        return value;
    }
}

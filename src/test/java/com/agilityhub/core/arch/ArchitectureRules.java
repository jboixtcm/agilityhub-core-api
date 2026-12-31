package com.agilityhub.core.arch;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.CompositeArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import com.tngtech.archunit.library.dependencies.SliceAssignment;
import com.tngtech.archunit.library.dependencies.SliceIdentifier;
import java.util.List;
import java.util.Optional;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

final class ArchitectureRules {

    static final String BASE_PACKAGE = "com.agilityhub.core.";
    static final List<String> CONTEXTS = List.of(
            "shared", "platform", "identity", "clubs.census", "clubs.catalogs", "clubs.content", "clubs.signup",
            "clubs.scheduling", "clubs.activities", "clubs.bookings", "clubs.training",
            "clubs.statistics", "clubs.followup", "clubs.messaging", "clubs.dashboard", "clubs.common", "courses", "payments", "migration");

    static final ArchRule DOMAIN_INDEPENDENCE = noClasses()
            .that().resideInAPackage("..domain..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "org.springframework.web..", "org.springframework.data..",
                    "org.springframework.security..", "jakarta.servlet..")
            // The skeleton has no executable domain classes yet.
            .allowEmptyShould(true);

    // A (*) slice would merge all clubs.* packages. Flatten these sub-contexts
    // into individual slices so a census <-> bookings cycle cannot go unnoticed.
    static final ArchRule CONTEXT_CYCLES = slices().assignedFrom(new SliceAssignment() {
        @Override
        public SliceIdentifier getIdentifierOf(JavaClass javaClass) {
            return contextOf(javaClass).map(SliceIdentifier::of).orElse(SliceIdentifier.ignore());
        }

        @Override
        public String getDescription() {
            return "the bounded contexts, with separate clubs sub-contexts";
        }
    }).should().beFreeOfCycles();

    static final ArchRule CONTEXT_BOUNDARIES = classes().should(new ArchCondition<>(
            "access other contexts only through their application packages") {
        @Override
        public void check(JavaClass source, ConditionEvents events) {
            contextOf(source).ifPresent(sourceContext -> source.getDirectDependenciesFromSelf()
                    .forEach(dependency -> contextOf(dependency.getTargetClass()).ifPresent(targetContext -> {
                        if (!sourceContext.equals(targetContext)
                                && !sharedContract(dependency.getTargetClass())
                                && !inPackage(dependency.getTargetClass(),
                                        BASE_PACKAGE + targetContext + ".application")) {
                            events.add(SimpleConditionEvent.violated(dependency, dependency.getDescription()));
                        }
                    })));
        }
    });

    static final ArchRule SHARED_INDEPENDENCE = noClasses().that()
            .resideInAPackage(BASE_PACKAGE + "shared..")
            .should().dependOnClassesThat(new DescribedPredicate<>("belong to another context") {
                @Override
                public boolean test(JavaClass javaClass) {
                    return contextOf(javaClass).filter(context -> !context.equals("shared")).isPresent();
                }
            });

    /** S15 R-15-22: only the Clock/ClubClock beans read the system time; everything else receives the injected Clock. */
    static final List<String> CLOCK_BEANS = List.of(BASE_PACKAGE + "configuration.ClockConfiguration",
            BASE_PACKAGE + "shared.application.DefaultClubClock", BASE_PACKAGE + "shared.application.OffsetClock");
    static final ArchRule NOW_CALLS = noClasses()
            .that(outside(CLOCK_BEANS, "are not the Clock/ClubClock beans"))
            .should().callMethod(java.time.Instant.class, "now")
            .orShould().callMethod(java.time.LocalDate.class, "now")
            .orShould().callMethod(java.time.LocalDateTime.class, "now")
            .orShould().callMethod(java.time.ZonedDateTime.class, "now")
            .orShould().callMethod(java.time.OffsetDateTime.class, "now")
            .orShould().callMethod(java.time.LocalTime.class, "now")
            // E5-T10: the now(ZoneId) overloads read the system clock too; only now(Clock) is allowed.
            .orShould().callMethod(java.time.LocalDate.class, "now", java.time.ZoneId.class)
            .orShould().callMethod(java.time.LocalDateTime.class, "now", java.time.ZoneId.class)
            .orShould().callMethod(java.time.ZonedDateTime.class, "now", java.time.ZoneId.class)
            .orShould().callMethod(java.time.OffsetDateTime.class, "now", java.time.ZoneId.class)
            .orShould().callMethod(java.time.LocalTime.class, "now", java.time.ZoneId.class)
            // E5-T13 (review E5-T10 #8): the other java.time types that read the system clock, with or without a zone.
            .orShould().callMethod(java.time.OffsetTime.class, "now")
            .orShould().callMethod(java.time.OffsetTime.class, "now", java.time.ZoneId.class)
            .orShould().callMethod(java.time.Year.class, "now")
            .orShould().callMethod(java.time.Year.class, "now", java.time.ZoneId.class)
            .orShould().callMethod(java.time.YearMonth.class, "now")
            .orShould().callMethod(java.time.YearMonth.class, "now", java.time.ZoneId.class)
            .orShould().callMethod(java.time.MonthDay.class, "now")
            .orShould().callMethod(java.time.MonthDay.class, "now", java.time.ZoneId.class)
            .orShould().callMethod(System.class, "currentTimeMillis")
            .because("S15 R-15-22: time comes from the injected Clock (MutableClock in tests)");
    /** Only the clock configuration builds a system clock; `new Date()` and `Calendar.getInstance()` read the system time too. */
    static final ArchRule SYSTEM_CLOCKS = noClasses()
            .that(outside(List.of(BASE_PACKAGE + "configuration.ClockConfiguration"), "are not the clock configuration"))
            .should().callMethod(java.time.Clock.class, "systemUTC")
            .orShould().callMethod(java.time.Clock.class, "systemDefaultZone")
            .orShould().callMethod(java.time.Clock.class, "system", java.time.ZoneId.class)
            .orShould().callConstructor(java.util.Date.class)
            .orShould().callMethod(java.util.Calendar.class, "getInstance")
            .because("S15 R-15-22: the Clock bean is the only system clock");
    static final ArchRule TIME_FROM_CLOCK = CompositeArchRule.of(NOW_CALLS).and(SYSTEM_CLOCKS);

    /** E4-T05 review #2: the demo seed actor opens an authenticated context for any account; only `Demo*` seed classes may use it. */
    static final ArchRule DEMO_SEED_ACTOR = noClasses()
            .that(new DescribedPredicate<>("are not Demo* seed classes") {
                @Override public boolean test(JavaClass type) { return !topLevel(type).getSimpleName().startsWith("Demo"); }
            })
            .should().accessClassesThat().haveFullyQualifiedName(BASE_PACKAGE + "shared.application.DemoSeedActor")
            .because("E4-T05: DemoSeedActor skips the role checks of a real request, so only the local/test demo seed may run as a seed account");

    /**
     * E4-T05 review #8: the class counters are written only by the S08 booking writers (inside their seat-lock transaction).
     * E5-T14 (review E5-T09 #7): the allow-list names the writer classes, not their packages, and a method reference
     * (`classes::counters`) is an access too.
     */
    static final List<String> COUNTER_WRITER_CLASSES = List.of(BASE_PACKAGE + "clubs.bookings.application.BookingCounters");
    static final ArchRule COUNTER_WRITERS = classes()
            .that(outside(COUNTER_WRITER_CLASSES, "are not the S08 counter writers"))
            .should(new ArchCondition<>("not call or reference ClassSessionBookingAccess.counters") {
                @Override public void check(JavaClass source, ConditionEvents events) {
                    java.util.stream.Stream.concat(source.getMethodCallsFromSelf().stream(), source.getMethodReferencesFromSelf().stream())
                            .filter(access -> access.getTargetOwner().getName().equals(BASE_PACKAGE + "clubs.scheduling.application.ClassSessionBookingAccess")
                                    && access.getName().equals("counters"))
                            .forEach(access -> events.add(SimpleConditionEvent.violated(access, access.getDescription())));
                }
            })
            .because("E4-T05: ClassSession.counters follow the S08 bookings and waiting-list entries; nothing else sets them");

    /**
     * E5-T06 review #8: `BookingContext.asOf` moves the business time of S08 and S09 (`TrainingContext.now()` reads it) on the
     * calling thread. Only the demo seed books «as of» a scenario instant; no request path may move the time it is judged at.
     */
    static final ArchRule BOOKING_TIME_OVERRIDE = noClasses()
            .that(new DescribedPredicate<>("are not demo seed classes (Demo*Seeder, DemoMembers, DemoSeed*) outside ..api..") {
                @Override public boolean test(JavaClass type) { return !seedClass(type); }
            })
            .should().callMethod(BASE_PACKAGE + "clubs.bookings.application.BookingContext", "asOf", "java.time.Instant", "java.util.function.Supplier")
            .because("E5-T06: the «as of» business time is a demo-seed device; the API and the jobs always judge at the injected Clock");

    /** E5-T05 review #10: a consumer's read-only envelope of another context's event can never be published. */
    static final ArchRule CONSUMER_ENVELOPES = noClasses()
            .that().haveSimpleNameEndingWith("ForeignEvent")
            // E5-T14 (E5-T09 Question 4): S07's envelope is named `ActivityExternalEvent`.
            .or().haveSimpleNameEndingWith("ExternalEvent")
            .should().beAssignableTo(BASE_PACKAGE + "shared.domain.DomainEvent")
            .because("E5-T09: EventPublisher.publish takes a DomainEvent; a consumer envelope is not one");

    /**
     * E6-T01: S10 splits into `clubs.bookings` (attendance) and `clubs.followup` (tasks, D14). Follow-up depends on
     * bookings; what the sheet and the card need from it goes through `clubs.bookings.application.ports.DogFollowupPort`.
     */
    static final ArchRule BOOKINGS_WITHOUT_FOLLOWUP = noClasses()
            .that().resideInAPackage(BASE_PACKAGE + "clubs.bookings..")
            .should().dependOnClassesThat().resideInAPackage(BASE_PACKAGE + "clubs.followup..")
            .because("E6-T01: clubs.followup → clubs.bookings.application, never the other way round");

    /**
     * E6-T03: `clubs.census` depends on `clubs.followup` for the attachments, so follow-up reads and writes the census only
     * through `shared.application.FollowupCensusAccess` (the observations through `DogService`), never the `dogs` or
     * `members` documents; and it cannot implement `clubs.bookings`' `DogFollowupPort` (bookings → census → followup), which
     * the composition root adapts instead.
     */
    static final ArchRule FOLLOWUP_WITHOUT_CENSUS_OR_BOOKINGS = noClasses()
            .that().resideInAPackage(BASE_PACKAGE + "clubs.followup..")
            .should().dependOnClassesThat().resideInAnyPackage(BASE_PACKAGE + "clubs.census..", BASE_PACKAGE + "clubs.bookings..")
            .because("E6-T03: census → followup and bookings → census; follow-up reaches the census through FollowupCensusAccess");

    /**
     * E7-T01 (S11 fixed conventions): every club context calls `clubs.messaging`, so messaging reads them only through shared
     * ports (E7-T02 defines the engine's), never a `clubs.*` package of theirs; the reverse direction stays open.
     */
    static final ArchRule MESSAGING_WITHOUT_OTHER_CLUBS = noClasses()
            .that().resideInAPackage(BASE_PACKAGE + "clubs.messaging..")
            .should().dependOnClassesThat(new DescribedPredicate<>("belong to another clubs context") {
                @Override public boolean test(JavaClass type) {
                    return type.getPackageName().startsWith(BASE_PACKAGE + "clubs.") && !type.getPackageName().startsWith(BASE_PACKAGE + "clubs.messaging");
                }
            })
            .because("E7-T01: census, bookings, scheduling… → messaging; messaging reaches them through shared ports");

    /** E6-T01 (ADR-001): the platform (jobs framework, configuration of clubs) knows no club context. */
    static final ArchRule PLATFORM_WITHOUT_CLUBS = noClasses()
            .that().resideInAPackage(BASE_PACKAGE + "platform..")
            .should().dependOnClassesThat().resideInAPackage(BASE_PACKAGE + "clubs..")
            .because("E6-T01: owning contexts register their Job beans; the platform never imports them");

    /**
     * E90 preserves this boundary and the no-cycle gate. Payments calls census through shared.application
     * (BillingCensusAccess, InactivityFeePort, LeaveBillingPort); catalog access uses catalogs.application.
     * Booking pack/inactivity adapters belong to bookings.application. Census declares cancellation ports,
     * implemented synchronously by bookings, training and activities; PackBalanceOpeningPort stays in payments.
     */
    static final ArchRule PAYMENTS_CLUB_DEPENDENCIES = noClasses()
            .that().resideInAPackage(BASE_PACKAGE + "payments..")
            .should().dependOnClassesThat(new DescribedPredicate<>("belong to a clubs context other than catalogs.application or census.application") {
                @Override public boolean test(JavaClass type) {
                    String name = type.getPackageName();
                    return name.startsWith(BASE_PACKAGE + "clubs.") && !name.startsWith(BASE_PACKAGE + "clubs.catalogs.application")
                            && !name.startsWith(BASE_PACKAGE + "clubs.census.application");
                }
            })
            .because("E8-T01: payments → clubs.catalogs.application, clubs.census.application, platform, shared");

    /** S16 reaches other club data only through catalogs.application and its own ports. */
    static final ArchRule COURSES_DEPENDENCIES = noClasses().that().resideInAPackage(BASE_PACKAGE + "courses..")
            .should().dependOnClassesThat(new DescribedPredicate<>("belong to a forbidden course dependency") {
                @Override public boolean test(JavaClass type) {
                    return contextOf(type).filter(context -> !List.of("courses", "clubs.catalogs", "identity", "platform", "shared").contains(context)
                            || context.equals("clubs.catalogs") && !inPackage(type, BASE_PACKAGE + "clubs.catalogs.application")
                            || context.equals("identity") && !inPackage(type, BASE_PACKAGE + "identity.application")).isPresent();
                }
            });
    static final ArchRule CLUBS_WITHOUT_COURSES = noClasses().that().resideInAPackage(BASE_PACKAGE + "clubs..")
            .should().dependOnClassesThat().resideInAPackage(BASE_PACKAGE + "courses..");

    /**
     * The census classes of E3's signup flow that call `payments.application` directly (the upfront rows and the checkout of a
     * signup, E3-T03). They predate E8's convention; any other census class reaches payments through its own ports.
     */
    static final List<String> SIGNUP_PAYMENT_CALLERS = List.of(BASE_PACKAGE + "clubs.census.application.SignupService",
            BASE_PACKAGE + "clubs.census.application.DemoSignupSeeder");
    /**
     * E8-T01 (fixed conventions; S13 R-13-06, R-13-12, R-13-14): S13 lives in `clubs.census`, which reaches payments only
     * through the ports declared in `clubs.census.application.ports` (E3's signup flow excepted) and the bookings, trainings,
     * waiting lists and activity registrations it cancels only through ports too: those contexts depend on the census.
     */
    static final ArchRule CENSUS_THROUGH_PORTS = noClasses()
            .that(new DescribedPredicate<>("are census classes outside E3's signup payment callers") {
                @Override public boolean test(JavaClass type) {
                    return type.getPackageName().startsWith(BASE_PACKAGE + "clubs.census")
                            && SIGNUP_PAYMENT_CALLERS.stream().noneMatch(caller -> type.getName().equals(caller) || type.getName().startsWith(caller + "$"));
                }
            })
            .should().dependOnClassesThat().resideInAnyPackage(BASE_PACKAGE + "payments..", BASE_PACKAGE + "clubs.bookings..",
                    BASE_PACKAGE + "clubs.training..", BASE_PACKAGE + "clubs.activities..")
            .because("E8-T01: clubs.census → payments.application only through ports in clubs.census.application.ports");

    /**
     * E8-T02 (S12 R-12-10, T-12-12): an issued invoice is immutable. No repository of `payments` declares an `update*` or `save*`
     * method that takes an `Invoice`, an `Invoice.Line` or a collection of lines: only the state fields move
     * (`InvoiceRepository.transition`), and corrections are new invoices.
     */
    static final String INVOICE = BASE_PACKAGE + "payments.persistence.Invoice";
    static final ArchRule INVOICE_LINES_IMMUTABLE = com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods()
            .that().areDeclaredInClassesThat().resideInAPackage(BASE_PACKAGE + "payments..")
            .and().areDeclaredInClassesThat().haveSimpleNameEndingWith("Repository")
            .and().haveNameMatching("(update|save).*")
            .should(new ArchCondition<>("not take an Invoice or its lines") {
                @Override public void check(com.tngtech.archunit.core.domain.JavaMethod method, ConditionEvents events) {
                    for (var type : method.getParameterTypes()) {
                        var names = new java.util.ArrayList<String>(); names.add(type.toErasure().getName());
                        if (type instanceof com.tngtech.archunit.core.domain.JavaParameterizedType parameterized) {
                            parameterized.getActualTypeArguments().forEach(argument -> names.add(argument.toErasure().getName()));
                        }
                        if (names.contains(INVOICE) || names.contains(INVOICE + "$Line")) {
                            events.add(SimpleConditionEvent.violated(method, method.getFullName() + " takes " + type.getName()));
                        }
                    }
                }
            })
            .because("E8-T02: R-12-10 — an invoice's lines, amounts, member and number never change once issued")
            .allowEmptyShould(true);

    /**
     * AUTHZ-03 (pre-production audit, 11-11-2026): the routes that a security chain opens on purpose and whose handlers therefore
     * carry no `@PreAuthorize`. An entry is `{package below com.agilityhub.core}.{Class}.{method}`; keep the reason next to it.
     */
    static final List<String> OPEN_HANDLERS = List.of(
            // Main chain (SecurityConfiguration), permitAll: health, branding, public club pages and the country profile.
            "shared.api.HealthController.health",
            "platform.api.BrandingController.branding", "platform.api.BrandingController.manifest",
            "platform.api.SettingsController.countryProfile", "platform.api.SettingsController.postalCodeTowns",
            "platform.api.PlatformThemeFilesController.publicClubLogo",
            "clubs.catalogs.api.PublicPlansController.publicPlans",
            "clubs.bookings.api.PublicClassScheduleController.timetable",
            "clubs.content.api.PublicClubPagesController.get",
            "clubs.activities.api.PublicActivitiesController.publicActivities",
            "clubs.activities.api.PublicActivitiesController.publicActivity",
            "clubs.activities.api.PublicActivitiesController.publicFile",
            // Main chain, permitAll: the OIDC browser endpoints and the magic-link request (R-01-04, neutral 202).
            "identity.api.OAuthController.discovery", "identity.api.OAuthController.authorize", "identity.api.OAuthController.logout",
            "identity.api.AuthController.magicLink",
            // Token chain (IdentityConfiguration.oauthEndpoints): client authentication and the public keys.
            "identity.api.OAuthController.token", "identity.api.OAuthController.wellKnownJwks", "identity.api.OAuthController.jwks",
            // Main chain, SignedFileRequests and the .ics link (R-08-08): the URL's own signature or token authorises the request.
            "clubs.followup.api.AttachmentsController.putLocal", "clubs.followup.api.AttachmentsController.getLocal",
            "clubs.followup.api.SignupFilesController.upload", "clubs.followup.api.SignupFilesController.download",
            "migration.api.MigrationFilesController.download", "payments.api.RemittanceFilesController.download",
            "clubs.bookings.api.BookingsController.bookingCalendar",
            // Main chain, permitAll: provider webhooks (signature checked by the handler) and the signed unsubscribe link (R-11-08).
            "clubs.messaging.api.BrevoWebhookController.receive", "clubs.messaging.api.SendGridWebhookController.receive",
            "payments.api.StripeWebhookController.receiveStripeEvent",
            "clubs.messaging.api.EmailUnsubscribesController.unsubscribeEmail",
            // COMM-08: the RFC 8058 one-click POST of the List-Unsubscribe header, authorised by the same signed token.
            "clubs.messaging.api.EmailUnsubscribesController.unsubscribeEmailOneClick",
            // Internal chain (E10ContractConfiguration): loopback and private peers only (Caddy's ask and forward_auth).
            "platform.api.InternalDomainsController.allowed", "platform.api.InternalDomainsController.app");

    /**
     * AUTHZ-03 (pre-production audit, 11-11-2026): the main chain ends with `anyRequest().authenticated()` (SecurityConfiguration),
     * so a route's roles come only from `@PreAuthorize`. Every request mapping of a controller declares one, on the method or on
     * its class, or is listed in {@link #OPEN_HANDLERS}; a handler added without a rule would otherwise answer any signed-in
     * account of any role. A listed entry that names no unannotated handler fails too, so the list stays the inventory of open routes.
     */
    static ArchRule handlersDeclareTheirRoles(List<String> open) {
        return com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods()
                .that().areMetaAnnotatedWith(org.springframework.web.bind.annotation.RequestMapping.class)
                .and().areDeclaredInClassesThat().areMetaAnnotatedWith(org.springframework.stereotype.Controller.class)
                .should(new ArchCondition<>("declare @PreAuthorize on the method or its class, or be a listed open route") {
                    private final java.util.Set<String> listed = new java.util.HashSet<>();
                    @Override public void init(java.util.Collection<com.tngtech.archunit.core.domain.JavaMethod> handlers) { listed.clear(); }
                    @Override public void check(com.tngtech.archunit.core.domain.JavaMethod handler, ConditionEvents events) {
                        if (authorized(handler) || authorized(handler.getOwner())) { return; }
                        String owner = handler.getOwner().getName();
                        String name = (owner.startsWith(BASE_PACKAGE) ? owner.substring(BASE_PACKAGE.length()) : owner) + "." + handler.getName();
                        if (open.contains(name)) { listed.add(name); return; }
                        events.add(SimpleConditionEvent.violated(handler, handler.getFullName() + " has no @PreAuthorize and is not a listed open route"));
                    }
                    @Override public void finish(ConditionEvents events) {
                        open.stream().filter(name -> !listed.contains(name)).forEach(name -> events.add(SimpleConditionEvent.violated(name,
                                name + " is listed as an open route but names no handler without @PreAuthorize")));
                    }
                })
                .because("AUTHZ-03: the HTTP chain only requires authentication; the roles of a route are its @PreAuthorize");
    }
    static final ArchRule HANDLER_ROLES = handlersDeclareTheirRoles(OPEN_HANDLERS);

    private static boolean authorized(com.tngtech.archunit.core.domain.properties.CanBeAnnotated element) {
        return element.isAnnotatedWith(org.springframework.security.access.prepost.PreAuthorize.class)
                || element.isMetaAnnotatedWith(org.springframework.security.access.prepost.PreAuthorize.class);
    }

    /**
     * E5-T15 (review E5-T06 #4): a demo seed class is a top-level `Demo*Seeder`, `DemoMembers` or `DemoSeed*` (or a class
     * nested in one), never in an `..api..` package: not any `Demo*` name (`DemoIdentityService`, a `Demo*Controller`).
     */
    static boolean seedClass(JavaClass type) {
        var top = topLevel(type); String name = top.getSimpleName();
        boolean seed = name.startsWith("Demo") && name.endsWith("Seeder") || name.equals("DemoMembers") || name.startsWith("DemoSeed");
        return seed && !com.tngtech.archunit.core.domain.PackageMatcher.of("..api..").matches(top.getPackageName());
    }

    private static JavaClass topLevel(JavaClass type) {
        var current = type;
        while (current.getEnclosingClass().isPresent()) { current = current.getEnclosingClass().get(); }
        return current;
    }

    private static DescribedPredicate<JavaClass> outside(List<String> allowed, String description) {
        return new DescribedPredicate<>(description) {
            @Override public boolean test(JavaClass type) {
                return allowed.stream().noneMatch(bean -> type.getName().equals(bean) || type.getName().startsWith(bean + "$"));
            }
        };
    }

    private static boolean sharedContract(JavaClass type) {
        return inPackage(type, BASE_PACKAGE + "shared.domain")
                || type.getName().equals(BASE_PACKAGE + "shared.persistence.TenantRepository")
                || type.getName().equals(BASE_PACKAGE + "shared.persistence.GlobalRepository");
    }

    private ArchitectureRules() {
    }

    private static Optional<String> contextOf(JavaClass javaClass) {
        return CONTEXTS.stream().filter(context -> inPackage(javaClass, BASE_PACKAGE + context)).findFirst();
    }

    private static boolean inPackage(JavaClass javaClass, String packageName) {
        return javaClass.getPackageName().equals(packageName)
                || javaClass.getPackageName().startsWith(packageName + ".");
    }
}

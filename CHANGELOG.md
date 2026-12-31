# Changelog

## 2026-12-31 — Public classes and signup

- Add an opt-in public timetable with anonymous availability, a public contact phone and an optional signup consent reminder.

## 2026-12-29 — Scheduled prices

- Resolve each monthly fee within its billing month, reject changed invoice previews and return the date constraints for billed price changes.

## 2026-12-20 — Accounting exports

- Add private, tenant-scoped Quantum jobs for provisioned administrators. Return the originating job ID on inline accounting exports.

## 2026-12-18 — Member lists

- Let administrators select and export birthday, full birth date and age independently. Calculate completed years on the club's local date.

## 2026-12-16 — Monthly billing

- Skip members leaving on or before the billing date in previews and runs, including family and advance billing. Keep access through the leave day.

## 2026-12-13 — Attendance and class corrections

- The attendance sheet includes late cancellations separately from editable marks.
- Administrators can correct instructors after a class ends. The correction preserves the historical schedule and attendance, records the change and suppresses schedule change notices.

## 2026-11-29 — Class booking register and activity registrants

- Staff can filter bookings by dog name, local weekday and start time, and class level. Rows include the class’s localized level names. Activity registration rows include the member’s active dogs.

## 2026-11-27 — Historical booking detail

- A booking remains readable when its dog is missing from the club census. Its original dog ID, class and recorded booking and cancellation times are preserved.

## 2026-11-25 — Club reservations and activity notices

- Class and training booking lists expose the recorded cancellation time.
- Activity drafts retain the publication notice preference. Notices use the levels recorded at publication and the member's active club membership and dogs.
- Returning to a member's late-cancelled class uses the original booking, weekly allowance and payment or pack movement, subject to availability.

## 2026-11-23 — Smarter course links

- Day grids and class details resolve the mounted course by ring and session start, independently of the planned placement and free training.

- Courses can store a validated Smarter Agility sharing link. A linked course can be assigned to a ring and later receive its model while keeping the same ID.

## 2026-11-22 — Student search

- Include the registered handler in dog directory searches, including searches filtered by level.

- Repeat under-enrolment warnings daily using the club time zone, link the roster on staff notices, and list outstanding balances by member across all billing periods.

- Reduce Flow checkpoint encoding overhead while preserving the exact JSON representation, private permissions, fsync and atomic replacement. Failed writes retain the previous checkpoint.

- Preserve the organizing club from Flow print headers separately from each competitor’s club, including result readback and member exports. Historical records without this optional metadata remain readable.

- Enable production web push for explicitly selected clubs while retaining hosted storage and other provider policies. Publish the VAPID key only for enabled clubs and require the complete credentials in deployment preflight.

- Count official P/PV/PA and explicit EXC_0 as clear rounds even without numerical penalties. Add per-licence comparisons for the latest three club-calendar years, with outcome/speed sample sizes, elimination rates, dates and grades.

- Import Flow numbered runs (AG1/AG2/JP1/JP2) as their declared discipline without merging distinct run UUIDs. Revisit previously unsupported checkpoints when the result parser changes.

- RSCE statistics now separate per-licence grade, lifetime G1/G2 promotion progress and annual G2/G3 championship point targets under the 2026 regulation. Flow imports renew expired operational API sessions safely.

## Unreleased — Competition statistics

- Preserve Flow counted official points and simultaneous PA/PV awards; add a resumable, tenant-checked operational importer for historical and weekly results.

- Keep member data ZIP exports available with translated competition-result summary labels in every locale.
- Add tenant-scoped FCAG standings and FlowAgility results, reviewed imports with exact licence suggestions, revision protection and privacy export/erasure.
- Add optional per-club Flow session authentication from the deployment environment; real authenticated HTTP validation remains pending.

## 2026-11-15 — Public logo loading

- Serve published club logos directly, with an ETag and a five-minute browser cache, eliminating the signed-download redirect and repeated image transfers during navigation. Replacement logos keep distinct URLs. Private attachment downloads retain their existing policy.

## 2026-11-15 — Explicit per-club Stripe live activation

- Permit reviewed clubs to use live Stripe with `STRIPE_LIVE_ENABLED_CLUB_IDS` while retaining the hosted private-volume and messaging policies; empty remains test-only.
- Apply the same club scope to provider configuration, outbound calls and signed webhooks; reject other clubs, missing event modes and cross-mode events.
- Accept account-scoped restricted Stripe keys alongside secret keys, retaining mode validation, encrypted storage and the mandatory connection test before saving.

## 2026-11-15 — Activity-publication email control

- Allow a club-scoped operational hold on activity-publication emails while retaining in-app notices, including a check before sending queued messages.

## 2026-11-13 — Class times and student/administration feedback

- Accept whole-minute start/end times for manually created and edited classes, independently of generated time bands; retain opening-hour, conflict and version checks.
- Expose saved invoice previews on billing-period reads without generating invoices or collections.
- Describe empty packs without an expiry date in the booking contract.

## 2026-11-12 — Dog category drilldown and instructor links

- Expose dog birth dates as a selectable list/export column with the existing tenant-scoped category/status filters and assignment-date sorting. Instructor access still excludes member birth dates.
- Include the dog identifier in attendance waiting-list entries and staff-only training occupants so instructors can open the student record from every dog name.

## 2026-11-11 — Class notice history and existing-member signup

- Add an administrator-only, tenant-scoped class notice history with recipient deduplication, stable newest-first pagination and club-local today counts.
- Public identity checks direct existing members to sign in without sending a recognition email. Keep authenticated additional-dog signup and readmission behavior.
- Update the club's transfer instructions and cash-payment conditions in instance seeds; existing clubs need the narrow configuration update recorded in operations evidence.

## 2026-11-09 — Incomplete census records and member app feedback

- Include every active catalog level, including pending/therapy, in dashboard dog-level totals without changing progression eligibility. Verify that private member notes stay out of member and impersonated projections.

## 2026-11-07 — Family administration and planned maintenance

- Share dog views and permitted member operations across active family groups while preserving restricted instructor impersonation. Expose each member's plan and the family-holder list field.
- Allow administrators to explicitly cancel a pending signup checkout before validating a changed plan; dry runs remain read-only and late provider completions retain reconciliation.
- Serve a self-contained maintenance page from a persistent deployment flag and return 404 for missing versioned SPA assets.

## 2026-11-06 — Signup payments and training intervals

- Separate upfront CARD/BANK_TRANSFER/CASH from recurring SEPA_DD/MANUAL on signup and additional-dog requests. Manual payments stay due until confirmed; keep older clients compatible.
- Split each generated daily band into complete training intervals and fill uncovered opening hours on the wall-clock grid. Listing, booking and locking share the same grid.

## 2026-11-05 — Daily schedule bands and administration feedback

- Freeze all daily template bands when generating a week, including unused bands, and backfill existing generated weeks once. New classes and 30-minute trainings use their day’s starts.
- Allow minute-precision activities, upcoming/all filters, and deletion after cancellation without repeating notifications.
- Restrict impersonated notification feeds and read operations to the selected member. Require plan conditions only for plans offered at signup.

## 2026-11-04 — Invoice adjustments and remittance Excel

- Schedule signed, one-off or monthly adjustments for selected members or the entire club. Preview and issue the same totals, including family billing. Download a remittance as one Excel row per bank debit.
- Allow a selected club to email applicants on signup submission and rejection while general email is disabled. Add Brevo transactional SMS with a separate delivery switch.
- Render security email subjects, actions and footers with the configured installation or tenant brand in Catalan, Spanish and English.

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Josep feedback 8 November 2026

- Initialize missing FCAG license categories from RSCE once, preserve independent edits and explicitly empty categories, and retain them during later Playoff imports. Legacy initialization excludes erased records and CLI runs, and uses tenant/id/version guards.

- Josep feedback 20261105-3: allow correction/removal of unbilled price history, preserve billed price protections, and expose confirmed plan/price removal with plan deactivation fallback.
- Serialize invoice generation with catalog writes and invalidate prior billing simulations when an unbilled price is removed.

- Admins can request a single club-branded welcome email for an active member while automatic messages are disabled. Add a club-scoped Brevo SMS switch, draft-week reset and updated signup and billing defaults.

- The admin notification log searches safe stored subjects and recipient identity within the club. Brevo temporary rejections retain a sanitized diagnostic and receipt time without permanent suppression, resending or changing provider acceptance into delivery; subsequent delivery remains possible.

- Large census pages batch related-row lookups across the selected page. Pending-signup facets read dog status directly, and filtered-array selection retains only required child fields and predicate dependencies. Preserve tenant predicates, related-array contents, stable ordering and full/sparse page contracts.

- Weekly booking-limit details expose the booking state, including late cancellation, without attendance data (Josep feedback, 2026-11-01).

- Census and audit filter-value queries compute only the fields needed for filtering and counting. Nested census lookups skip unused presentation data while preserving tenant predicates, derived fields, search semantics and distinct per-document facet counts. Page enrichment reloads selected ids in one batch, including the 1,000-row option, and restores stable sorting.

- Audit lists defer presentation joins until after pagination and use an indexed member-id lookup for impersonation names, avoiding a census read for every entry without impersonation. Historical names, tenant isolation, legacy metadata, filters and exports retain their existing behavior.

- 2026-10-30 evening feedback (`20263010-1_Josep.docx`): render census exports as readable values and a repeated-header PDF table; defer census presentation joins until after pagination while retaining filter/search semantics. Exclude cancelled classes from the active calendar. Read existing image consent in onboarding and allow profile-only completion when the current policies are already accepted; retain consent validation and the impersonation write restriction.

- Census dog lists, member dog summaries and member overviews include short-lived signed photo URLs. Sign the projected page without per-dog database reads, keep sparse fields and tenant restrictions, and never expose raw photo keys.

- Password recovery can be enabled independently with `EMAIL_RECOVERY_ENABLED` while general email stays disabled. Only issued RESET tokens select the recovery provider; other notifications remain terminal skips. Provider/webhook validation and deployment checks apply to recovery-only mode.

- 2026-10-30 club feedback: administrators can add an active dog to an existing member and explicitly consolidate duplicate members after a versioned conflict preview, preserving source history and invoices. Attendance corrections by administrators or assigned instructors restore notice-cancelled bookings and pack balances atomically when capacity and eligibility allow. Dog handler identity is explicit, and staff daily calendars retain their DRAFT filter. The merged-member links have a nullable contract for typed signup views.

- 2026-10-29 planning incident: template coverage skips the unassigned-level census group, so active dogs without a level no longer cause an internal error. Existing progression rows and their counts are preserved.

- 2026-10-28 Stripe test rehearsal: use Checkout's `allowed_payment_method_types` filter for saved-card setup and payments. Stripe API 2026-09-30 rejects the removed `payment_method_types` input; both flows retain the card-only restriction. The disposable billing smoke shares fresh vault keys between the seed and API containers so the API can read encrypted fixture bank accounts.

- 2026-10-28 flow audit F08: Caddy returns a no-store, retryable 503 page for browser navigation when the gateway or club routing upstream is unavailable, and structured JSON for API clients. Application errors, tenant routing, authorization and signed-URL privacy are preserved. Six real-Caddy failure/recovery checks cover the behavior.

- 2026-10-26 internal review: `EMAIL_DELIVERY_ENABLED=false` with the explicit hosted-demo policy disables every software email without provider keys, local mailboxes or a future send queue. SYSTEM and engine deliveries record `SKIPPED_NOT_ALLOWED`; password login and in-app notifications remain available. Default production email remains enabled and requires provider credentials.

- 2026-10-26 Brevo provider: select Brevo transactional API with a verified platform sender and the existing hosted-demo allowlist. Authenticate callbacks with a separate bearer secret, correlate tenant/recipient/message, deduplicate event outcomes, and suppress permanent failures without treating temporary bounces as permanent. SendGrid remains the default. Provider credentials and environment inventory are documented; real account/domain/delivery verification is separate.

- 2026-10-26 hosted demo policy: explicit `HOSTED_DEMO_ENABLED` under a deployed profile requires an exact email recipient allowlist around real SendGrid; SMS is refused and push unavailable without constructing Twilio/VAPID clients. Normal production still requires their credentials. Stripe configuration and outbound operations reject live mode, and demo webhooks require test configuration plus `livemode=false`. Release preflight validates the same operator configuration. Local/test helpers, demo-seed restrictions, storage and backup requirements remain unchanged. Evidence: `roadmap/evidence/2026-10-26-hosted-demo-policy/`.

- 2026-10-24 local functional audit fixes:
  - INC-91: normalize legacy image consent consistently in member detail, history, list/filter/export and signup warnings; only explicit boolean consent grants image rights. Preserve S03's documented privacy acceptance (`acceptedAt` and `version`), ledger history and tenant boundaries; demo census now writes canonical `granted`.
  - INC-94: package a separate `club-canic-demo.yaml` with fictional public identity, ca/es/en nonoperative manual-payment instructions and no Learn link. The approved production definition is unchanged; complete demo seeding preserves the safe instructions used by signup and applicant notifications.
  - Verification and local image evidence: `roadmap/evidence/2026-10-24-functional-fixes-api/`. No deployment or external provider operation.

- 2026-10-23 technical completion and review (local; demo deployment follows separately):
  - S18: add `migration:welcome` with staff-first batches, seven-day WELCOME links, ca/es/en migrated copy, dry-run and durable account claims that prevent duplicate or uncertain resends. CLI commands disable scheduled jobs even when deployment configuration enables them.
  - S18: preserve the input manifest and mapping fingerprint; generate private encrypted production migration reports with authorized, audited download and a fixed expiry. Report publication can recover without reapplying imported business data. Anonymization now enforces private input paths; `--env=production --reset` is rejected explicitly.
  - S18: add explicit `--steps`, exact-input `--resume-run`, per-stage batches/checkpoints and selected-field writes. Production `--allow-reapply` requires a private written confirmation bound to the latest run, club, candidate manifest, cut-over and selection; it preserves unsupported-transition and production-reset guards. See `docs/MIGRATION_STEPS.md`.
  - INC-86: placements persist optional tunnel control points in ring coordinates, keeping saved geometry stable when the source course changes. Existing placements retain their legacy fallback. See `docs/openapi/CHANGELOG.md`.
  - API review: retry duplicate-key activity transactions, project only required erased-census fields, tolerate only IndexNotFound in concurrent TTL-index replacement, and keep signup review available when a requested plan has ambiguous prices.
  - Release: validate immutable image identity, real SPA artifacts and deployment configuration before release; remove the unused inherited Pebble executable from the Java image. Correct mixed passed/skipped specification trace status and exercise Python regression checks in CI.
  - Scope and validation evidence: `roadmap/evidence/2026-10-23-review/README.md` and `roadmap/evidence/2026-10-23-migration-steps-review/`. Historical organizer verification is unchanged.

- E11-T12 (the E11 gate run, api; ruling E165): no product change. INC-87, test only: `PlansIT` removes its clubs' prices (the BSON-date twins `price-twin`/`price-line-twin`) after each test, and `PriceDatesIT` starts each test without another club's BSON-date price start, so the global startup twin scan it asserts on sees only its own club (red with `PlansIT` first, green after). The gate's evidence is in `roadmap/evidence/E11-T12/`: clean verify, every spec id traced, every smoke, seeds twice, snapshot drift, PITest on the three packages (delta method), the security inventory, the image, its scan and the Compose proof.

- E11-T21 (ruling E162): S18 R-18-11b (h), the Playoff load's tolerant reader of `rebuts.csv`, `packs.csv`, `previsio.csv`, `mandats.csv` and `pagat_fins.csv` reads one record per line. A quote left open at the end of its line breaks that line only (a warning on it). The next line starts clean, so a quoted valid row after it is no longer swallowed (a lost «paid until» override or receipt). The census files keep quoted line breaks. No contract change. `docs/DEPLOY.md`: the runbook line.

- E11-T19 round 2 (ruling E161): every grant on the console's product host, the brand's values, and E11-T13 round 2's leftovers. Contract: `/oauth2/token` descriptions, `SignupProposals.planId`/`priceId` nullable (`docs/openapi/CHANGELOG.md`).
  - S01 R-01-02: the product host renews or redeems no club-bound refresh token or authorization code (`invalid_grant`; the OIDC refresh restored its club there), and every grant of another client there is `404 UNKNOWN_HOST` (`TenantFilter`, before the optional-host grants).
  - The product `/branding` and the template club's theme are the web's light «AgilityHub» preset: `primary #1d1d1f`, white background, Montserrat, 8 px, `mode: light`.
  - S04: an add-dog without a plan, an empty offer and a twinned own plan → `409 PRICE_OVERLAP`; D2 checks twins at today and at each dog's submission date.

- E11-T19: the console signs in on its product host (ruling E157), the product branding preset is the AgilityHub brand, and the api minors of the 21-10 verifications. Contract: descriptions of `/oauth2/token` and `/auth/magic-link`, and `PlatformDomain.checkedAt`/`failedChecks` (`docs/openapi/CHANGELOG.md`).
  - S01 R-01-02 (E157): on a product host other than the ID's, `clubs-admin`'s password, magic-link, handoff and refresh grants issue a token without club context to an `AGILITYHUB_ADMIN` (refresh cookie on that host, rotation and grace as on a club host) and `403 PLATFORM_ONLY` to anyone else; the magic link points to `https://{product host}/activacio`. `id-web` and `clubs-app` keep `404 UNKNOWN_HOST` there; club hosts are unchanged. `PLATFORM_ONLY` joins the S01 row of `CATALEG_ERRORS.md`; S01 and S17 §2 (api copies) cite the exception.
  - The product `/branding` and the template club's theme are one theme: dark `#1D1D1F` base, Montserrat, `mode: dark` (`TemplateClubSeedTest` keeps them equal). The accent and radius stay `#2563EB`/`8px` until the web's `--ah-product-*` values are confirmed (report, question 1).
  - `GET /plans`: a twinned concept has no `priceLine` (ruling E138); `bin/e8-smoke` adds a twin, gets the simulation's `409 PRICE_OVERLAP`, removes it and goes on; `bin/e10-smoke` signs the console in on the product host.
  - `PATCH /platform/clubs/{id}`: the Legal refusal names `legal.imageConsentText.<locale>` in `fieldErrors[]`; the console's `domains[]` carry `checkedAt` and `failedChecks`. The `E138_…` tests take their rule ids (`R_05_15_…`, `R_04_09_…`).
- E11-T15 round 2: money and the day-D load (ruling E156). Contract: `BillingIncidentCode` gains `NO_PAYMENT_METHOD` and `MANDATE_PENDING`; the rollback's `confirmation` also accepts `FITXER_NO_ENVIAT` (snapshot and `docs/openapi/CHANGELOG.md`).
  - S12 R-12-04: a family holder without a payment method keeps its group and is the incident `NO_PAYMENT_METHOD`; its months are caught up once, when the method returns (the members were billed on their own and then again by the holder's catch-up).
  - S12 R-12-07: a `SEPA_DD` member without a usable mandate (no reference, one pain.008 refuses, or no signature) is the incident `MANDATE_PENDING` and the run skips it, instead of `422 SEPA_NOT_CONFIGURED {memberIds}` for the whole remittance; a waiting manual receipt of such a member waits too.
  - S12 R-12-14: `FITXER_NO_ENVIAT` lifts only `COLLECTION_DATE_PASSED`; the rollback's audit entry records the word. S12 R-12-12: the creditor identifier's check digits must be canonical (02–98).
  - S13 R-13-16: the reactivation refuses a `nextInvoiceDate` before the club's current month. S04 R-04-15: when the validation charges the first month, the next receipt is at least the 1st of the following month.
  - S18: `pagat_fins.csv` reaches the member through every record of the person; one short, long or broken row of `rebuts.csv`, `packs.csv`, `previsio.csv`, `mandats.csv` or `pagat_fins.csv` (and an unreadable forecast row) is a warning; a corrected `NUMBER_CONFLICT` gets its mandate signed on the cut-over on reapply; `--cut-over` is mandatory for a production load.
  - Demo seed: the monthly members' first date is the 1st of the month after the club's today when seeded after the reference month, so `bin/e8-smoke` bills one month again. `docs/DEPLOY.md`: the runbook lines of round 2.
- E11-T18: the template club's starter catalogs (A41.1, ruling E153) and the api's error messages in tu/tú (A40.4). No contract change.
  - `seeds/club-template-default.yaml` (S17 R-17-08/R-17-13, §13 #5 resolved): 6 levels, 2 rings, 5 plans with their current EUR prices, 3 FAQ categories with one R-05-21b placeholder each, and the 52 templated notification codes, every text in ca/es/en and none naming a club. D19's «Catàlegs base» clones them part by part. The template now declares its modules (`FREE_TRAINING`, `BILLING`, `PACKS`, `SINGLE_CLASS`, `WAITLIST`, `FAQ`, `PUSH`) instead of the `MINIM` preset; a club that clones `PLANS` needs `PACKS` and `SINGLE_CLASS`.
  - `bin/e10-smoke` turns `SINGLE_CLASS` on for the second club, clones the five parts one at a time and checks their row counts, the `LOCALE_OMITTED` warnings, the `409 CATALOG_NOT_EMPTY` of a second clone and what the invited admin lists.
  - `messages_{ca,es}.properties`: the 26 error messages of A40.4 take the wording the web adopts in E11-W05 (`INTERNAL_ERROR` keeps `{traceId}`; `en` unchanged). None of them used «vosaltres»/«usted» before; the wording differed.
  - `seeds/README.md`: the starter set, and 52 templated codes (N-55 included).
- E11-T16: RGPD and support-access follow-ups of the audit of 21-10 (ruling E145), and INC-82. No contract change (`bin/openapi-snapshot`: no diff).
  - S14 R-14-15 (S1): an erased member's name as the booker or canceller of another member's booking, and as the registrant of another member's activity registration, goes too. Another applicant's `FOUND` family claim on the erased holder keeps `status` and `holderMemberId` without `holderName`/`dogName` (the census version moves).
  - S14 R-14-15 / S15 R-15-19 (S2): the erasure deletes the `FAILED` outbox records about its subject as well as the `PUBLISHED` ones, and unsets the dog names of P3's run traces (`job_runs.items.detail.attendances[].dogName`). The monthly `retention-sweep` gets the `PURGE_ERASED_TRACES` task (counter `erasedTracesPurged`): records published after the erasure and traces stored after it.
  - S17 R-17-10 (S3): a support token gets `403 SUPPORT_RESTRICTED` on `POST`/`DELETE /members/{id}/erasure` (the `GET` stays readable), in the request filter and in the handlers (`@SupportRestricted`). `DELETE /support-accesses/{id}` joins the filter's pattern. `SecurityInventoryIT` checks that the shapes, the pattern and the annotations agree.
  - R-08-07 (S4): `BookingTransactions` retries a `DuplicateKey` like the other writers (`TransactionRetries.conflict`).
  - INC-82: the impersonation-grant and security-event TTL indexes change their retention by drop + create, never `collMod`, which the production `readWrite` user cannot run (`TtlIndexUpgradeIT` on an authenticated Mongo 7).
  - CI runs `deploy/test_e11_t09.py`. Caddy's `forward_auth` ask drops `X-Forwarded-Uri`/`X-Forwarded-Method`. DEPLOY.md notes that the Maven wrapper's distribution download has no retry.
  - Round 2: the monthly sweep skips a `null` id in an outbox record instead of failing the club's run; a new `RetentionTask` (`clubs.catalogs` `InstructorTraces`, item `Instructor` · `PURGE_ERASED_TRACES`, counter `erasedInstructorTracesPurged`) deletes the late `InstructorChanged` records of an erased instructor-member; the erased account's name also leaves other members' follow-up tasks (`createdBy`/`updatedBy`/`doneBy`/`deletedBy`) and other dogs' `remarksMeta.updatedByName`; both TTL guards check the index key, not only the name; S14 R-14-15/R-14-16 (g) and S15 R-15-13/R-15-19 carry the changes. One contract change, description only (`startSupportAccess`), in `docs/openapi/CHANGELOG.md`.
- E11-T17: the api correction pass, part 7 (rulings E149–E151). One contract change, in `docs/openapi/CHANGELOG.md`: the courses lists' `x-columns` gain `updatedAt` (E154).
  - S04 §5, R-04-26 (INC-39.2, E149): a `PARTIAL` row that goes to a checkout is closed as E39b closes it (`CANCELLED`, and a `PAID` correction that keeps the cash: `MANUAL`, its `paidAt`, its amount, and its S12 channel and reference). A new `DUE` row for the rest is the one checked out (`STRIPE`, the provider's `paidAt`). An expired session gives that row back `DUE`. One provider per row; `UpfrontPaymentSucceeded.amountPaid` is the rest. Both checkout routes (`POST /checkout-sessions` with a signup token or with `upfrontPaymentIds`).
  - S09 §8, `CATALEG_NOTIFICACIONS` N-06 (INC-40.10, E150): a training booking the club makes sends N-47 only, no longer N-06 as well.
  - S14 R-14-10: `@Audited(events = …)` names the events an entry links. Each training audit entry of the club links its own `TrainingBooked`/`TrainingCancelled`, published first, never another booking's of the same batch.
  - S08 §3, S15 R-15-19: seat locks written before `lockedAt` existed get it at start-up, so the TTL drops them and P9 counts them.
  - S06 R-06-09: a pure reorder of a class's instructors no longer writes `CLASS_UPDATED_WITH_BOOKINGS`.
  - S14 §8: N-50's `OPEN_EXPORT` carries `params.jobId`, and its e-mail link opens `/perfil?jobId=`.
  - Docs: S04 WP-04-2 no longer names `UpfrontAllocator`. The 16 MB log `roadmap/evidence/E11-T10/66-inc40-jobs-all-its.log` is trimmed to 16 KB.
- E11-T15: pre-launch money fixes from the audit of 21-10 (rulings E145–E147). The contract changes are listed in `docs/openapi/CHANGELOG.md`.
  - S12 R-12-01/06 (F1): a pack member moving to a monthly plan gets its first `nextInvoiceDate`. `POST /members/{id}/plan-change` takes an optional `nextInvoiceDate`; without one, the default is `billing.nextInvoiceDayOfMonth` of next month.
  - S12 R-12-04 (F2): a family holder without a payment method, or past its last billed month, pays for nobody. Its members are billed on their own.
  - S12 R-12-07 (F1/F3): an `ACTIVE` monthly member without a date is the new incident `NO_NEXT_INVOICE_DATE`, never silently out of the month. `PUT /members/{id}/next-invoice-date` (E146) sets the date, audited `MEMBER_UPDATED` with the reason.
  - S18 R-18-13 (F3): the optional `pagat_fins.csv` («paid until») gives migrated members a later first date.
  - S12 R-12-02 (F4): a monthly member is billed every month from `month(nextInvoiceDate)` to the period, so a month skipped with an incident is billed with the next one.
  - S12 R-12-14/15 (F5, E147): `COLLECTION_DATE_PASSED` blocks the rollback of a remittance still `GENERATED` once its collection date has come. `GET /billing/periods/{period}` gives the remittance's `requestedCollectionDate` and `submissionDue`.
  - S18 R-18-11b (F6): an unreadable row of `rebuts.csv` or `packs.csv` is a warning and is skipped. It no longer refuses the whole load. Dates are read like the census's (`d/M/uuuu`), and a pack's plan goes through the mapping.
  - S18 R-18-08 (F7): a number-conflict SEPA record gets no mandate (`MANDATE_PENDING`). A mandate over 35 characters names its member in `422 SEPA_NOT_CONFIGURED {memberIds}`.
  - S17 R-17-05, S12 R-12-12 (F8): the creditor identifier's mod-97 check digits are verified at the console and again at run time. The test fixtures now carry valid identifiers.
  - S18 R-18-10, R-13-14 (F9): a migrated pack with nothing left is `ACTIVE` with `remaining 0`, and P5a also expires a `CLOSED` pack. The member's automatic leave is then scheduled.
  - `docs/DEPLOY.md` (F10): «Billing and migration facts for the first runs».
  - S12 R-12-19/26 (F11): `POST /invoices` takes an optional `period`.
- E11-T13: api correction pass, part 6 (INC-74, rulings E138 and E139) and the club's risk-review time (INC-41). Contract changes in `docs/openapi/CHANGELOG.md` (2026-10-21 · E11-T13).
  - Rate limits: each route's bucket cache keeps an equal share of the 100 000-bucket bound (4 761), so the total stays bounded; a failing known-clubs lookup (Mongo down) counts the Stripe webhook as `unknown:<ip>` and goes on to the controller instead of a 500 from the filter.
  - Ruling E138: a plan with two current prices of one concept (a legacy start twin of INC-68) leaves `GET /signup` and `GET /public/{clubSlug}/plans`; D2's validation (dry run included) answers `409 PRICE_OVERLAP {planId, concept, priceId, conflictingPriceId}`; the admin's plan list keeps it.
  - Round 2 (E138): no member-facing amount from a twin. `GET /signup` drops the family intro's amount (`familyGroupIntro: null`), the add-dog options and every add-dog quote that would read a twin, and treats a twinned own plan as no longer assignable; `POST /me/dogs/signup` answers `409 PRICE_OVERLAP` with nothing written; D2 answers that 409 before comparing `priceId`, and for an add-dog whose family fare is twinned.
  - `PriceRepository`'s two cross-tenant startup helpers are package-private; a twin removal logs at WARN; the references to a price are `members`, `invoices.lines` and `pending_charges` (DEPLOY.md's twin procedure too). `StoredDays` documents the writer-offset rule and its +13:00 limit.
  - `CATALEG_ERRORS.md`: `PRICE_OVERLAP` in the S12 and S04 rows. S01 §3 `graceSiblingAt` is a marker never read; CONVENCIONS_API §7 defines the «Idempotent» column.
  - S14: an IT proves the platform's cancel deletes a blocked request's pending files at once; `filesCleaned` of the daily `erasures` run counts the files a club's part deletes after its commit.
  - Ruling E139: a run with no active profile is `local` (DEPLOY.md, `BankAccountVault.seal`, the vault test reads `spring.profiles.default` from `application.yml`).
  - INC-41: `ClassCancellation.reviewTime` (`HH:mm` of `classes.riskReviewTime`, only for `RISK_REVIEW`) in the staff class views; `ClassCancellation.byAccountId` is nullable (the risk review cancels as the system). The member's views carry no reason and gain nothing.

- E11-T11: api correction pass, part 5 (the follow-ups of the second rounds of E11-T01 and E11-T02; ruling E134). No contract change.
  - S14 R-14-15: the files of a club erased for an `ACCOUNT` request leave the store once that club's part commits (`ErasureFilesCleanup.cleanAfterCommit`), while the request waits, is `BLOCKED` or is cancelled; `clean` and the daily `erasures` retry process pending files in any status and close only an `ERASING` request.
  - S14 R-14-13: `data.json` keeps only `status` and `holderMemberId` of `familyGroupClaim`; the fail-closed name filter covers `…Names` keys and keeps the actor flag in maps nested under a `…By` key.
  - S14 R-14-15: the erasure also deletes the processed `InstructorChanged` records of the renamed instructor (their diffs carried the old short name).
  - S14 §6: the «Idempotent» column of `DELETE /members/{id}/erasure` and `DELETE /platform/erasure-requests/{id}` says «per estat».
  - S01 R-01-06: the grace's accepted trade-off is written down; `GET /me/sessions` shows each family's most recently used token; the chain guard is a conditional write on the child (`refresh_tokens.graceSiblingAt`).
  - `BankAccountVault`: outside `local`/`test` the application does not start without a usable `BILLING_BANK_KEY`; a keyless vault's refusal is `500 INTERNAL_ERROR` with its cause; the permissive constructor is test-only (`TestBankVaults`).
  - `VenueRepository.freeSlug` answers the slug the club's venue really has.

- E11-T09: api correction pass, part 3 (INC-37, INC-64, INC-69, INC-70, INC-71; ruling E132). Contract changes (descriptions, `PATCH /me` under impersonation) in `docs/openapi/CHANGELOG.md` (2026-10-18 · E11-T09).
  - INC-64: Caddy asks the Core which SPA a verified club host serves (`forward_auth` to the internal `GET /internal/domains/app?host=`, `X-Club-App: clubs | clubs-admin`); `CLUB_ADMIN_HOSTS` and DEPLOY.md's manual step are gone. `bin/deploy-smoke` verifies a back-office host while Caddy runs and checks it serves the back office with no reload.
  - INC-37: `ImpersonationEnded{grantId, reason: LOGOUT·EXPIRED}`, also when a grant runs out (`ImpersonationExpiry`, every minute; grants kept a day after they end); every password check lasts as long as the slowest (T-01-02, ± 20 %); the Learn import takes bcrypt `$2y$/$2a$/$2b$` up to 12 rounds and no longer re-asks a merged account's onboarding; `PATCH /me` refuses an impersonation token; a key rotation waits for the impersonation and support JWTs of the previous key; `magic_link_tokens.ipHash` is a keyed HMAC; N-26 names the device; an admin's rename of a member renames the account of its only club (R-01-14, T-01-23).
  - INC-69: one rule (`RingSetupRules.shownCourseId`) decides the course a setup shows for the member's projection and the member's course read; `placement` is `null` when the shown course was deleted; S16 §5's session diagram uses the code's statuses.
  - INC-70: `jackson-bom` 3.1.7 and `jackson-2-bom` 2.21.7; the scan test rules out only the two retired spring-webmvc exceptions; DEPLOY.md names the changed Compose file and the Micrometer starter.
  - INC-71: `BuildSessionsIT` waits for the stream's `Content-Type` instead of reading it at once.
  - Round 2 (ruling E136/E140): CI's Compose proof (`bin/deploy-smoke --security-only`) no longer crashes after its checks (`deploy/local-proof.py` rebound its `record` helper to a log line; an AST test now refuses a rebound helper); the image's Maven step retries a transient 5xx from the repository (resolver `retryHandler.serviceUnavailable`); the impersonation expiry sweep pages past grants that keep failing (one log line each, the trace at DEBUG); an IT covers the upgrade of the old `expiresAt_1` TTL index; `PasswordHasherTest` bounds every run below by the floor and measures the ±20 % on the fastest run; a real-Caddy test shows the `forward_auth` query escapes a crafted `Host`. No contract change.

- E11-T10: the api correction pass, part 4 (INC-38, INC-39, INC-40 and INC-44's staff grid; ruling E132). Contract changes in `docs/openapi/CHANGELOG.md` (2026-10-18 · E11-T10).
  - INC-44: `GET /training-slots` gives INSTRUCTOR and ADMIN the active rings without free training (capacity 0, classes and blocks, never bookable), also with `FREE_TRAINING` off; members keep `404 MODULE_DISABLED` (`@RequiresModule(exemptRoles)`).
  - INC-38: exports mask the ID document once («38······1P»); an asynchronous export with a number filter renders; audit entries store `entityLabel` (member, dog, parameter, club) and the transaction's `eventIds`, `DATA_EXPORTED` has `details {listKey, rows, filters}` and its actor's name; `MEMBER_CONSENT_CHANGED` is written; a dog's deactivation and reactivation audit their reason; the unblock event carries the lifted reason; E2's staff routes answer `IMPERSONATION_DENIED`; three parameter defaults in ca/es/en; D11/D16/D17 read in batches, plan usage counts in Mongo, two new indexes; a holder who is not ACTIVE pays for nobody; an erasure also strips the name from the audit entries of the member's dogs, those written under a previous owner included.
  - INC-39: a pending readmission freezes the member's D10 routes (the member's own `PUT /me/notification-preferences` stays writable); dead signup classes removed and T-04-07/T-04-22 tested on the production code; `CHECKOUT_PENDING` and `CURRENCY_MISMATCH` on the validation; D2 loads a signup whose plan was deactivated; the family fare counts the dogs of the resulting group when that group is ACTIVE.
  - INC-40: the risk tooltip promises an automatic cancellation only when P2 will act, and writes «7:30»; activity block windows aligned to the slots; `instructorIds` validation; a newly chosen inactive level, instructor or ring is refused; cancellation previews survive a missing person; an instructor reorder sends no N-08b; the hold pre-check writes nothing; a family member cannot take over a live hold; FIFO offers keep their seat and are claimed in queue order (a hold taken before the offer, or a later offer, never blocks the claim, which answers `SEAT_TAKEN` without a seat); the `.ics` has `STATUS` and `SEQUENCE`; training club cancellations keep the admin text and are audited; `seat_locks` expire; the outbox no longer has a 90-day TTL; separate schedulers for the outbox, the tick and the notifications; T-15-29 parity read from the specs; `@Audited` refuses to run without a transaction; the image keeps both Cànic seeds under their own names; a 5xx other than 500/501 answers `500 INTERNAL_ERROR`.

- E11-T01 round 2: S14 RGPD fixes (ruling E132).
  - T-14-19 in full: after the erasure, `GET /invoices/{id}` reads the receipt as «Abonat suprimit #87», and `POST /signup` with the member's old DNI creates a new member (new account, new number), not a readmission.
  - R-14-15: an erased member's `Instructor.shortName` and the attendance summaries its account saved (`ClassSession.attendanceSummary.savedByName`, matched by the new `savedByAccountId` that S10 now stores) become «Abonat suprimit #87». The account stays while another club's membership is not `ERASED` (a `SUSPENDED` one too), now tested and written into R-14-15.
  - `DELETE /platform/erasure-requests/{id}`: the console cancels a `SCHEDULED` or `BLOCKED` account request; the clubs already erased stay erased.
  - N-52: a console request names the product from its configuration; the date is the long date in the e-mail's language and the club's (or platform's) zone.
  - R-14-13: the package's third-party filter is fail-closed (every `…Name`/`…_name` key except the member's own names and the names of things; no name or address inside a `…By` actor).
  - Test names cite the right spec ids (T-14-14/15/16 were other tests).

- E11-T02: the api correction pass (INC-08 … INC-63; rulings E109, E116, E118–E120, E123, E132). Contract changes in `docs/openapi/CHANGELOG.md` (2026-10-17 and 2026-10-18 entries).
  - INC-36 (S01 R-01-06, `auth.refreshReuseGraceSeconds` = 30): a rotated refresh token that comes back inside the grace, while its child is still live, gets a sibling of that child once; the child is never rotated behind its holder, so two tabs or two holders keep their session in whichever order their answers arrive. A family keeps at most two live tokens (an earlier race's leftover is retired with its grace spent) and counts as one session. A second use, a use after the grace, a token whose child has moved on, or a retired token revokes the family (round 2: the first version rotated the live token and could be chained).
  - INC-31: `census:seal-ibans` seals the IBANs stored in clear (dry run, idempotent); D10 and the readmission compare sealed accounts in the vault. Round 2: without `BILLING_BANK_KEY` only the `local` and `test` profiles keep an IBAN in clear, with a WARN; any other profile refuses.
  - INC-47: a transient transaction failure is `409 STALE_VERSION` (never a 500) and releases the key; round 2 declares it on every keyed route through `#/components/responses/StaleVersion`. INC-43: local downloads answer byte ranges (`206`/`416`), declared on the public activity file.
  - INC-61: the club's venue takes the first free slug; round 2 retries a duplicate key from a concurrent first ring with the next suffix, outside the geometry's transaction.
  - INC-08, 09, 12, 13, 14, 42, 44 (api), 46, 48, 50, 51, 52, 53, 54, 57, 58, 62, 63: see the task report (`roadmap/tasks/E11-T02.md`).

- E11-T08: api correction pass, part 2 (INC-65 … INC-68 and the Sentry setting, ruling E131). No contract change.
  - INC-68: a `Price`'s `validFrom`/`validTo` are stored as `YYYY-MM-DD` strings on every write path (`PriceDateConverter` replaces the `@Field(targetType = STRING)` that whole-document writes ignored); a startup runner (`CatalogPersistence`) converts the BSON dates earlier inserts left, idempotently.
  - INC-67: `SecurityInventoryIT` checks that every published anonymous non-`GET` operation has a `RateLimits.Route`; the `STRIPE_WEBHOOK` quota is keyed by `clubId:ip`; an authenticated `CHECKOUT_STATUS` poll counts per account.
  - INC-66: `JndiDomainDns` returns the `A` records its JNDI retry finds instead of «no address»; DEPLOY.md's trusted-domain options say to check the records with `dig` and how a `BROKEN` trusted domain comes back; `ClubRepository.save` documents that it relies on the caller's transaction.
  - INC-65: a support token's `HEAD` is restricted like its `GET`; the console's idempotency club check with another club's `Host` is documented and tested.
  - Sentry: `sentry.logs.enabled: false` replaces `sentry.enable-logs`, which bound to nothing.
- E11-T08 round 2 (ruling E132). Contract: `POST /billing/simulations` and `POST /billing/runs` can answer `409 PRICE_OVERLAP`.
  - INC-67: the `STRIPE_WEBHOOK` bucket keys on the path's club only when it is a club (a one-minute snapshot of the club ids, `ClubConfigService.known`); a made-up id is `unknown:ip`. `RateLimits` keeps one bucket cache per route, so a flood of new keys on one route never resets another route's count.
  - INC-68: one rule reads a legacy BSON date (`StoredDays`, the nearest UTC midnight), in the price converter and in the Playoff planner. The startup conversion removes a legacy twin identical to the price it keeps when nothing names it, and reports the others at every start (`PriceStartTwins count ids`). Billing refuses two prices valid on the same day (`PRICE_OVERLAP {planId, concept, priceId, conflictingPriceId}`). DEPLOY.md documents the time-zone rule and how to resolve a twin by hand.
  - Sentry: the binding test reads every `application*.yml|yaml|properties` on the classpath, each profile document on its own.

- E11-T07: Spring Boot 4.1 and Spring Framework 7 (ruling E129). The HTTP contract, the stored data and the gates are unchanged.
  - Spring Boot 3.5.16 → 4.1.1: Spring Framework 7.0.9, Spring Security 7.1.1 (with the authorization server), Tomcat 11.0.27 (pinned above the managed 11.0.24 for three fixable CRITICAL findings), Netty 4.2, Mongo driver 5.8, Spring Data MongoDB 5.1, JUnit 6, Testcontainers 2.0.5. E11-T03's `tomcat.version` 10.1.x and `netty.version` 4.1.x pins are gone.
  - Boot 4 starters: `spring-boot-starter-webmvc`, `-security-oauth2-resource-server`, `-security-oauth2-authorization-server`, `-aspectj`, and the test starters `-webmvc-test`, `-security-test`, `-data-mongodb-test`, `-actuator-test`. Sentry moves to `sentry-spring-boot-4-starter`, springdoc to 3.0.3 (its 3.0 line keeps swagger-core 2.2.47, so the contract is byte-identical).
  - Jackson stays on 2 (`spring-boot-jackson2`, `spring.http.converters.preferred-json-mapper: jackson2`); Jackson 3 is a later task.
  - MongoDB: `spring.data.mongodb.*` connection keys → `spring.mongodb.*` (also `SPRING_MONGODB_URI` in the local deploy override). The representations Boot 3.5 used are now explicit: `spring.mongodb.representation.uuid: java-legacy`, `spring.data.mongodb.representation.big-decimal: string`. `StoredRepresentationIT` reads documents written the old way and writes them back byte for byte.
  - Health: Boot 4's liveness/readiness groups stay off, so `/actuator/health` still answers `{"status":"UP"}`. The contract's error descriptions are fixed texts (Spring 7 renamed 422's reason phrase to "Unprocessable Content").
  - `bin/security-scan-suppressions.json` is empty: Spring Framework 7.0.9 fixes CVE-2026-47884 and CVE-2026-47890. The suppression mechanism and its tests stay.
  - Code: `IndexOperations.ensureIndex` → `createIndex` (deprecated for removal in Spring Data MongoDB 5); `org.springframework.lang.Nullable` is no longer a nullable marker (JSpecify only); test imports follow Boot 4's modules and Testcontainers 2 (`org.testcontainers.mongodb.MongoDBContainer`, `withReplicaSet()`).

- E10-T03 round 2 (ruling E125):
  - S15 P9's domain re-check counts only an answer without the record. A lookup with no answer (a timeout, SERVFAIL, no network; `DomainDns.LookupFailed`) or a product host with no address is traced `SKIPPED` (`reason: LOOKUP_FAILED` / `PRODUCT_HOST_UNRESOLVED`). It counts nothing, and the domain stays due for the next run, so a resolver hiccup can no longer make a club's domain `BROKEN`. `JndiDomainDns` tells NXDOMAIN apart from a failed lookup, also when the JVM resolver finds no address. The console's verification still answers `422 HOST_NOT_VERIFIED` on a failed lookup.
  - Writes of a club's `domains[]` (console domain writes and full club saves) keep the stored `checkedAt`/`failedChecks`, read in the write's transaction, unless the write itself sets them (a verification, a re-check's status change).
  - `RESTORED`, and the console's re-verification of a `BROKEN` domain, keep the first `verifiedAt`; `checkedAt` is the last check.
  - A re-check's status change that meets a concurrent club write fails its item with `STALE_VERSION`: the run is `PARTIAL` and the domain stays due (tested).
  - `docs/DEPLOY.md`: verify the trusted domains, or set `platform.domainRecheckDays: 0`, until the DNS points at the droplet; what `SKIPPED` means. `POST /api/v1/test/dns` takes `failing: true`, and `bin/e10-smoke` adds a week with no DNS answer (both domains `SKIPPED`).

- E9-T07: ring-setup reads for the members' app (E9-W04's review, ruling E124).
  - R-16-16: a member's `GET /ring-setups/{id}` names the course a placement-only setup shows (`courseId`, the placement's), as every build session's `finish` registers it, and where the placement stands on the ring (`placement`: transform, resolved obstacles, the ring's size). Before, `courseId` was `null` and the members' viewer had nothing to draw. Still only through an `ACTIVE` setup while `courses.showSetupToMembers`.
  - S16 §2: the staff's setup views carry `builtByName` («muntat … per {instructor}»), the builder's account name in the club; the member's view does not.
  - `GET /rings/{id}`: an INSTRUCTOR reads it (reader projection); writes stay ADMIN. `CatalogsIT.T_05_19` now expects this.
  - S16 (the api's copy, E109) follows the contract: the five obstacle statuses of a build session, and `422 BUILD_SESSION_FINISHED` (R-16-11, §6, T-16-10); §6 lists `GET /rings/{id}` for INSTRUCTOR.

- E10-T04 round 2 (ruling E123):
  - R-17-10: a support token's restricted routes are matched on the decoded path Spring routes, and their handlers refuse it too (`@SupportRestricted`, 23 handlers, with a test that every restricted route carries it). Before, `GET /members/%65xport` handed the members' export to a support token.
  - R-17-10: the club's ADMIN ends a live support access (`DELETE /support-accesses/{id}`; audited `SUPPORT_ACCESS_ENDED`, also in the platform audit; `SupportAccessEnded`). Actions taken with a support token are audited `actorRole = PLATFORM`.
  - INC-49: a console key is scoped to the decoded club, its request hash uses the decoded path, and a club that does not exist gets no idempotency row.
  - S17 §5: a non-primary `VERIFIED` or `BROKEN` domain can be removed; the primary one cannot until another is primary. `docs/DEPLOY.md` and the verify operation say that a `clubs-admin` domain needs `CLUB_ADMIN_HOSTS` and a Caddy reload (INC-64).
  - A TXT record split into several strings is joined without spaces (`JndiDomainDns`). `SupportAccessIT` and `ConsoleProviderLockIT` move to `platform.api`.

- E10-T03: E10 integration.
  - S15 P9 re-checks the club's verified domains every `platform.domainRecheckDays` (7; 0 turns it off). The proof is the CNAME, or for an apex domain an address it shares with its app's product host (`DomainDns.addresses`). The run traces each domain (`RECHECK_DOMAIN`; counters `domainsRechecked`, `domainsBroken`, `domainsRestored`). The third failure in a row makes a domain `BROKEN`: Caddy's ask and `/branding` refuse it at once, it is audited `CLUB_DOMAIN_CHANGED` by the system, and `ClubDomainBroken` sends N-43 to every active platform admin. A good re-check restores it (`ClubDomainVerified`). The console re-verifies a `BROKEN` domain with the same address proof (`method: ADDRESS`). The model gains `domains[].checkedAt` and `failedChecks`; a re-apply keeps them.
  - `HOST_NOT_VERIFIED` for a domain without a challenge answers its documented `null` TXT pair. Before, `ApiException` refused null details and it was a `500`.
  - `seed:demo` gives the Cànic's stack the fictional platform account `platform@example.test` (`AGILITYHUB_ADMIN`, no club role; organizer note E118). A second run changes nothing.
  - Local stacks: `POST /api/v1/test/dns` publishes records in the fake resolver, under the test clock's guard. Hosts with no published address resolve to `127.0.0.1` in the `local` profile, so the re-check keeps seeded hosts verified. The image ships `seeds/club-template-default.yaml`.
  - `bin/e10-smoke`: a second club through the console API (definition, theme, modules, catalog clone, SEPA_XML, two domains over the fake DNS, the first admin's invitation, activation). It is usable, and timed, when the invited admin signs in on the club's own back-office host. Then P9's re-check runs through `BROKEN`, N-43 and `RESTORED`.
  - `docs/DEPLOY.md`: the runbook «alta d'un domini de club» (Caddy's on-demand TLS with `ask`, the DNS records, `CLUB_ADMIN_HOSTS`, the weekly re-check and what to do on an N-43).

- E10-T04: the rest of S17's platform API (E114) and INC-49.
  - Club domains (R-17-02/R-17-03): add (`PENDING` with its TXT challenge, `domains[].verificationToken` in the model), verify by a CNAME to the app's product host or the TXT record, make primary, remove while pending. The DNS lookup sits behind the `DomainDns` port (JNDI in staging/prod, a fake in local/test) and runs before the write's transaction. Audited `CLUB_DOMAIN_CHANGED`; `ClubDomainVerified` and `ClubUpdated` (the host cache is evicted after the commit).
  - `GET /internal/domains/allowed` answers Caddy's on-demand TLS `ask`: `200` only for a verified club domain, from the internal network only.
  - Support access (R-17-10): a `SUPPORT` grant of `platform.supportAccessMinutes` and a `clubs-admin` token (`support: true`, `roles: [ADMIN]`, no platform role), re-checked on every request and ended by `/oauth2/revoke` or by losing the platform role. Exports of personal data, SEPA files, member impersonation and the account's credentials answer `403 SUPPORT_RESTRICTED`. Audited `SUPPORT_ACCESS_STARTED` in the club's own audit; every action with it has `origin = PLATFORM_SUPPORT`. `GET /me` gives the banner `support {actorName, expiresAt}`.
  - Public key rotation (R-17-11): shown once, stored as a digest; the replaced key works 24 h more. Audited `PUBLIC_API_KEY_ROTATED`. The answers of the support and key routes are stored sealed for their idempotent replay.
  - INC-49: a keyed `/platform/clubs/{id}/…` request is scoped to the path's club.
  - E115: a club without `legal` answers its public signup; a pending readmission's method counts as a provider user; disabling a provider has the removal's interleaving tests.
  - E118: `GET /platform/clubs/{id}/parameters`; `GET /branding` on a product host answers the product's branding; catalog-clone warnings are `{code, part, from}`.

- E9-T06: build sessions, the follow-ups of E9-T04's review (ruling E118).
  - Keyed `POST /build-sessions`, `/join` and `/{id}/finish` run in their own retried transaction and store their answer there. A write conflict, or a join code already taken, retries the whole request; when the retries run out the answer is `409 STALE_VERSION`, never a `500`.
  - `finish` is not gated by `courses.allowInstructorPublish`. With the switch off, an INSTRUCTOR's finish registers no setup and `setupId` stays `null`. A refreshed setup keeps its `expectedUntil`.
  - The export needs exactly six active markers (`TOO_FEW_MARKERS` / `TOO_MANY_MARKERS`) and exports only those.
  - Each live stream has its own bounded send queue on a sender pool, with a write timeout. A stream ends with its access token, and an outlived session's streams get `finished {ABANDONED}` at the next poll.
  - `finish` lists `RING_WITHOUT_GEOMETRY` in its contract.
  - `deploy/Caddyfile` gets an `(access_log)` snippet that deletes `access_token` from the logged URI. Access logging stays off.
  - Tests show the query token is refused on every other route and never reaches the app's logs.
  - Round 2 (E120): of two finishes of one session at once, one closes it and the other gets `422 BUILD_SESSION_FINISHED` (the setup's write conflict is retried, no longer turned into `409`). The stream senders are capped at 64 (a stream that finds them all busy is closed) and Tomcat's write timeout is set to 20 s (`server.tomcat.connection-timeout`; keep-alive stays 60 s). `POST /build-sessions/join` declares `Idempotency-Key`. CI runs `deploy/test_access_log.py`. The queue-fill stream test no longer depends on the runner's speed.

- E9-T05: E9 integration. `seed:demo` gives the Cànic its S16 data through the services (`courses` section of `seeds/demo-canic.yaml`: the obstacle inventory, Central's and Carretera's geometries with six markers, three club courses from fictional Smarter models, two placements, three active setups, one of them registered by a finished build session); a second run changes nothing. `bin/e9-smoke` rehearses S16's happy path on a disposable stack (library → geometry → placement → build sheet → ring setup → a class's planned placement → live build session → export). The gate's traceability found R-16-10 assigned to no task and still a 501: the build sheet is now served (the client's PDF, uploaded with purpose `BUILD_SHEET`, bound to the placement and read back as `application/pdf`). E117's five points: a class's hidden planned placement is dropped on a ring change with `COURSES` off; N-31's `level` falls back to the AgilityHub level; a member's class carries `plannedPlacement` («Recorregut previst», screen 07) while setups are shown to members; a setup from a placement whose course was deleted is `404` and `hasViewer` reads the live course; a stale placement `PUT` is `409` before the warning policy. No Supabase import (WP-16-G, A6).

- E9-T04: S16 live build sessions are served (R-16-11). A session starts on a placement with every obstacle `NOT_PLACED`, a six-character join code and a QR token; other phones join by either, once. Obstacle taps are last-write-wins and reach every live stream (`GET /build-sessions/{id}/events`, `obstacle`/`finished` events, a 20-second heartbeat comment) right after commit, with a one-second poll as fallback, so two phones see each tap in under two seconds. Only that stream also accepts the token as `?access_token=` (a browser EventSource sends no header). `finish` completes the session and registers the ring's setup like `POST /ring-setups` (kind from the course's discipline; INSTRUCTOR only while `courses.allowInstructorPublish`), or refreshes the active setup that already shows the placement. A session open for `courses.buildSessionMaxHours` takes no more writes, and S15 P9 records it `ABANDONED`. `GET /build-sessions/{id}/export` builds `BuildSessionExportV1` with the planner's spellings; a ring without the six markers A–F is `422 GEOMETRY_INVALID`, and a failed export self-check is now a `500 INTERNAL_ERROR`, no longer a `400 COURSE_MODEL_INVALID` (E98). Build-session writes run in one transaction retried whole on a write conflict, so several phones tapping at once all succeed. E117: a ring-setup dismantle or renewal that races another write of the setup or its ring answers `409 STALE_VERSION` instead of a `500`.
- E9-T03: S16 placements and ring setups are served, with their integrations. A placement stores course-core's obstacles and warnings as sent; a `critical` warning needs an ADMIN's `force` (`COURSE_FORCED_PLACEMENT`), and a `PUT` clears `stale` (R-16-05/06). Registering a setup replaces the ring's active one in the same transaction, points `Ring.activeSetupId` to it and audits `RING_SETUP_REGISTERED`; setups expire by club-local day and can be renewed, dismantled and listed per ring (R-16-07/08). Members see a summary without builder or notes, only while `courses.showSetupToMembers`, and read the course a visible setup shows (R-16-09/16). Integrations: S09's `RingSetupPort` adapter, S06's writable `placementId` on classes and template classes (R-16-13), S15's P5 step f, N-31 with `OPEN_SETUP {ringId}`, and S05's ring deactivation dismantling the active setup. E115 (E9-T02's review): `GET /rings/{id}/marker-sheet` is removed (the client makes the QR sheet); `stats.pathLengthM` is course-core's value sent with the model, never computed in Java; `LEVELS_DISABLED` is a top-level `422` on courses; a course PATCH checks its version before claiming files; placements and setups write the ring and course they rely on, so a concurrent geometry or course removal is `409 STALE_VERSION` for one side instead of a dangling reference; course uploads send `FILE_TOO_LARGE {maxSizeMb}`.
- E8-T12 round 6 (E111): a Stripe dashboard refund with no operation of ours now repays the rows in intervention first, both while pending and when it settles. Before, a direct `succeeded` refund could land on a row with an active booking and leave the intervention's N-55 balance stale. Intervention claims are recomputed from the intent ledger in the order the compensations failed, then row order; they never take part in credit absorption, and they are refreshed once per event, so one event sends at most one N-55 per payment. The invariant oracle now also checks a lower bound: every current claim equals its recomputed due after every generated action.
- ~~E9-T02 prerequisite check: the current published commit still fails the E10-T02 context-boundary and Stripe webhook fixture checks. Courses implementation is blocked pending that repair; this session records evidence without product changes.~~ Superseded (E115): the organizer unblocked E9-T02 the same day, and the E9-T02 entry below records its implementation.
- E9-T02: the S16 course library and ring geometry are served. Club courses, the AgilityHub library (`/platform/courses`) and account courses follow R-16-03's visibility and ownership; models are validated against course-core's schema and stored with `schemaVersion = 1`, their design size and stats read from them; edits are in place with the last ten models in `history`; deletes are soft and refused while an active setup shows the course; `copy-to-club` makes an editable `AGILITYHUB_COPY`. Course files are signed uploads under `{clubId}/courses/` with purpose-specific types and the Smarter source's 512 KB limit, and only the club's own uploads can be attached. Ring geometry is validated (`GEOMETRY_INVALID {violations}`), versioned, audited (`RING_GEOMETRY_CHANGED`), published and marks the ring's placements stale; calibrations and obstacle inventories (a ring's own prevails over the club's) are served. `CourseJsonConverter` falls back for numbers that do not fit a Decimal128; `Challenge.validFrom/validTo` are instants.

### Changed

- E10-T02 round 2 (E108, E109, E112): `"legal": null` is rejected and configuration reads tolerate a club stored without `legal`; console administrator writers take the club team's `team_write_locks`, and payment-method assignment and console provider removal/disabling share a new `provider_write_locks`, with retried console transactions; `catalogs.fromTemplate` resolves template slugs; `SEPA_XML.invoiceSeriesPattern` becomes `billing.invoiceSeriesPattern`; `usage.storageBytes` sums the club's claimed files; the console writes `CLUB_CREATED`, `CLUB_PAYMENT_PROVIDER_CHANGED` and `CLUB_ADMIN_INVITED`; one logo upload route; definition `fieldErrors` name unknown properties and use `REQUIRED`; the Stripe probe stores the account id behind `accountIdMasked`.

- E8-T12 round 5 verified on the current `main` after E110: the host-locked clean verify passes 4,492 unit and 1,952 integration tests, including all 74 payment invariants and the coverage and architecture gates. No product changes were made on resume.

- E8-T12 round 5 verification is blocked by the published CI secret scan on E9-T01's unchanged source manifest (88 findings, confirmed on resume). Product and regression inputs remain unchanged; the incomplete inherited clean run is not counted as a pass. Exact scanner metadata and the repair request are recorded for the organizer.

- E10-T02 implements the first S17 console cut: club provisioning and settings, modules, encrypted provider configuration, onboarding checks, status changes, empty-target catalog cloning, administrator invitations, and configuration-only audit/usage views. Logo uploads use tenant-bound object keys. Suspended clubs retain queued Stripe events. Domains, support access and public-key rotation retain their guarded contracts.

- E10-T02 resume enforces the onboarding-only exception for administrator invitations without a member record, preserves existing-member promotion, and emits the catalogued `ClubPaymentProviderChanged` event without provider values. Identity uses platform application views, and existing contract/webhook tests now exercise the implemented responses and tenant scope. Final host-locked clean verification passes 4,485 unit and 1,938 integration tests, including coverage and architecture gates; all 2,000 tested inputs are unchanged. Final-publish CI remains for organizer verification.

- E10-T01 round 2 verification on the current `main`, without product changes: the host-locked clean verify passes 4,492 unit and 1,952 integration tests, including all nine round-2 S17 contract cases and the coverage and architecture gates.

- E10-T01 verification completed without additional product changes: host-locked clean verification passes 4,479 unit and 1,902 integration tests, including all 37 S17 contract cases and the coverage/architecture gates. The OpenAPI adds only the 25 console/internal operations and 27 schemas; exact commands, test totals and preserved attempt logs are recorded for organizer verification.

- E9-T01 round 2 clean verification passes 4,479 unit and 1,902 integration tests, including all six requested contract corrections and the coverage/architecture gates. The resumed session records the actual exit code, required test-class totals and current Mongo indexes without additional product changes.
- E9-T01 round 2 clean verification passes 4,479 unit and 1,902 integration tests, including all six requested contract corrections and the coverage/architecture gates. The resumed sessions record the actual exit code, required test-class totals and current Mongo indexes without additional product changes. Final handoff confirms the tested inputs are unchanged, two fresh OpenAPI snapshots are byte-identical, planner schema checksums match, and whitespace/scope checks pass.

- E8-T12 round 4 verification completed on the current source: host-locked clean verification passes 4,476 unit and 1,865 integration tests, including all 70 payment invariants and coverage/architecture gates. The tested source matches its isolated snapshot; all changed test classes and immutable attempt evidence are recorded. No additional product changes were needed on resume.

- E11-T06 final verification on `32a4f066`: host-locked clean verify (4,698 unit + 2,057 integration tests, coverage and architecture gates), the security inventory over all 430 published operations, the production-wiring/view-restore/split-IAM rehearsal and the image scan all pass. The full-package mutation gate runs the fresh unit pass plus integration supplements in parts that fit the one-hour deadline, re-runs fresh the 17 classes E10-T03/E10-T04 changed since, and the survivor triage adds `*Survivors3Test` regression tests for `payments`, `bookings` and `identity` (session 11: support access, support bootstrap, demo platform accounts), each proven to kill its mutant by a targeted run. Assertion kills: bookings 98.10 %, identity 98.81 %, payments 93.73 %.

### Fixed

- E9-T01 round 3: ring-setup responses publish required `view` constants (`STAFF` / `MEMBER`) and an explicit discriminator, so each projection validates against exactly one response branch. Member course-detail reads, including impersonated members, honor `courses.showSetupToMembers` with `404 NOT_FOUND` when disabled.

- E10-T01 round 2: publish stable DNS TXT challenge instructions, the guarded platform logo-upload contract, and editable non-secret provider projections. Assert the existing applied-filter list contract and return nested definition errors as `fieldErrors` without input values.

- E8-T13: saved views publish the read-only `system` flag, including the protected shared planned-leave view. Dashboard counters publish pending inactivity and leave requests separately while preserving `pendingRequests`; lifecycle writes refresh the counters after commit, including expired requests, without exposing rolled-back changes.

- E8-T12 round 5 (E107): current manual refund interventions reserve the shared payment intent, so multiple cancelled rows cannot demand the same remaining money. Repayments replace their own claim, and refund or credit changes refresh the claims under the intent lock before credit absorption. Three-row generated sequences now check the combined outstanding balance after every action.

- E10-T01 verification follow-up: error responses explicitly use the canonical JSON media type, including the platform YAML export's 501 and missing-club 404. The universal-list search inventory includes the new console club list. Explicit impersonation denial is scoped to the new console and course routes, preserving existing platform delegates.

- E8-T12 round 4 (E105): one payment-intent ledger now supplies refund allowances, reservation and settlement shares, credit absorption and overpayment reporting. All unbilled credits absorb the whole intent's excess before an admin is notified, even when prior refunds landed on a billed-credit row. The review sequence leaves EUR 2 of unbilled credit and no overpayment notice; generated shared-checkout sequences check absorption and final reporting after every action.

- E9-T01 round 2: the member setup list remains accessible when setup visibility is disabled; its contract specifies null setups. Geometry dimensions retain their published bounds without pre-empting the future `GEOMETRY_INVALID` check. Club-owned courses cannot be published as `PUBLIC`, while account authors retain that option. Challenge attempts publish `201`; arbitrary JSON uses the language-neutral `AnyJson` schema. Fixtures and spec-id test names follow the corrected contract.

- E8-T12 round 3 (E104): billed-credit overpayment is calculated once across the whole Stripe intent, after settlement and unbilled-credit reductions. Pending refund placement cannot create an overpayment notification. Shared-checkout regressions cover both pending-refund outcomes and both credit locations; the generator now bills credits and independently checks reported versus actual capture-wide overpayment.

- E8-T12 round 2 (E103): shared checkout rows use one serialized refund allowance per Stripe payment intent, with consistent allocation of local and dashboard reservations and settlements. External repayments of expired captures reconcile against their original late-refund operation; N-55 reports only the remainder after settled and pending repayments and closes the balance at zero. Regressions cover both settlement orders, concurrent rows, shared cancellation credits, and generated shared-checkout and late-repayment sequences.
- E8-T12 round 2: `main` compiles and tests again (CI of `32e9cda` and `05d0dd5` failed at test compilation). Three E11-T06 tests are aligned with the current payment code and test isolation: `PaymentRefundsSurvivorsTest` (removed `refundCompensation`, enabled refund provider, intent-wide allowance), `BillingRunServiceSurvivorsTest` (the kept skipped entry is the month incident's) and `SecurityInventoryIT` (shared club fixture saved once).
  Clean verification now passes 4,468 unit and 1,846 integration tests. Evidence includes every changed test class and checks the Maven exit; interrupted evidence runs stop their child processes.

- E8-T12: pending Stripe dashboard refunds reserve captured funds and reduce unbilled credits before billing, without counting operation-linked refunds twice. Failed late refunds from expired booking or signup checkouts resolve their stored target and emit the existing admin intervention audit and N-55 once, using the late capture amount. Generated payment sequences now cover both paths.

- E8-T11 round 2 (E101): dashboard refunds reduce an unbilled credit with pending refund reservations included. Manual interventions use the approved `PAYMENT_REFUND_INTERVENTION` audit action and N-55 admin APP+EMAIL notification through the transactional outbox; their outstanding balance updates when another refund fails or an admin reserves repayment. Billed-credit interventions warn only once after commit. CI gives each main push an independent run, cancels only superseded pull requests, and allows 60 minutes for the test job; older successful runs keep their immutable image tag without replacing the current main image.

- E8-T11: an outage of a club's Stripe access (invalid or revoked key, HTTP 401/403, exhausted 429, provider disabled mid-call) no longer turns automatic cancellation and late-confirmation refunds into manual work: they wait like a disabled provider's, spend no attempt and go out once the outage passes; only Stripe's failure or refusal of a compensation stops it. The compensation cap that reused `billing.stripeMaxAttempts` is removed (one supplement per other refund that failed). A needed intervention writes a `PAYMENT_REFUNDED` audit entry on the member (`reason = COMPENSATION_INTERVENTION`, `details.owed`) and one WARN after commit. A refund made in Stripe's dashboard after a CREDIT shrinks the unbilled credit (voided at zero); against a billed credit it is reported as `REFUND_OVER_CREDIT` with `details.overpaid`. The ledger generator adds dashboard refunds, outage/refusal answers and Stripe's own over-refund refusal.
- E11-T06: every handled 500 (unexpected exceptions, framework 5xx and `INTERNAL_ERROR` answers such as a Stripe outage) reaches scrubbed Sentry telemetry once, with the response trace id; an expired SSE request or a client that went away is not reported. Token quotas use the authentication email normalizer, and privacy filters cover parenthesized phone numbers. Checkout polling and Stripe callbacks have independent quotas, and the signed remittance-file download counts in the signed-file quota. The security inventory includes all E8 routes. Local deployment uses production Mongo properties, backup inventory excludes `system.views`, and pre-deploy restore verification selects the recovery environment.
- E11-T06: adds mutation regression tests for `payments`, `bookings` and `identity`. The mutation profile selects complete packages, including generated SEPA classes, and starts without cached history by default; `bin/mutation-gate` scores assertion kills over all generated mutations, with uncovered mutants, timeouts and errors retained in the denominator. Historical bounded-run evidence is separate from the current full-package verification.
- E11-T06: each integration-test JVM writes local exports under its own `target/test-exports/<pid>`, so parallel test JVMs (PIT minions) no longer make the remittance "nothing written" checks fail.

- E8-T10 round 3: notification delivery and accepted-delivery claims use a deterministic total order, so the reset fence registers only the selected tenant. The dependency audit records a version-specific CVE-2026-47890 exception through 2026-12-07 under the existing policy; an architecture check prevents the affected SSE view-fragment rendering.

- E8-T09 round 5: a captured payment's money follows written ledger invariants (`CapturedPaymentLedger`), checked after every step of 80 seeded generated event sequences. A cancellation records one REFUND or CREDIT obligation; a refund that fails later grows an unbilled credit, or leaves the remainder recorded for an admin once the credit is billed. A failed compensation refund is terminal instead of being replaced, and compensation commands stay within `billing.stripeMaxAttempts`. Refund reconciliation commits with Stripe disabled, and refund commands wait for re-enabling without spending attempts. Admin refunds can no longer take money a credit already returned.

- E8-T09 round 4: definitive Stripe card/content rejections release exhausted refund reservations while concurrent-key, network and server outcomes retain reconciliation safeguards. Cancellation refunds retain their full obligation and schedule an idempotent supplement when an earlier partial refund fails. The CI secret-policy check uses deterministic synthetic values and verifies each expected detection location, eliminating random stopword failures without relaxing the scanner policy.

- E8-T10 round 2: all tenant Mongo mutations, including saved views and context-free workers, participate in the transactional reset fence; unfinished writers and legacy checkpoints block reset. Standalone writes retry aborted transactions without replaying uncertain commits. Reconciliation checks the import lease before and after its simulation and event writes, rolling back stale workers. Recovery tests now use S18's T-18-13 identifier.

- E8-T09 round 3: uncertain charges and refunds stop replaying before Stripe's 24-hour key retention ends, and legacy commands with unknown submission times await reconciliation. Refund webhooks complete lost-response commands atomically with settlement, preserving the exact remaining refundable amount. Exhausted HTTP 429 rejections release reservations only when no earlier submission remains uncertain.

- E8-T10: interrupted Playoff loads restart under a fenced lease without duplicating committed receipts. Reset checks the tenant write counter and deletes under one transaction lock, refusing later writes even in the same millisecond. Reimported future leave dates update their requests; removed dates are rejected before writing. Monthly billing reminders clamp days 29–31 to month end. Security suppressions reject future recording dates, and the whitespace checker accepts the task base commit to cover committed changes.

- E8-T09 round 2: provider commands claim an exclusive lease and fence stale workers; Stripe authentication rejections release refund reservations only when no earlier submission is uncertain. Cancelled invoices no longer strand runs, and Stripe retries of originally SEPA/manual invoices delay completion until settled. Immediate and deferred refund audits carry trusted webhook provenance.

- E8-T09: uncertain Stripe charges keep their original operation pending reconciliation; refunds rejected before submission release their reservations. Refunds use each row’s Stripe capture, retain cancellation compensation after a partial refund, and audit successful settlement and reversals once. Billing runs wait for every Stripe collection and refresh late totals. Reactivation completes dog deactivation, lifecycle cancellations use locked class times, leave metadata belongs to the audited transition, and inactivity notices include both frozen fees and an open-ended variant in ca/es/en.

- E8-T06 round 2: Playoff receipt/member and number conflicts warn and skip only the affected receipt; future leaves import an approved migrated request, malformed mandate dates produce report rows, and ambiguous packs follow source-record order. P5 signup plans respect the daily reminder mark. Demo pending charges now link to real classes, bookings and attendance. Reset audits keep the target tenant, and photo migration respects the readmission freeze and rejects IPv6 unique-local and shared IPv4 addresses. Regression coverage includes leave rollback, queued CSV and XLSX accounting, reconciliation tolerance and seed idempotence. The E8 smoke checks the SEPA header and can use a real Stripe test charge with signed local event replay when a test key is supplied.

- E8-T08: waiting SEPA receipts use the member's current mandate and signature, with receipt-specific incidents and no billed members in `skipped`. Mandate sequences survive payment-method changes. Invoice-series and pain.008 identifier validation fail before storage; unknown commit cleanup checks the persisted remittance. Creditor suffixes and typographic punctuation follow the SEPA rules, and simulations track only billed charges/receipts and publish the default collection date. Golden remittances now distinguish every fictional debtor.
- E8-T08 round 2: a Checkout card completion and a readmission (on any method) keep the member's last mandate sequence, so a later SEPA_DD never reuses a reference. The dependency audit accepts a time-limited, exact-version suppression (`bin/security-scan-suppressions.json`, ≤ 90 days); CVE-2026-47884 (Spring MVC `XsltView`, fixed only in Framework 7) is suppressed until 2026-12-07, and an architecture rule keeps XSLT views and view resolvers out of the api.

- E8-T05 round 2: moving an approved inactivity period cancels only newly included months; termination cannot extend it. Inactivity approval and class, training and activity admission serialize on the owner, and keyed lifecycle/pack/payment writes retry conflicts with atomic response replay. MONTHLY plans never consume pack sessions; earlier consumption remains refundable. Normal club provisioning and startup backfill install the protected planned-leave view. Leave closure emits `InactivityEnded` once while suppressing N-18c.

- E8-T04 round 3: reconcile Stripe refund lifecycle events, including pending success and failed/canceled reversals, with idempotent audit and ledger updates. Booking cancellation and late confirmation share one compensation per capture; an unconfirmed seat always refunds. Exhausted charges without an intent fail the invoice and allow retry, while known intents remain awaiting their webhook. Late signup completion reuses its held payment rows.

- E8-T04 round 2: late checkout captures keep their own refund references without changing rows paid by another checkout. Refund webhooks wait for their payment and use durable operation metadata for the exact target, reason and actor. Checkout accepts cards only and settles only a paid completion. Recovery processes oldest due work with bounded backoff and terminal failures. Member and `/me` responses expose card invalidation; card-charge documentation matches GENERATED/CHARGING. Tests isolate webhook counts by tenant.
  Random-order verification also isolates the scheduling test's Saturday template ID and restores the current test context's demo profile guard before each integration test.

### Added

- E10-T01: 25 S17 contract operations (401 → 426): platform club configuration, domains, providers, catalogs, admins, usage, checklist, support/public-key placeholders and the internal Caddy domain check. Publishes typed console forms and the canonical ClubDefinition with environment-only credential references. Platform authorization, request validation and global idempotency precede `501 NOT_IMPLEMENTED`; no provisioning, DNS lookup, provider call or secret resolution is implemented. Existing S01/S02/S14/S15/S16 delegates retain their behavior.

- E9-T01: 42 guarded S16 contract operations for courses, platform library, ring geometry/calibrations, placements, setups, build sessions, inventories and reserved challenges. Adds the seven tenant-aware document collections and their indexes, local draft-07 course/export validation, S16 event/audit wire contracts, and the N-31 fixture. Replaces `courses.placementMarginMeters` with `courses.defaultWarningThresholdM` (decimal 1.5); removes the obsolete gate/obstacle clearance parameters. Routes remain `501 NOT_IMPLEMENTED` after authorization, reference checks and request validation (including the `files.*` upload checks and R-16-14's library level/visibility); E9-T02–T04 implement behavior. Course JSON (`normalizedJson`, `rawMetadata`, `progressJson`) is copied node by node to BSON, so keys such as `$date` or `$oid` round-trip unchanged.

- E8-T06 (S15 WP-15-D, S18 WP-18-C, S12 WP-12-H): P5 `expirations` gains steps a (pack warning and expiry), b (inactivity start, end and stale requests), c (leaves), d (one daily `SignupPendingAging` → N-34), e (document reminders → N-23), f (ring setups: registered with a zero counter until S16) and i (submitted SEPA remittances settled on their collection date), routed by action with one counter set per step; P10 `billing-reminder` reminds the admins (N-41) once a month and never generates a receipt or a remittance. The Playoff importer loads historical receipts as `MIGRATED` invoices of series `PLAYOFF` and live packs (steps 7 and 8, batches of 100, idempotent), reconciles S12's simulation of M+1 with the forecast (`RECONCILED` within `migration.reconciliationTolerancePct`), takes `--cut-over`, and gains `migration:photos` and the staging-only `migration:playoff --reset`. `GET /billing/exports` serves the accounting CSV/XLSX through S14 (`ExportJob.format` adds `CSV`). `seed:demo` adds the E8 cases and the fictional SEPA creditor; `bin/e8-smoke` rehearses the gate; `billing:fake-webhook` (local/test only) completes a fake card charge.

- E8-T05 (S12/S13): durable pack balances replace the booking doubles; manual pack payments, consumption, refunds after expiry, adjustments and the pack-to-membership entry discount. Inactivity and leave requests now support decisions, calendar deadlines, frozen fees, synchronous cancellation across all four booking owners, delayed leave execution, pack-expiry leave and renewal, and reactivation. Free-training eligibility and lifecycle cancellation follow the dog owner, including family bookings. Member projections, request counts, protected saved views and localized lifecycle notifications use the E8 documents. Census-owned cancellation ports and shared fee/leave ports preserve the existing architecture gates. Final review: a member who is not on a PACK plan is never refused with `PACK_EMPTY`, and the pack that expires first is chosen in the service itself. A leave never lengthens an active inactivity period. A period that starts at once leaves past activity registrations and waitlist entries alone. An overridden edit no longer invents an approval. An unchanged `fromMonth` on an active period is accepted. The `/me` writes declare `MEMBER_ERASED`, and the PATCH routes declare `READ_ONLY` and `INACTIVITY_OVERLAP`.

- E8-T04 (S12 WP-12-D): per-club Stripe SDK and deterministic fake providers, durable card attempts and retries, asynchronous refunds, signature-first idempotent webhooks, card setup and invalidation, and recovery after lost responses. Provider calls execute after local commits with stable domain keys. Late booking captures refund once; expired payable signup rows settle normally. N-01 issues a 24-hour payment retry capability only in the outgoing email. The existing signup and booking checkout flows are retained. Audit actions, tenant/module/role checks, unified upfront event payloads, and provider-secret forwarding are covered by the payment test suites. Real Stripe-account acceptance requires test credentials.
  Refunds delivered before payment success wait for settlement and replay once, keeping the invoice paid. Card invalidation and signup card setup record payment-method audit entries, including changes to the invalid-card flag.
  Disabling new Stripe payments still permits expiring an existing checkout, preserving signup cleanup after a concurrent rejection or local expiry.

- E8-T03 (S12 WP-12-C, ADR-006): SEPA remittances.
  - `SepaRemittanceWriter` replaces E8-T02's local/test stub and its production null object. It writes the run's `SEPA_XML`
    collections as a pain.008.001.02 `CstmrDrctDbtInitn` file through JAXB classes generated at build time by xjc
    (`jaxb2-maven-plugin`, package `payments.sepa.generated`) from `src/main/resources/sepa/pain.008.001.02.xsd`. That schema
    is the Deutsche Kreditwirtschaft's SEPA restriction of the ISO 20022 schema (EPC SDD Core rules, ISO namespace), taken
    from the Maven Central artifact `com.github.hbci4j:hbci4j-core:4.1.17`. The bank's own schema is still a @jordi input.
  - The file: `MsgId = {clubSlug}-{period}-{seq}` (≤ 35 characters, the slug cut); one `PmtInf` per sequence type (`FRST`
    only with `billing.sepa.useFrst` for a mandate never sent or collected, otherwise `RCUR`: the Cànic); `CORE`, `SEPA`,
    `SLEV`, and `ReqdColltnDt` from the run; the creditor scheme identifier with its suffix. A debit takes `EndToEndId`, the
    amount and the mandate from its collection, the frozen description, holder and signature date from its invoice, and the
    debtor's full IBAN from `BankAccountVault` (the only place it leaves the database in clear). Texts are transliterated to the
    SEPA character set (`Cànic · Núria` → `Canic - Nuria`) and cut at 140 (`Ustrd`) or 70 (`Nm`) characters.
  - Validation against the schema before anything is stored or committed; the file then goes to the export store under
    `remittances/{clubId}/{period}/{messageId}-{remittanceId}.xml` (deleted again if the run's transaction rolls back). Fail
    fast: `422 SEPA_NOT_CONFIGURED` without the creditor's identifier or IBAN (the simulation lists those debtors as
    `PROVIDER_DISABLED`), with `details.memberIds` for a debit without a mandate, signature date or account, and with
    `details.reason = SCHEMA` for a refused file. `422 CURRENCY_MISMATCH` outside euros; `422 COLLECTION_DATE_TOO_SOON`.
  - `GET /remittances` (universal list), `GET /remittances/{id}`, `GET /remittances/{id}/file` (a five-minute signed link,
    audited `DATA_EXPORTED`; on the local store a self-authorising route, CONVENCIONS_API §5) and
    `POST /remittances/{id}/submission` (`GENERATED → SUBMITTED`, audited `REMITTANCE_SUBMITTED`; the run is no longer
    rollbackable). A rolled-back remittance keeps its file and its row.
  - Mandates: `mandateSignedAt` is frozen onto the invoice with `mandateRef`. A member who changes to direct debit or gives
    another account gets the next mandate (`{clubSlug}-{memberNumber}-2`, …) signed that day, in the same transaction.
  - A manual receipt with `includeInNextRun` rides the remittance only with a positive total (a pain.008 amount is ≥ 0.01).
  - The shared port `ExportFileStore` lets `payments` reach the existing export store (`clubs.common`'s `ExportStorage`).
  - DEPLOY.md: the remittance files live under `remittances/` in the export bucket, with no lifecycle expiry.

- E8-T02 (S12 WP-12-B): invoicing and the monthly cycle.
  - `InvoicingService.linesFor(member, period)` over pure `InvoicingRules` (R-12-01…06): who enters the month, the lines by
    plan type (`MONTHLY_FEE` at the current price, replaced by `INACTIVITY_FEE` or `MAINTENANCE_FEE`; none for packs; one
    `SINGLE_CLASS` line per pending charge), the family holder as single payer, cash by natural half-years
    (`billing.cashInvoicing = SEMESTER`) or monthly, the next invoice date. No current price skips the member (`NO_PRICE`).
  - `POST /billing/simulations` (the six incidents, cash members, preview, KPIs; one per month; `RemittanceSimulated`),
    `POST /billing/runs` (one transaction under the club's billing lock: numbered invoices `{series}-{number:04d}` in the
    members' order from `CLUB.billing.counters`, one collection each, the remittance, the advanced dates, one
    `REMITTANCE_GENERATED` entry with `details.invoiceIds`), `POST /billing/runs/{id}/rollback` (numbers, dates and charges
    given back; the same month can be generated again with the same numbers), `GET /billing/periods/{period}`,
    `GET /billing/runs/{id}`. The collection date is `billing.sepa.collectionDayOfMonth` of the billed month (`0` = its last
    day), two business days after the generation at least.
  - The invoice actions: payment (one and in bulk), bank return, cancellation, manual adjustment invoice — each audited
    (`INVOICE_MARKED_PAID`, `INVOICE_MARKED_FAILED`, `INVOICE_CANCELLED`, `INVOICE_CREATED_MANUAL`), each keyed and versioned.
    `InvoiceFailed` notifies the admins (N-10).
  - The reads: D6's list `GET /invoices`, the drawer `GET /invoices/{id}`, the member's `GET /me/invoices` (with the family
    holder's receipts), the receipt PDF of both, `GET /members/{id}/pending-charges`.
  - `PendingCharge` from `AttendanceMarked` / `BookingCancelled{late}` of a `CHARGE_ON_ATTENDANCE` booking (R-12-25).
  - The ports E8-T03…T05 replace (`InactivityFeePort`, `LeaveBillingPort`, `PackBalanceOpeningPort`, `RemittanceWriterPort`
    with a local/test in-memory writer, `CardChargingPort`), with null-object defaults.
  - An ArchUnit rule: no repository of `payments` updates an invoice or its lines (R-12-10).
  - Note for the signup texts (A29): `signup.text.cashConditions` describes the `SEMESTER` case; review it whenever
    `billing.cashInvoicing` changes.

- E11-T03 security hardening: global pre-E8 OpenAPI authentication inventory; configurable limits for anonymous lookups,
  webhooks, signed files and handoff, with token username limits across IPs. Club-host CORS rejects other clubs' origins.
  Request MDC carries trace/account/club IDs; readable local logs and production JSON scrub personal data, and optional
  Sentry uses a closed, scrubbed event payload; UUID correlation IDs remain byte-identical. Mongo request deadlines and connection/pool waits are configurable; background work, exports and manual jobs have no HTTP transaction deadline (E85).
  Caddy adds the SPA security baseline. CI audits dependencies, scans both image architectures before pushing them, and
  exercises authenticated Compose startup plus a broken-image rejection. Secret-scan exceptions are limited to specific
  non-secret matches, with a test proving nearby credentials still fail. The packaged audit rejects a missing Java
  inventory; Tomcat 10.1.60 and Netty 4.1.137.Final address the image scan blockers. Mutation history stays in an ignored local cache.
  The secret scanner accepts only the exact fictional XML filename in the export-store fixture; regression checks still
  reject credentials beside that filename and changed values. Resumed verification retains separate logs for every attempt.
  Verification resumed on 05-10 after the inherited PIT process ended. Its complete output is preserved separately;
  a bounded mutation run covers the task's booking and identity rules. Five additional survivor checks cover password
  boundaries, reset permission, persisted session revocation, inactive memberships and waitlist attendance classification.
  E8 joins the security/mutation gate at E11-T06.

- E8-T01 (S12 WP-12-A, S13 WP-13-A): the billing, payments, packs, inactivity and leave contract.
  - 57 operations (36 S12, 21 S13) published with their forms, roles, modules, idempotency headers and canonical error
    statuses; each answers `501 NOT_IMPLEMENTED` behind its tenant, role, impersonation, module and resource guards until
    E8-T02…T06 serve it. The Stripe webhook (`POST /webhooks/stripe/{clubId}`) is signature-authenticated (`stripeSignature`),
    outside the tenant filter. `GET /checkout-sessions/{id}` answers the session's creator only. `POST /checkout-sessions`
    publishes `bookingId` and `upfrontPaymentIds` (501 until E8-T04); the signup checkout is unchanged. `GET /members` publishes
    S13's `leaveSource`, `inactivityUntil` and `hasPendingRequest` filters (501 until E8-T05, through a new «deferred» list field).
  - The documents and indexes of `invoices`, `collections`, `remittances`, `billing_runs` (partial unique live `{clubId,
    period}`), `billing_simulations`, `pack_balances`, `pending_charges`, `stripe_events` (unique `eventId`), `billing_locks`
    (TTL), `inactivity_periods` and `leave_requests`; `upfront_payments` widened to S12 §3 without touching the signup rows;
    `Member.leaveHistory`; `Club.billing {invoiceSeriesPattern, nextNumber, resetYearly}`, kept by every full save and by
    `club:apply`; the typed `StripeProviderSettings` view whose secrets never serialize.
  - `BankAccountVault` (ruling E43): the full IBAN of both origins (clear, or encrypted by the Playoff import) for the SEPA
    writer only, with the key `BILLING_BANK_KEY` (`.env.example`, `DEPLOY.md`).
  - `BillingEvent` and `CensusLifecycleEvent` (S12/S13 §7 and Annex A), the E8 notification fixtures, the four S12 §13 audit
    actions in the wire enum `AuditAction` (and S14 R-14-09), the architecture rules of the E8 context directions.

- E7-T04 (S15 WP-15-C P4, S11 WP-11-F back half): the E7 integration and gate.
  - P4 `reminders` (S15 R-15-14): every minute, the ACTIVE class bookings and (with `FREE_TRAINING`) training bookings
    due at their dog owner's `reminderMinutesBefore` get `reminderSentAt` and `ReminderDue` in one transaction; the
    engine sends N-13. Instant arithmetic, dry run `WOULD_REMIND`, counters `{classReminders, trainingReminders}`. The job
    lives in `clubs.common` and reads S08/S09 through `ReminderSource` (no context cycle); `GET /jobs` now lists it.
  - «Enviar comunicat» (S11 R-11-13): `POST /message-templates/{id}/send` is served (it answered 501): N-24 or a `CUSTOM`
    template, recipients by `memberIds` or by `GET /members`' filters, dry run, the `announcements` batch,
    `AnnouncementSent`, the `ANNOUNCEMENT_SENT` audit on the template, the `Idempotency-Key` replay. The engine renders
    each member's N-24 with the template it was sent with (a `CUSTOM` one keeps its category and matrix).
  - Round 2 (ruling E82): the batch stores the template as it was sent (`announcements.template`: version, texts, matrix)
    and the engine renders that copy, so archiving, disabling or editing the template after the `202` neither stops the
    batch nor changes its text. Every announcement's PUSH respects `pushClubNews`, whatever the `CUSTOM` template's
    category. A training reminder's `ReminderDue` has the aggregate type `TrainingBooking`.
  - The channel × audience × preference matrix: `NotificationMatrixTest` (every R1 catalog row × audience × channel ×
    e-mail preference × `pushClubNews` × modules × contact through the engine, 2,520 cases, plus 160 of N-24 sent with a
    `CUSTOM` template of each category) and `NotificationActionsIT` (15 real E5/E6 actions end to end, each recipient's
    language).
  - The demo seed's `messaging` section: five preference profiles (a 2 h reminder with a push device, no club-change
    e-mail, two phones, a bounced second e-mail, no club-news push) and the CUSTOM «Comunicat del club». **A database
    seeded before this task needs a fresh start** (`docker compose down -v`, then `club:apply` and `seed:demo`): its demo
    planning was made without the `messaging` section, so `seed:demo` (also with `--reanchor`) answers `CLUB_NOT_EMPTY` there
    and the profiles never arrive. The web and e2e lanes start from a fresh database.
  - Tests: every S08 integration test starts without push subscriptions, and `NotificationActionsIT` removes the device it
    creates (CI `75635df`: `WeekOpeningJobIT` saw it as an N-33 PUSH `SENT`).
  - `bin/e7-smoke [--image]`, the gate E7 (back) rehearsal, with a SendGrid bounce signed by a key generated for the run.
  - Docs: README «E7», `seeds/README.md`, `docs/DEPLOY.md` (missing-credential behaviour, gate E7 checklist).
  - Round 3 (CI red at `b786a0c`, T-11-31): the outbox dispatcher runs a consumer's transaction again after a conflict
    (`WriteConflict`, duplicate key, `TransientTransactionError`), at most 5 attempts with the shared 50–150 ms backoff,
    counted as `core.transactions.retries{context=outbox}`; then the record backs off as before. The conflict was two
    `ReminderDue` of one booking inserting the same N-13 `dedupKey`.
  - Round 3 (ruling E83): D9 stores the keys of a `{gender, select, …}` in lower case (save and draft preview), so the
    start-up upgrade has nothing to correct after a save. The upgrade's `MessageTemplateChanged` has no `actorAccountId`,
    and its audit entry has `actorName = null`, role `SYSTEM`, and the process in `details.job` (`template-upgrade`). Audit
    entries gain the optional `details` the audit list already projected. An announcement batch without its frozen
    template logs a WARN; `TemplateProvider` requires the announcements repository; one constant for N-24.

- E11-T04: production Compose with authenticated MongoDB 7, private Core and Caddy's same-site SPA proxies;
  internal-CA local rehearsal with a fictional seed and MinIO; age-encrypted S3 backups, scoped 30-day retention
  and isolated restore/count verification. `docs/DEPLOY.md` now includes the release/rollback runbook,
  environment and key inventory, daily cron, rotation/recovery limits, logs and the D+7 checklist.
  Club-domain on-demand TLS fails closed pending E10-T02's approval endpoint; real deployment remains E12-T01.
  The resumed local proof also checks that the deployment forwards E8's `BILLING_BANK_KEY` to Core;
  the production example and local seed now supply it.
  Round 2 streams the dump into age and compares snapshot counts at the captured oplog's final timestamp,
  with no write lock. The backup account has only Mongo's backup role; cron uses a public recipient and
  Put/List credentials, while S3 lifecycle applies retention and a separate identity is used for restore.
  Disk work is private and disposable, with memory/free-space guards. The local proof boots Core in prod,
  checks both billing keys, index caching and positive/negative TLS approval; the runbook adds cron failure
  alerts and separate encrypted escrow for the ADR-003 assets outside the Mongo archive.
  The resumed rehearsal gives Caddy a separate local ingress bridge while Core remains isolated from
  provider egress; a real Caddy regression test checks cache headers on root, index and deep-link requests.
  Canonical HTTPS origins survive local port mapping, and backup sizing uses collection statistics that
  the built-in backup role permits.
- E6-T06 (ruling E75, S10 §6 and CONVENCIONS_API §4 amended 30-09): the D14 and D12 contract gaps of the web's E6-W03.
  - `GET /followup/filter-values` (INSTRUCTOR, ADMIN; `TASKS`): D14's filter values for `kind`, `memberId`, `dogId`,
    `authorAccountId` («Creador») and `unread`, each counted over the whole filtered set; `unread` is the caller's own.
  - `GET /followup` searches: `q` matches the member's full name, the dog's name, the author's name and the whole text of the
    task or the note, in any case and literally. A list may now bring its own search (`ListDataset.withSearch`), since
    D14's names are read through the census port (`FollowupCensusAccess.search`).
  - `InstructorWeek.trainingSlotMinutes`: the club's `training.slotMinutes` for D12's legend; `null` with `FREE_TRAINING` off.
- E7-T03 (S11 WP-11-C): the S11 routes of E7-T01 are served, except `POST /message-templates/{id}/send` (E7-T04).
  - D9 templates: the list in D9's order with the counts per category, the code's variables labelled in the admin's
    language and `lastChange`; `CUSTOM` creation; the save with `version`, the R-11-12 validations and the statuses of
    CATALEG_ERRORS rule 0; the preview of an unsaved draft per language with the SMS counters and warnings; «envia prova»
    to the acting admin (APP and e-mail); «Restaura el text per defecte»; «Elimina» (`CUSTOM` → `ARCHIVED`). Each change
    publishes `MessageTemplateChanged` and writes `CATALOG_CHANGED`.
  - The product seed of the templates: `seed/message-templates.{ca,es,en}.json`, one per R1 catalog code that is not SYSTEM
    (51), S11 §8's `ca` texts; `club:apply` seeds the codes of the definition's `messageTemplates` (the Cànic lists all 51)
    and a club created before a code gets it on first use. The member copy left `messages_*`; the staff copy stays there.
  - The notification log (`GET /notifications`, `/{id}`, `/filter-values`, the export), feed 11 (`GET /me/notifications`,
    `read`, `read-all`, the same `unreadCount` as `GET /me/home`), the «Avisos» block of 12/D10 (audited as
    `MEMBER_UPDATED`, `NotificationPreferencesChanged`) and the push devices (upsert by endpoint, `PushSubscribed`,
    `PushUnsubscribed`).
  - Round 2 (ruling E76): `GET /members/{id}/notification-preferences` gives D10 the block with screen 12's shape. The
    messaging errors carry the details D9 uses: `CHANNEL_NOT_ALLOWED {audience, channel, cells}`, and `details.field` on
    `TEMPLATE_SYNTAX_ERROR`, `TEMPLATE_UNKNOWN_VARIABLE` and `SMS_BODY_*`.
- E6-T05 (ruling E74, S10 §6 amended 30-09): `GET /me/history` rows carry `activityId`, the activity's id on every
  `ACTIVITY` row (the row's `id` stays the registration's) and `null` on the `CLASS` and `TRAINING` rows, so screen 25 links
  an activity row to `/activitats/{activityId}` (web E6-W04 step 0b). Nothing else of 25 changes.
- E5-T29: the contract gaps of the E5 back office found by the web's E5-W01…E5-W04 (details in `docs/openapi/CHANGELOG.md`).
  - `GET /class-sessions/{id}/bookings` rows carry `displayState` (as `GET /bookings/{id}` derives it: DONE, NO_SHOW…) and
    the dog's `levelCode` (null with `levels.enabled = false` or without a level).
  - `WaitlistEntry` carries `memberFirstName` and the dog's `handlerName` (S10 R-10-00, «En espera: {guia} + {gos}»).
  - `GET /bookings` rows carry `classDescription`, `ringId`, `ringName` and `ringColor`; `GET /training-bookings` rows
    `endsAt`, `endsAtLocal` and `memberNumber`; `GET /ring-blocks` rows `ringName` and `ringColor` (a deactivated ring's
    included). Each is in its list's `x-fields`.
  - `GET /bookings/filter-values`, `GET /training-bookings/filter-values` and `GET /ring-blocks/filter-values`
    (CONVENCIONS_API §4), counted over the whole filtered set, with the names of dogs, members, rings and classes as labels.
  - `Booking.classSession.ringColor` (07's dot); `OwnerSummary.firstName` on `GET /dogs` and the dog's detail; `/me`'s
    `impersonation.memberName` (the member the admin opened, ruling E73).
  - The N-25 link of a RESET magic link ends with `&purpose=reset` (S01 R-01-04 amended 28-09, ruling E70).
  - `bin/e5-smoke` checks these fields on the Cànic's seed, P9 through `POST /jobs/cleanup/trigger` with an
    `Idempotency-Key`, and `nextBookableAt` of a NEXT class.
  - Round 2 (ruling E75): `GET /training-bookings` searches (`q`) the member's full name, the dog's and the ring's name;
    `GET /ring-blocks` the ring's name and the note (staff only). Their `filter-values` and the register's export search alike.
  - Round 2: the register's export has `endsAt`, `endsAtLocal` and `memberNumber` as columns, and its headers are the
    columns' names in ca/es/en.

- E7-T02: the S11 notification engine (WP-11-B). Every notice of the product now comes from one engine over the
  `NotificationCatalog`.
  - `NotificationEventHandler`: one outbox consumer per consumed event type, durable bean names `notifications.<EventType>`.
  - `NotificationEngine` (S11 §6 pipeline): module guards (R-11-17), the parameter conditions of S11 §7 (N-30, N-31, N-33,
    N-35), the owner's facts (`NotificationFactsPort`, one adapter per owning context), the club's template seeded on first
    use (R-11-01), `stillRelevant` (R-11-16, `SKIPPED_STALE`), recipients (`RecipientResolver`, R-11-02), the recipient's
    language, formatted variables (`VariableFormatter` over `ClubFormats`, club time zone), rendering (`TemplateRenderer`:
    ICU with literal Catalan apostrophes, `[[var]]`, capital letter; a missing value renders empty with a WARN), the
    `dedupKey` upsert and the deliveries of the R-11-03 truth table (`ChannelResolver`).
  - `NotificationDispatcher`: atomic lease-based claim (two instances never send twice), sends after the commit and every
    5 s, retries 1·5·15·60 min with the 5th failure final (`NotificationSent/Failed`), the SMS monthly cap with the forced
    e-mail and `SmsCapReached` once per club-local month (N-49), push outcomes (`GONE` → subscription `EXPIRED` +
    `PushUnsubscribed`, 3 failures → `EXPIRED`).
  - Providers behind interfaces, selected like the `EmailSender`: `TwilioSmsSender` (with the `SMS_ALLOWED_NUMBERS` guard
    outside `prod` → `SKIPPED_NOT_ALLOWED`), `LogSmsSender`, `FakeSmsSender`; `WebPushSender` (VAPID, `aes128gcm`),
    `FakePushSender`. SMS text: GSM-7 transliteration, 160 characters, no links (R-11-06).
  - E-mail (R-11-08): the club's layout with a link to the app, `From`/`Reply-To` of the club; bounces of engine mails
    mark `Member.contactEmails[].bounced` and publish `EmailBounced` (N-51); `CLUB_NEWS` mails carry `List-Unsubscribe`
    and the footer with a signed 30-day token; `POST /email-unsubscribes` is served.
  - `GET /branding.pushPublicKey`; environment `TWILIO_*`, `SMS_ALLOWED_NUMBERS`, `VAPID_*`, `EMAIL_UNSUBSCRIBE_KEY`
    (`.env.example`, `docs/DEPLOY.md`).
  - Tests T-11-01…T-11-11, T-11-13…T-11-15, T-11-21…T-11-25, T-11-30…T-11-33, T-11-40; the T-11-02 truth table is a
    public data provider (`ChannelTruthTable`) for E7-T04; T-11-05 snapshots in `src/test/resources/snapshots/notifications/`.
  - Replaced (deleted): the per-vertical notification code of E3–E6 (`SignupNotifications`, `SchedulingNotifications`,
    `RiskNotifications`, `SchedulingSms`, `ActivityNotifications`, `ActivitySms`, `BookingNotifications`,
    `WaitlistNotifications`, `NoShowNotifications`, `BookingSms`, `TrainingNotifications`, `TrainingSms`,
    `FollowupNotifications`, `WeekOpeningNotifications`, `JobFailureNotifications`, `NotificationFanout`) and the
    `appOnce`/`smsIntentOnce` helpers; the E4–E6 SMS intents are real sends. `SystemNotificationService` keeps the SYSTEM
    codes only.
  - Copy: `ca` N-41 and N-49 no longer write «de agost»/«de octubre».
  - Round 2 (review of 28-09):
    - The dispatcher separates the provider call from its settlement. A settlement that fails is written again with the
      same answer and never sends again; an accepted one that keeps failing waits in the dispatcher under its lease.
    - A SendGrid webhook that arrives before the send's answer keeps its final state (`DELIVERED`, or `FAILED` with the
      bounce); the settlement only records `providerRef`, `sentAt` and the attempt (`NotificationRepository.settleClaim`).
    - At the SMS cap, `SKIPPED_CAP`, the forced e-mails, the monthly marker and `SmsCapReached` commit in one transaction.
      The forced e-mail is one conditional insert per address (`addEmailIfAbsent`), so two phones settled at once add one.
      It skips an address that either bounce mark suppresses (`EmailSuppression`: the contact's and the account's).
    - E-mail actions are deep links (R-11-11, `NotificationLinks`): the action's route and parameters in the audience's
      app, e.g. N-15 → `/reservar/confirmar?waitlistEntryId=…&classSessionId=…&dogId=…`, N-08a → `/reservar?dogId=…`,
      the admins' N-51 → the back office's `/abonats/{memberId}`. `ClubEmailSettings.appOrigin(clubId, app)`.
    - N-04 to the family member who booked another member's dog names that dog (`MemberDirectoryPort.dog`).
    - `messaging:migrate-notifications` closes the SMS/PUSH intents queued before the engine as `SKIPPED_STALE`
      («Written before the notification engine»), converted rows and already converted ones alike (ruling E69).
    - `bin/e4-smoke` (N-08a, N-32c), `bin/e3-smoke` and `bin/e3-signup-smoke` (N-37) read the S11 shape.
- E7-T01: the S11 communications contract (WP-11-A).
  - `NotificationCatalog` (`clubs.messaging.domain`): every row of `CATALEG_NOTIFICACIONS.md` as code, 43 main + 18 Annex A
    = 61 codes (N-12 does not exist). Per code: events, category, audiences, caps (R-11-12, with N-15's SMS exception),
    default channels, push audiences (N-13, N-15, N-24, N-33), action per audience, variables, required variables,
    mandatory, seed icon/colour, `dedupKeyFn` (N-13 per booking, N-24 per batch and member), `stillRelevantFn` (N-13),
    module guards and stage (N-44, N-45, N-48 `LATER`). Lookups `byCode`, `specsFor(eventType)`, `codes()`.
  - `NotificationCatalogContractTest` proves the catalog equals the document row by row in both directions, and that every
    event and variable comes from the catalogs (14 row variables no list declares are the catalog proposal).
  - Documents with the S11 §3 indexes: `MessageTemplate` (`message_templates`), `Notification` in its S11 shape
    (`deliveries[]`, `dedupKey` unique per club, `recipient`, `subject`, `action`), `PushSubscription`
    (`push_subscriptions`, unique per club by the endpoint's SHA-256), the typed `NotificationPreference` over
    `Member.notificationPreferences` (absent = product defaults) and the SMS counter keys `smsSentMonth`/`smsMonthKey` of
    `Club.usage` (`SmsMonthlyUsage`, club-local month).
  - The E1–E6 helpers of `SystemNotificationService`/`NotificationFanout` keep their signatures and behaviour and now write
    one S11 notification with a single delivery each (`dedupKey` = their id), plus the flat E1 fields, moved together.
  - CLI `messaging:migrate-notifications [--dry-run | --apply]` (dry run by default) converts the flat rows written before
    E7-T01 into that shape (local/staging databases; R1 is not live).
  - 20 S11 §6 operations answering `501 NOT_IMPLEMENTED` behind their role, tenant, impersonation, module (PUSH) and
    resource guards: `/message-templates*`, `/notifications*`, `/me/notifications*`, `/me/notification-preferences`,
    `/members/{id}/notification-preferences`, `/push-subscriptions*`, `POST /email-unsubscribes` (anonymous, a S11 §13
    proposal). `GET /notifications/export` now publishes the log's list contract. Typed forms and nine enums published
    once; fixtures `e7-*.json` include S11 §6's two JSON extracts.
  - Events `MessagingEvent` (`MessageTemplateChanged`, `AnnouncementSent`, `PushSubscribed/Unsubscribed`, `EmailBounced`,
    `SmsCapReached`, `NotificationPreferencesChanged`, `EmailUnsubscribed`); `NotificationQueued/Sent/Failed` carry the
    delivery's `channel`. Audit action `ANNOUNCEMENT_SENT` (written by E7-T04).
  - `DeliveryStatus` adds `SKIPPED_NO_CONTACT`, `SKIPPED_CAP`, `SKIPPED_STALE` (S11 §13 proposals).
  - ArchUnit `E7_T01_messagingImportsNoOtherClubsContext`.
- E6-T04: S15 P3 and P8 on the E5 framework, and the E6 integration (S10 WP-10-G, back half).
  - P3 `no-show-notices` (`NoShowNoticesJob`, R-15-13): daily at `messaging.noShowNoticeTime` in the club's time zone,
    catch-up unlimited, no module guard. The plan is the read-only twin of `claimForNoShowNotice`
    (`WOULD_NOTIFY {attendanceId, bookingId, memberId, dogName, classDate}`); the first item in scope claims the whole
    set in one transaction with a single `NoShowNoticeDue` (R-15-10's documented exception); counters `{notices, late}`.
  - N-19 (`notifications.N-19` ← `NoShowNoticeDue`): one per booking to the dog's owner, APP + EMAIL, `dog_name` and
    `class_date` (the class's own date, never «ahir»), keys in ca/es/en; `noShowNotice.sentAt` once a channel is SENT
    (the sheet's «avís ja enviat»). N-19 is sendable by email.
  - P8 `class-finishing` (`ClassFinishingJob`, R-15-18): every minute, (a) silent sweep of the waiting entries of started
    classes (`WaitlistService.sweepStarted(entryId, now)`), (b) `ACTIVE` classes with `endsAt + classes.finishGraceMinutes`
    ≤ now → `FINISHED` over the index `{clubId, state, endsAt}` (`ClassSessionService.endedBy/finish`), (c) with ACTIVITIES,
    ended activities → `FINISHED` through the new `ActivityFinishingPort` (assumption in force, proposal filed); counters
    `{swept, finished, activitiesFinished}`, dry-run actions `WOULD_SWEEP`, `WOULD_FINISH`, `WOULD_FINISH_ACTIVITY`.
  - Both rows now appear in `GET /jobs` and run on `POST /jobs/{name}/trigger` (E6-T01's interim `404 JOB_UNKNOWN` is gone).
  - Demo seed `scenario.attendance` (`seeds/demo-canic.yaml`): the week-0 Monday 08:30 class (4 booked + 1 waiting), a
    past month of marked classes and ten free trainings for the holder's dog (86 %, 7 classes, 2.3 a week), a late
    cancellation, a club-cancelled class, two tasks (one with a fictional `video/mp4`), the member's note and an
    observation, through new `Demo*Seeder` steps in census, bookings, follow-up and training (invented names; the
    T-06-28 guard keeps the mockups' names out).
  - `bin/e6-smoke`: the gate E6 (back) scenario on a disposable stack with the clock moved; re-runnable.
- E6-T03: S10 WP-10-C, tasks, attachments, observations and the D14 follow-up.
  - Tasks (R-10-10, §5): create (dog ACTIVE, text 1–2000, TASK uploads registered in the same transaction,
    `Idempotency-Key`), edit with `version`, logical delete (also DONE), completion by the owner (also impersonated,
    audited `DOG_UPDATED`) or staff, reopening by staff. `TaskCreated/Updated/Deleted/Completed` and `TaskReopened`
    (Annex A) through the outbox; the D14 row in the same transaction. A deleted task is 404 for every caller, and
    `GET /tasks` shows the whole history by default (E6-T01 round-2 review).
  - Attachments (R-10-11): `AttachmentService.add` generalizes the member note's registration to TASK and
    DOG_OBSERVATIONS (purpose = entity type, `files.maxAttachmentsPerEntity` with `details.max`, the same key = the same
    attachment, `attachmentCount`); `GET /attachments` with 5-minute signed URLs; `DELETE /attachments/{id}` =
    `removedAt` + `AttachmentRemoved` (Annex A). DOG_OBSERVATIONS is never readable by a member (404).
  - Observations (R-10-12): `PUT /dogs/{id}/observations` writes `Dog.remarks` + `remarksMeta` through `DogService`
    (new shared port `FollowupCensusAccess`, census-owned), `DogUpdated{diff: remarks}`, audited, own version
    (`remarksMeta.version`), frozen during a pending readmission (409 `READMISSION_PENDING`).
  - D14 (R-10-13): `GET /followup` universal list with the per-account `unread` computed in the query and «unread first»
    ordering (`ListDataset.leadingSort`), names and level resolved at read time, `unread-count`, `read`, O(1)
    `read-all`; the same count is `GET /dashboard/counters.followUpUnread` (evicted after each follow-up commit).
  - Consumers: `MemberNoteChanged` → the dog's one MEMBER_NOTE row (unread again for all but its author), `DogTransferred`
    → tasks and rows follow the dog. N-20 (owner, APP + EMAIL), N-21 and N-22 (active instructors, APP) with keys in
    ca/es/en; nothing with TASKS off.
  - `DogFollowupPort` is served (the sheet's `pendingTasksCount`, the card's three blocks), adapted at the composition
    root (`FollowupPortConfiguration`); ArchUnit rule: `clubs.followup` imports neither `clubs.census` nor `clubs.bookings`.
  - The idempotency filter also keys `PUT /dogs/{id}/observations`, `DELETE /tasks/{id}` and `DELETE /attachments/{id}`.

- E6-T02: S10 WP-10-B, attendance and the instructor aggregates.
  - `PUT /class-sessions/{id}/attendance` (R-10-04): one Mongo transaction serialised by the class's `seat_locks` row,
    `409 STALE_VERSION{current}`, items equal to the stored state are no-ops, all-or-nothing, the `Idempotency-Key`
    replays the same 200 (the filter now also takes this keyed `PUT`). «Ha avisat» before the class end cancels the
    booking through S08 in the same transaction (`BookingCancellationService.cancelForNotice`, origin INSTRUCTOR,
    reason INSTRUCTOR_NOTICE: seat released, pack refunded in time, waiting list told above the threshold, N-05 without
    SMS); after the end it is only a record (R-10-05). `attendanceSummary` (with `notifiedAfterEnd`) and `version + 1`.
    An ADMIN mark outside `[T0, T1]` writes `ATTENDANCE_OVERRIDDEN` (new `AuditAction`).
  - `GET /class-sessions/{id}/attendance` (R-10-02/03), `GET /instructor/day` (R-10-01), `GET /instructor/week` and its
    synchronous landscape PDF (R-10-15, labels `export.column.instructor-week.*` in ca/es/en), `GET
    /dogs/{id}/instructor-card` (R-10-08/09), `GET /me/history` (R-10-14) and the universal `GET /attendances`.
  - `AttendanceStatePort` is served (R-08-10: a PRESENT/NO_SHOW booking is no longer cancellable; `displayState`
    «no presentat»); consumers of `ClassSessionUpdated` and of a contradicting `BookingCancelled` (S10 §7).
  - `AttendanceRepository.claimForNoShowNotice` and one `NoShowNoticeDue` per claim (R-10-06), with the CLI
    `bin/core attendance:claim-no-show [--club=]` (the P3 job is E6-T04).
  - S09/S07 read ports for S10 (`TrainingHistoryQuery`, `TrainingStatsQuery`, `ActivityHistoryQuery`), declared in
    `clubs.bookings` and served by `clubs.training` and `clubs.activities` (they already depend on bookings).
  - Staff training cells (D12, the day grids) name the dog's handler when it has one (R-10-00).

- E5-T26: the rest of the signed local file URLs (review E5-T24 #1, #3 and «Not checked»; CONVENCIONS_API §5, A31).
  - R-04-27: a MEMBER's `POST /signup/upload-urls` (add-dog) stores the member's account on its grant. Its `PUT
    /api/v1/signup/uploads` then passes while signup is closed, with the upload's headers only and no bearer, and the
    member's `POST /me/dogs/signup` claims the file. An anonymous grant still answers `422 SIGNUP_CLOSED`.
  - `PUT /api/v1/signup/uploads` is a signed route like the other three: no bearer is read, and the grant's club is the
    tenant whatever the host.
  - On the four signed routes, the grant's club is the `TenantContext` while the handler runs.
  - `GET /api/v1/attachments/files/{id}` and `GET /api/v1/signup/files` answer the file's stored MIME type and length,
    as S3 does. An image is `inline` and any other file an `attachment`, both with the stored name (RFC 5987 for
    non-ASCII). So an `<img>` shows a local download, also from the web's own origin. `nosniff` and the API's CSP stay.
  - The CORS preflight of the signed upload routes from the club's web origin is pinned by an IT (it already passed).
  - `bin/e3-smoke`: with signup closed, the member's add-dog upload (preflight, PUT without a bearer or the club's host,
    the claim, the image download) and an anonymous upload answering `422`.
- E5-T25: the S08 member flow's contract gaps found by the web's E5-W01.
  - S08 §2 (07 and the waiting-list detail): `Booking.dog` and `WaitlistEntry.dog` (`HoldDog`: id, name, sex) on every
    read, the `POST /bookings`, claim and cancellation answers included.
  - R-08-10: `Booking.lateCancelThresholdMinutes` (the club's `bookings.lateCancelThresholdMinutes`) and
    `Booking.cancellableInTimeUntil` (the class start minus the threshold, in elapsed time; the last in-time instant of the
    cancellation rule, which now reads it from the same `CancellationPolicy.inTimeUntil`).
  - `BookedBy.self`: true when the reader's account made the booking; accounts are compared, never names. While an admin
    impersonates, the reader is the member, and a booking made while impersonating is the club's.
  - `GET /me/home` (03): class, waiting and training rows carry `ringColor`; ACTIVITY rows carry `activityId` (S07 §2).
  - R-08-08 (amended 26-09): the `POST /bookings` description and its `Idempotency-Key` header say one client UUID per
    request body, not the `seatHoldId`. Behaviour unchanged, now pinned by an IT. `BOOKING_NOT_CANCELLABLE` stays 422,
    pinned by a contract test.
- E5-T24: the real-core gaps found by the web's E4-W13, and the E5-T22 review's points.
  - R-04-19 (amended 26-09): D2 adds a file to a pending dog, a readmission's reused dog included, with the ADMIN's own
    `POST /attachments/upload-url` (`purpose = DOG_DOCUMENT`). `PATCH /dogs/{id}` claims that key when it was uploaded in
    the club and is not claimed for another dog or type. Any other key answers `400 FILE_NOT_FOUND`, a removed one too, and
    the limit of 10 new files per request counts these keys. The file is stored with the name the PATCH sends.
  - CONVENCIONS_API §5 (amended 26-09, A31): the local storage's signed URLs authorise themselves. `PUT
    /api/v1/attachments/uploads/{id}`, `GET /api/v1/attachments/files/{id}` and `GET /api/v1/signup/files` read no bearer
    and take the club from the signed file. A wrong signature or an expired URL answers `403`.
  - Seeds: `seed:demo` gives the Cànic's first LEFT member (number 192) a fictional DNI and an INACTIVE chipped dog with a
    received vaccination card (`seeds/demo-canic.yaml` `leftDogs`), so a readmission can reuse a seed dog (R-04-06/R-04-07).
    The demo has 246 dogs and 7 received documents; the D1 counts do not change. A database seeded before keeps its old
    specification: `seed:demo` answers `CLUB_NOT_EMPTY` there, as for any changed specification.
  - S14 §3 (amended 26-09): an instructor's audited action is stored with `origin = BACKOFFICE` (`actorRole = INSTRUCTOR`);
    the event envelope keeps `INSTRUCTOR`.
  - CONVENCIONS_API §4 (amended 26-09): exports publish their list's `x-fields` and honour `fields`: without `columns`, the
    requested keys that are columns pick the columns. `filter-values` and the contract-only exports take no `fields`. A
    `@ListContract` that would publish `fields` without `x-fields` (or the reverse) stops the application at startup.
  - R-04-09 (amended 26-09): a member whose own plan is no longer assignable counts as a member without a plan. `GET
    /signup` no longer answers `422 PLAN_NOT_AVAILABLE` for that member (it quoted the gone plan), and `POST /me/dogs/signup`
    requires `planIdRequested`.
  - `/weeks`, `/class-sessions`, `/ring-blocks`, `/training-bookings` (and its export) and `/bookings` publish the `id`
    filter they accepted. `TemplateClass.placementId` is nullable, as sent.
  - Tests: the family member's IT goes through the family-group signup and its validation (R-04-13); two test names cite
    their own spec ids. `bin/e3-smoke` readmits the seed's LEFT member and adds a file with the ADMIN's upload through the
    signed URLs, without a bearer.
- E5-T23: the Cànic's cash payment instructions, and the E5-T21 review's points.
  - S04 §2 row 19 (Jordi, 26-09): `seeds/club-canic.yaml` (and its consumer variant) sets
    `paymentProviders.MANUAL.instructions` in `ca` and `es`, word for word as confirmed from the approved mockup 19.
    `GET /signup` sends them under `MANUAL`, and `GET /club` reads `MANUAL.configured: true`. The club definition schema
    takes `instructions` on `MANUAL` only, a localized text with the club's default locale (S17 R-17-05). The export
    round-trips them, and a definition without them keeps the stored ones.
  - R-04-19, R-04-08: with `signup.requireDogDocumentAtSignup`, a D2 edit gets `422 DOG_DOCUMENT_REQUIRED` only when it
    changes the card. Sending back a `PENDING` card, alone or with another field, is no change (review E5-T21 #1).
  - R-04-19, R-04-06: a new submission IT covers E5-T21's refusal of a removed key at a readmission's `POST /signup` and
    at `POST /me/dogs/signup`. The E5-T21 entry of `docs/openapi/CHANGELOG.md` now says so (review #2).
  - `TransactionRetriesTest`'s Javadoc names the S05–S09 writers only: the S01 and S04 writers keep their own growing
    backoff, by design (review #3).
  - R-04-06: a reused dog's documents edit merges into its request only the types whose keys differ from D2's view, as
    on the public path (review #4).
- E5-T22: the last E5 follow-ups (web E4-W12, review of E5-T20); the list item schemas narrow to their row id.
  - S04 §6, R-04-09, S05 R-05-19: `GET /signup` plans carry `priceLabel` (`Plan.texts.priceLabel` in the reader's
    locale). In add-dog mode they list the member's own plan, `current: true`, even when the public offer hides it (the
    Cànic's family fare). A member without a plan gets the offer with no current plan, and `POST /me/dogs/signup` then
    requires `planIdRequested` (`400 VALIDATION_ERROR`).
  - R-07-08: D7's list sends `waitlistRank` only on a row it read as `WAITLISTED`. `GET /me/activities` reads the waiting
    ranks once for all its activities.
  - CONVENCIONS_API §4:
    - Every universal list with `x-fields` honours `fields` (`/bookings` and `/jobs/{name}/runs` did not), and its item
      schema requires only the row id.
    - The three contract-only platform lists no longer publish `fields`.
    - `ListFieldsContractIT` checks every universal list on the Cànic demo, for ADMIN and INSTRUCTOR.
  - The same test found four older contract gaps, now fixed:
    - audit `changes[]` without a stored `before`/`after` now send `null`;
    - an instructor's audit origin read `INSTRUCTOR` and now reads `BACKOFFICE` (S14 §3);
    - the dogs list sent `pack: {}` on every row;
    - `ClassSession.placementId` is nullable with COURSES.
  - `id` is in the `x-filterable` of D7's two lists. The `ring-conflicts` description, the E5-T20 report and the
    OpenAPI changelog no longer say the preview answers «like the publication»: the publication refuses those cases
    earlier, with `422 ACTIVITY_INCOMPLETE`.

- E5-T21: follow-ups of the E5-T19 and E5-T18 reviews; a small contract change (`ClubUpdate.taxId` nullable, two descriptions).
  - R-04-19 / R-04-06: a D2 documents edit, and the validation of a readmission's reused dog, keep the stored rows of
    files removed through S03 (`removedAt`), so the removal stays recorded and P9 still counts the file as referenced. A
    removed file's key sent back answers `400 FILE_NOT_FOUND`, as an S03 key does.
  - R-04-19: a documents edit that changes no file key of any type (D2 sending back its view) is no change: no new
    `version`, no `SignupEdited`, no `SIGNUP_EDITED` audit entry, no dashboard refresh.
  - R-04-08: the limit of 10 files per request counts only the new uploads it claims, not the kept files.
  - R-07-08, R-08-07, R-09-13: the S07, S08 and S09 writers wait `TransactionRetries.jitter()` (one 50–150 ms range).
  - S02 §3: `ClubUpdate.taxId` is `["string", "null"]` («blank or null clears it»); a club definition still refuses
    `taxId: null` (it clears with `""`), now pinned by a test and described in `seeds/club-definition.schema.json`.
  - `signup:payment.mandate.ES` in `ca` and `es` is word for word the approved mockup 19's text; `en` is unchanged.
  - Test names follow their rules (`R_05_07_R_05_08_…`, `R_09_06_…`); the DEPLOY backfill test reads its `--eval`
    expression from `docs/DEPLOY.md`; `docs/openapi/CHANGELOG.md` names the submission routes that refuse a duplicate key.

- E5-T20: api follow-ups of the web's E4 runs against the real core (E4-W05, E4-W06, E4-W11); the list item schemas narrow.
  - S07 §6: `GET /activities/{id}/ring-conflicts` documents `400 INVALID_TIME_RANGE` and `422 OUTSIDE_OPENING_HOURS`; an
    activity with rings and no date answers `INVALID_TIME_RANGE` there instead of a 500.
  - CATALEG_PARAMETRES (26-09): `learn.baseUrl` and `learn.recommendationsTtlMinutes` are system parameters (not editable by
    the club); `signup.onboardingFields` and `legal.maxPostpones` are in «Alta i consentiments», editable. A contract test
    now checks every key's D11 block against the document, and that only system keys are `PLATFORM`.
  - CONVENCIONS_API §4: with `fields`, `GET /activities` and `GET /activities/{id}/registrations` leave out the keys that
    were not requested; the row id always comes and is the only required property. `@ListContract(fields)` publishes
    `x-fields` on the 14 universal lists, and an IT compares each with the runtime allowlist.
  - R-07-08: `waitlistRank`, the 1-based rank of a WAITLISTED registration among the waiting entries, computed when read,
    on D7's registrations and on the member's registration views.
  - D7's registrations: `appliedFilters` without the path's `activityId`; a query `activityId` filter or `fields=id` is
    `400 INVALID_FILTER`.
  - CONVENCIONS_API §5-§6: `GET /day-grid?view=foo` answers `400 VALIDATION_ERROR` with `details.field` and `fieldErrors`.

- E5-T19: follow-ups of the E3-T17 round-2 review (D2's documents); an additive contract change.
  - R-04-19: each file row of D2's dog view (`SignupDocumentFile`) carries its `fileKey`. A D2 `PATCH /dogs/{id}` keeps
    the files whose keys it sends back (as they are: id, name, upload date) and claims the other keys as new signup
    uploads, so D2 adds or removes one file of a type, the reused dog's submitted ones and the club's S03 uploads included.
  - A file claimed at signup gets a plain `id` derived from its key (`AttachmentService.signupFileId`), so
    `DELETE /dogs/{id}/documents/{docId}/files/{fileId}` reaches it. Files claimed before keep their key as id: re-seed
    development data. D2's view hides files removed through S03, as `GET /dogs/{id}/documents` does.
  - R-04-06 / R-04-08: with `signup.requireDogDocumentAtSignup`, a reused dog whose own card has a file meets the card
    requirement, at submission and in D2's `PATCH`; a reused dog without one still needs it.
  - R-04-06: `readmission.changedFields` compares only the documents the applicant sent; the automatic empty card row is
    not a change.

- E5-T18: follow-ups of the E5-T17 review and of the web's gate E3 re-run (E3-W09); a description-only contract change.
  - S04 §2 row 19: `signup:payment.mandate.ES` (ca, es, en) is the SEPA mandate text of the approved mockup 19, served
    as `GET /signup` `paymentMethods[SEPA_DD].mandateText` with the club's legal name.
  - S15 R-15-19: after an `ensureIndex` failure, `schedulingCollections` also compares the key of `ring_slot_lock_ttl`
    (`{expiresAt: 1}` alone). An index with that name on another key stays a startup failure.
  - `docs/DEPLOY.md`: the `ring_slot_lock_ttl` index, and the one-off `expiresAt` backfill for databases that ran
    E5-T07…E5-T16 code (an IT runs it).
  - S02 §3: tests pin that a `taxId` of spaces only clears it, like `""` and `null` (`PUT /club`) and like `""`
    (`club:apply`). The `taxId` descriptions of `ClubSettings`, `ClubUpdate` and `ClubSummary` add the ES padding.
  - Test names: the R-15-19 tests of E5-T17 and the other `E5_T17_…` unit tests are named after their rules.

- E5-T17: follow-ups of the E5-T15 and E5-T16 reviews; no contract change (the snapshot is byte-identical).
  - Ruling E37 (S15 §6, amended 25-09): `GET /risk-review` and D1 never say `WILL_CANCEL`/`WILL_REVIEW` for a class that
    starts at or before its day's `classes.riskReviewTime`, because P2 skips it as started.
  - S14 §7: an IT pins that `PUT /jobs/risk-review/switch` evicts D1 through its `ParameterChanged`
    (`jobs.riskReview.enabled`).
  - `ring_slot_locks` retention (S15 R-15-19, amended 25-09): each touch sets `expiresAt` = `startsAt` + 7 days, and the
    `schedulingCollections` startup runner ensures a TTL index on it (`ring_slot_lock_ttl`, `expireAfterSeconds: 0`) on
    every start. P9 reports `ttlPendingRingSlotLocks`.
  - The Mongo conflict check (112 / 11000 / `TransientTransactionError`) and the 50–150 ms backoff live in
    `TransactionRetries`, shared by `CatalogService`, `SchedulingTransactions` and `TrainingTransactions`. The ring-change
    backoff is injectable.
  - S02 §3 (amended 26-09): a non-blank `taxId` made only of separators (`"-"`, `" / "`) is refused with
    `400 VALIDATION_ERROR` on `taxId` (`PUT /club`) or `club.taxId` (`club:apply`); `""` or `null` clears it. Under
    `ES` a 7-digit DNI is stored padded (`1234567L` → `01234567L`), the form its check reads.
  - Test names: INC-08 for the null contract tests, `R_07_13` and `R_04_10` where T-07-18 / T-17-01 were mis-cited,
    and `E3_T01_…` for a test named after web UI ids.

- E3-T17: E38 for the reused dog of a readmission (S04 R-04-06, R-04-23; S15 R-15-19), the last api task of gate E3.
  - The submission no longer writes the member's INACTIVE dog: it becomes `PENDING`, and the submitted name, sex,
    breed, birth month, notes and documents wait in `Dog.readmissionRequest.submitted`, with `previous {status,
    deactivatedAt, deactivationReason, signup}`. Its documents keep their files and states; no `DogDocumentPending`.
  - D2 shows the submitted values and documents and adds `readmission {current, changedFields, …}`; its dog PATCH edits
    the submitted values, and the chip of the reused dog is locked (`409 INVALID_STATE`, `READMISSION_PENDING`).
  - Validation applies the values and documents as a submission does; a rejection restores the dog exactly as it was,
    and the submitted files become orphans. P9 counts a pending readmission's files as referenced.
  - Audit items 1 and 3: an add-dog replay with the same `Idempotency-Key` (T-04-23) and the holder's family group
    (T-04-16) have their tests.
  - Round 2 (S04 R-04-06 and R-04-19, amended 26-09):
    - `PATCH /dogs/{id}` with `documents` changes only the types it sends, for every pending dog: the automatic empty
      card row belongs to the submission. A reused dog's documents merge into its request by type.
    - The reused dog's record is frozen while the readmission is pending. The S03 document, file, reminder, photo, level,
      free-training and transfer routes, the member's own photo, document and instructor-note routes, the
      instructor-note attachments, and `handlerName`/`licenses` in `PATCH /dogs/{id}` answer `409 INVALID_STATE`
      (`READMISSION_PENDING`).
    - The validation applies only the types sent with files; the dog keeps its other documents, files and states. The
      empty card row is added only when the dog has no card document.
    - The reused dog's submission is audited like the member's (`SIGNUP_SUBMITTED` on the `Dog`, origin `PUBLIC`).

- E3-T11: gate E3 audit re-run on `d791361`, after the fixes E3-T08…T10 and E3-T12…T16; evidence only, with no product change.
  - `clean verify` passes (554 unit + 965 IT). The S04/S14 traceability is unchanged in shape: 40 of the 44 ids in
    scope have passing tests, and the 4 missing are front-layer ids. The 9 api tests the audit required all pass.
  - `bin/e3-smoke` passes twice; both seed commands are idempotent; the snapshot shows no drift.
  - `GET /dashboard` on the seed: 3 pending (1 older than 2 days), 184 active members, 242 active dogs over the 8
    progression columns (others 0), and the class block follows R-14-03 over the seeded current week.
- E5-T15: follow-ups of the E5-T06/E5-T07 round-2 reviews, ruling E37 and the E5-T13/E4-T06 review minors.
  - S05 R-05-08 / S09 R-09-13: a ring change (deactivation, `allowsFreeTraining` off) is retried whole on a write
    conflict or duplicate key (3 attempts, 50–150 ms, E26), so a concurrent booking no longer turns it into
    `409 STALE_VERSION`: the retried change answers `422 RING_HAS_BOOKINGS`, or the retried booking
    `422 RING_NOT_RESERVABLE`. Metrics under the `catalogs` context.
  - S06: `SchedulingTransactions` also retries a `DuplicateKey`, counts its retries (`scheduling`), and its backoff is
    injectable. `ring_slot_locks` is created by the `schedulingCollections` startup runner, not by the repository.
  - R-06-08 / R-09-13: the week validation touches the ring-slot sequences of its future DRAFT classes, so a booking
    still uncommitted from before the generation is met, retried and seen (`422 WEEK_INCONSISTENT`).
  - Ruling E37 (S15 §6): `GET /risk-review` and D1 say `WILL_CANCEL`/`WILL_REVIEW` only while the `risk-review` job is
    on and the class's `reviewAt` is ahead; otherwise an at-risk class is `AT_RISK`.
  - D1 rows of a class without a ring read `dashboard.noRing` («Sense pista» / «Sin pista» / «No ring»); the day grid
    column keeps `scheduling.noRing` («Sense»).
  - `GET /class-sessions/{id}` (staff) adds `instructorNames[]` and `ring {id, name, color}` (`null` without a ring).
  - S15 P9: a dry run's club counters leave out the whole platform pass even past the trace's 500 items
    (`WOULD_<action>_platformItems`, counted before the cut); the platform cycle held by a FAILED run is taken over by
    the next run of the day, even when that run's release never happened.
  - S07: `RegisteredActivity` and `ActivityRow` carry `startTime`/`endTime` (`null` when absent); `allRings` is `null`
    when `fields=` does not select it; the `position` and `endsAt` descriptions match the code.
  - ArchUnit: only `Demo*Seeder`, `DemoMembers` and `DemoSeed*` classes outside `..api..` may move the booking time.
  - Tests renamed after their spec ids (`T_02_06`, `T_02_09`, `T_08_20`, `T_08_21`, `E5_T07_…`); one host race test
    goes through `club:apply`'s service. `perf/README.md` and `bin/e5-perf`: P1 runs before the peak (T-15-30 stays
    open), and the seat gates rely on an even spread. OpenAPI snapshot and `docs/openapi/CHANGELOG.md` updated.
- E4-T06: activity read models for D7 and the app (S07; from the web's E4-W04).
  - S07 §2 D7: `GET /activities` rows carry the D7 columns: `typeDisplay`, `startTime`, `endTime`, `allRings`,
    `location` (the free text of an activity away from the club) and `maxPlaces`. The values come from the same
    helpers as `GET /activities/{id}` (`ActivityProjection`), and the ring catalog is read once per page.
  - `ActivityRegistrationListItem`: `cancelReason`, `cancelledAt` and `position` are always sent, `null` until they
    apply. The OpenAPI lists them as required, and `cancelReason` keeps `null` in its enum.
  - S07 «Canvis» 24-09 (3): an activity without an end time has `endTime: null` / `endsAtLocal: null` in every read
    model: the D7 row, `RegisteredActivity`, the `/me/activities` rows and the `ACTIVITY` rows of `/me/home`. The model
    keeps `endsAt` at the next day's 00:00 local for ordering, deadlines and the schedulers.
  - `bin/e4-smoke` checks the D7 columns of the four seeded activities, and a start-only activity on the real stack.
    OpenAPI snapshot and `docs/openapi/CHANGELOG.md` updated.
- E3-T16: gate E3 fixes (api).
  - R-03-15, R-03-32: `GET /me/dogs` returns `documentTypes: [{key, label, required}]`, the club's
    `census.dogDocumentTypes` in catalog order with the label in the reader's locale (fallback `club.defaultLocale`),
    for every member and under impersonation. Screen 13 no longer needs `/parameters`, which stays ADMIN only.
  - R-02-02, S02 §3 (Jordi, 25-09): the club gets `displayCity` (club definition, club settings API, `club:apply`
    diff). `/branding` gives `club.city` = `displayCity ?? address.city` and `club.legalAddress {street, postalCode,
    city}`, the registered office, or `null` without a street or a postal code. A `taxId` that `PUT /club` or
    `club:apply` changes is checked by the club's country profile (`ES`: CIF, NIF or NIE with its check character;
    `GENERIC`: not validated). A stored one is never re-checked, so a profile switch keeps it (R-02-06).
  - Seeds: the Cànic seed (and its consumer variant) carries its legal identity: `legalName` «Club Agility Cànic»,
    `taxId` G63189617, the registered office in Sant Andreu de Llavaneres, and `displayCity` «Cabrera de Mar». A club
    applied before gets 1 change, then 0.
  - Follow-ups of the E3-T15 review: tests through the service for the «never charge twice» guard and the decision
    lock; the N-39 decisions' `expiresAt`; the capped codes come from one map; the lock's javadoc says it is one per
    instance. P9 reports `ttlPendingSignupNotificationAdmissions` (R-15-19, amended 25-09).
  - CONVENCIONS_API §4 (amended 25-09): the list `size` is one of 20, 50, 200, 1000 in the OpenAPI document (`enum`,
    default 50), and a value above 1000 is `400 INVALID_FILTER` instead of being cut to 1000. OpenAPI snapshot and
    `docs/openapi/CHANGELOG.md` updated.
  - Round 2: `GENERIC` accepts any tax id (S02 §2); the tax id is checked only when it changes; a refused one in
    `PUT /club` answers `VALIDATION_ERROR` with `details.field: taxId` and `fieldErrors`. `displayCity` is
    `string | null` in the contract. Every optional field the D2 view and the signup results send as `null` is
    declared nullable (`Member`, `PaymentMethodView`, `Address`, `Phone`…), and a nullable object is the OpenAPI 3.1
    union `anyOf [$ref, null]`, `/branding`'s `legalAddress` included. A found family claim's D2 `holder` is the whole
    `FamilyMember` (its number and active dogs); its required `dogs` was `null`.
- E3-T15: gate E3 audit fixes (api), a failure-safe recipient-cap admission (R-04-20, review of E3-T12 round 2).
  - The decision is stored before the allowance is charged: the per-recipient bucket is probed, the decision is written
    to `signup_notification_admissions`, and only a stored admission takes its token (`RateLimits.available` /
    `charge`). A failed write charges nothing, and a retry that finds a stored decision never charges again.
  - The decision lives as long as its event: no `expiresAt` while the event can still retry. Once the outbox commits
    the consumer's processed mark, `expiresAt` = that moment + the club's `jobs.retention.domainEventsDays` (S15, 90).
    The fixed one-day TTL from the decision time is gone.
  - No contract change.
- E3-T14: gate E3 audit fixes (api), the payment methods of a signup.
  - R-04-10: one rule for "enabled". A provider is enabled only with `CLUB.paymentProviders.{provider}.enabled: true`,
    the flag `GET /club` already showed. `GET /signup` offers only those methods, in the configured order. `POST /signup`
    and the D2 `PATCH /members/{id}` refuse any other method with `422 PAYMENT_METHOD_NOT_AVAILABLE`. `configured` does
    not gate the offer. The Stripe checks (`PAYMENT_PROVIDER_NOT_ENABLED`) read the same flag.
  - Seeds: the Cànic seed (and its consumer variant) enables `SEPA_XML` and `MANUAL` without creditor data. The other
    seeds keep the providers they listed, now enabled explicitly. The club definition accepts `paymentProviders` as a
    list of names (keeps the stored flags) or as `{NAME: {enabled}}` (sets them); never credentials. `club:apply` keeps
    the configuration stored outside the file, and the export writes the flags.
  - R-04-19 (web E3-W07 round 2): `GET /members/{id}/signup` returns `paymentMethods: [{type, label, current,
    assignable}]`, the methods D2 may assign. The applicant's current method is always listed; it is marked
    `assignable = false` when its provider has been disabled since. OpenAPI snapshot and `docs/openapi/CHANGELOG.md`
    updated.
  - `bin/e3-smoke` checks that `GET /club`, `GET /signup` and D2 show the same methods.
  - Round 2 (review of 25-09):
    - R-04-19: for an add-dog (member not `PENDING`) the D2 view lists only the member's current method, with
      `assignable = false`, because the D2 `PATCH` answers `400 VALIDATION_ERROR` (`paymentMethod` `READ_ONLY`) then
      (the method changes through D10). During a pending readmission `current` is the submitted method (now tested).
    - R-04-10: reordering `paymentProviders` in a club definition is a change. `club:apply` reports it
      (`paymentProviders order: [...] -> [...]`), stores the new order, and `GET /signup` follows it. The refresh of
      `GET /signup` after `club:apply` (`ClubConfigChanged`, type `ClubUpdated`) is now tested; it already worked.
    - One provider ↔ method mapping, `PaymentProviderFlags.method` / `provider`, used by the offer, the signup and D2
      checks and the D10 method change.
    - OpenAPI: descriptions of `MemberSignupView.paymentMethods` and `SignupPaymentMethodOption` only.

- E3-T13: gate E3 audit fixes (api, 5/5), the checkout follow-ups of the E3-T10 round-2 review.
  - R-04-06 / R-04-26: the checkout leaves out only the rows a readmission superseded, cut at the member's latest `PUBLIC`
    signup block. An `APP_ADD_DOG` block that the code before E3-T10 left in `Member.signup` is no longer a boundary, so
    an earlier add-dog's unpaid rows stay payable; on such a record the public signup's block is read from its dog.
  - R-04-26: every line sent to the payment provider is described in the locale of the submission it belongs to (an
    add-dog's own block, the public signup, a pending readmission's applicant), not in the member's public-signup locale.
  - No contract change (`UpfrontPayments.Line` carries its `submissionId` internally only).

- E3-T12 round 2: the follow-ups of the E3-T12 review.
  - R-04-20: the recipient-cap decision of each event and notification is persisted when taken
    (`signup_notification_admissions`, `_id` = `eventId:code`, TTL one day, no recipient data), so an admitted event keeps
    its right to send across retries and restarts, and a new event is still counted. `RateLimits.admitOnce`, whose
    decision lived only in the instance's cache, is removed.
  - R-04-15: a first month frozen without its `portion` gets the one its frozen amount charged against the plan's monthly
    price on the submission day, or `null` when the amounts cannot tell; never one from today's split day.
    `SignupFirstMonth.portion` is `FULL` · `HALF` · `null`.
  - Step 5: `upfront.firstMonth` appears in the D2 view and in the dry run only when that answer's own lines have a
    `FIRST_MONTH` row (a submission made while BILLING was off has none).

- E3-T12: gate E3 audit fixes (api, 4/4), the follow-ups of the E3-T09 round-2 review and the D2 first month.
  - R-04-06 c / R-04-26: the checkout of a pending readmission sends the applicant's submitted primary address to the
    payment provider as the customer email; the LEFT record and the account's login email are untouched.
  - R-04-20: the per-recipient cap is admitted once per event and notification (`RateLimits.admitOnce`; round 2 persists
    it), so an outbox delivery retried after a provider failure still sends, and only new events count against the cap.
  - R-04-06 c, S04 §8: `SignupSubmitted` carries `locale`, `dogNames` and `upfrontTotal`, and `SignupRejected` carries
    `locale`; N-01 and N-03 read them from the event, so a later submission that reuses the dog (a readmission) no
    longer changes a queued notification. Older events fall back to the submission block.
  - R-04-27: the anonymous `GET /signup` configuration cache is generation-aware (`CacheLoads`): a load that overlapped
    the eviction of a parameter, plan or club write never stores what it read.
  - R-04-15 (web E3-W07): `SignupUpfrontReview.firstMonth {option, portion, startDate, amountDue}` in `GET
    /members/{id}/signup` (frozen at submission) and in the D2 dry run (recalculated after a plan change). The frozen
    `signup.upfront.firstMonth` now stores its `portion`; an older block derives it (round 2: from its frozen amount).

- E3-T09 round 2: the pending readmission (S04 R-04-06 a–d, organizer 24-09) and the family lookup's name key.
  - R-04-05: the identity check and `POST /signup` also match a pending readmission on the primary address it submitted
    (index `{clubId, readmissionRequest.submitted.contactEmails.email}`), so no second pending application is created.
  - D2 cannot change the identity document of a pending readmission: `409 INVALID_STATE`,
    `details.reason = READMISSION_PENDING`; a rejection restores the record exactly, `idDocument` included.
  - N-01 and N-03 of a readmission go to the applicant: the submitted primary address and name, in `signup.locale`. The
    recipient travels in `SignupSubmitted.applicant` / `SignupRejected.applicant`, so a rejection still delivers N-03.
  - R-04-12: `Dog.nameKey` (trimmed, inner whitespace collapsed), written by every census write and by the Playoff
    migration writer, indexed `{clubId, nameKey}` with the primary-strength collation (`dog_name_key`, replaces
    `name_ci`); the startup runner `dogNameKeyMigration` backfills existing dogs idempotently.
  - R-04-22: the validation keeps the member's `accountId` (no second `Account`, the login email never changes); only a
    member without an account is matched or created by its primary email.
  - R-04-20: the per-recipient mail cap reads `signup.rateLimit.notificationsPerRecipientPerHour` per club (default 3).

- E3-T10: gate E3 audit fixes (api, 3/3), the api minors (`roadmap/reviews/gate-E3/consolidated.md` «Minor», api).
  - Signup: a claim FOUND at the lookup but no longer unique or eligible at submission falls back to
    `NOT_FOUND_PENDING` when `signup.allowFamilyGroupPending` allows it (R-04-12); `ACCOUNT_NOT_PROVIDED` reads
    `ibanLast4` in D2, the census list and D1 (migrated SEPA members, R-04-18); a D2 `paymentMethod` PATCH keeps the
    IBAN, holder, holder tax id and `mandateSignedAt` it does not change (R-04-19); the rejection consumer deactivates
    `payload.dogIds` only (R-04-23); GENERIC `validateIban` runs mod-97.
  - `Member.signup` snapshot (§3): `ipHash`, `userAgent`, `paymentMethodTypeRequested`, the frozen `upfront.firstMonth`,
    `validatedAt/By` and `rejectedAt/By/rejectionReason`. An add-dog submission keeps its own block on its dog and never
    overwrites the public signup.
  - Events: `MembershipChanged` of a validation carries `clubId` and the roles `before`/`after`; every identity event
    records its actor and origin (`IdentityEvents`); `UpfrontPaymentRecorded.memberId`; `DogDocumentPending.trigger`
    (`REGISTRATION`, `FILE_REMOVED`); `MemberValidated.dogs` and `DogRegistered.levelId` from the stored dogs; the
    validation assigns the first level without `DogLevelChanged`.
  - N-02 and N-39 render in `Account.locale` (the signup's as fallback).
  - Review of E3-T08 round 2: the checkout charges the rows of every submission of the member (only superseded
    readmission rows are left out); the `nextInvoiceDate` check uses the frozen first-month start while the plan is
    unchanged; the N-01 copies use the event's `planId` and the submission's own locale and upfront.
  - D1: `deltaThisMonth` subtracts leavers by `leftAt` (R-14-02 amended 24-09); `waitingTotal` is `null` without
    `WAITLIST`; `followUpUnread` is `0` without `TASKS`; `percent` is an integer; `RiskNotified.gender` nullable.
  - `GET /branding` adds `club.legalName` and `club.taxId` (R-02-02 amended 24-09).
  - OpenAPI: the S04 error lists name every code their handler can throw; `S04ErrorContractTest` checks it from the
    bytecode.
  - Seed `club-canic`: Pack 6 «Només un cop» / «Solo una vez»; `theme.colors.onPrimary` `#0B0B0B` (A32, AA 5.9:1).
  - Tests strengthened against their §11 rows: T-04-10, T-04-11, T-04-16, T-04-17, T-04-19, T-04-21, T-04-26, T-04-28,
    T-14-02, T-14-11, T-14-22, T-14-23. The unused keys `signup.welcome` and `signup.imageWarning` are removed.
  - Round 2 (review `E3-T10-20260925-0821-codex`, organizer 25-09):
    - the checkout's payable scope is built from the debtor's rows (`UpfrontPayment.memberId`), not from the dogs the
      member owns now: a dog transferred after an unpaid validation (S03 R-03-14) leaves its rows with the member who
      owes them;
    - the N-03 of an add-dog rejection renders in the locale of the rejected dogs' own submission block (S04 §8);
    - OpenAPI: every nullable schema with an `enum` lists `null` in it (14 schemas; `OpenApiConfiguration`
      `nullableEnumsModule`, checked by `OpenApiNullableEnumContractTest` with a JSON Schema 2020-12 validator);
    - `PATCH /members/{id}` and `PATCH /dogs/{id}` join `S04ErrorContractTest`, and their error lists are completed;
    - T-14-22 reads class occupancy from real `class_sessions` in both clubs through the scheduling adapter (the
      `ClassOccupancyQuery` mock is gone from `DashboardIT`);
    - `MembershipChanged` uses `before`/`after` for every emitter (`TeamMembershipService`, `DemoIdentityService`,
      which also adds `clubId`), as `CATALEG_ESDEVENIMENTS.md` states since 25-09;
    - seed `club-canic`: Pack 10 «Només un cop · després 40% dte. en matrícula» / «Solo una vez · …» (mockup 17).

- E3-T09: gate E3 audit fixes (api, 2/3), security and privacy (`roadmap/reviews/gate-E3/consolidated.md` M16–M18).
  - M16: `POST /signup/upload-urls` returns the signed `headers` (`Content-Type`, `If-None-Match: *`); an IT against an
    S3-compatible store (LocalStack S3, signature validation on) proves 403 without them and 412 on a second PUT.
  - M17: `staging`/`prod` refuse to start without `TRUSTED_PROXY_PATTERN` (`TrustedProxyConfiguration`); the limiter
    matches the decoded, normalised path (`identity-%63hecks`, `//` variants); `docs/DEPLOY.md` documents the variable
    next to the Caddy block (`native`, not `framework`), and `s3:DeleteObject` on `signup/` for the orphan cleanup.
  - M18 (E38): a readmission no longer overwrites the LEFT record: the submitted person, contacts, address, payment
    method and consent entries wait in `Member.readmissionRequest`; D2 gets `readmission{current, submitted,
    changedFields}`; validation applies them (masked MEMBER_VALIDATED diff); a rejection restores the record exactly
    (original `leftAt`, `leftReason`, data); the submission is audited (`SIGNUP_SUBMITTED`, `origin = PUBLIC`).
  - Security minors: `signup.rateLimit` read per club; at most 3 N-39 per account and 3 applicant N-01 per address per
    club and hour; consents under impersonation record `actorAccountId` and `origin = BACKOFFICE` (public: `PUBLIC`,
    member: `APP`); anonymous `identity-checks`, `family-group-lookups`, `upload-urls` and `uploads` answer `422
    SIGNUP_CLOSED`, decided on the committed configuration; bounded lookup inputs and indexed lookups
    (`contactEmails.email`, case/accent-insensitive `name_ci` on dogs); `SignupEdited`/`MemberUpdated` diffs masked like
    the audit; signup submissions retry a write conflict in their own transaction (`SignupTransactions`: one 201 and one
    `422 SIGNUP_ALREADY_PENDING`, never a 500); `maskedEmail` «m•••a@e•••.cat» of the account address N-39 goes to.
  - Step 5: marked cache evictions (`DomainEventHandler.evictsAfterCommit`) also run right after the publishing commit
    on this instance: `GET /signup` configuration, the template, the training grid, the public activities and the
    club configuration/host caches. `GET /signup` right after `PUT /parameters/signup.enabled` answers the new value.
- E3-T08: gate E3 audit fixes (api, 1/3), `roadmap/reviews/gate-E3/consolidated.md`.
  - `bin/e3-smoke`: the D1 class occupancy follows S14 R-14-03 for the seeded week (computed from `class_sessions`);
    the chart columns are the progression levels; `GET /signup` texts have no placeholder; the family fare is proposed.
  - M6: `GET /signup.texts` resolves `{deadlineDay}` (`inactivity.requestDeadlineDay`) and `{twoDogsMonthlyFee}` (the
    R-04-13 family fare, money in the locale); no family fare → `familyGroupIntro: null`.
  - M7/M9: `paymentMethods[MANUAL].instructions` = `CLUB.paymentProviders.MANUAL.instructions`. The applicant's N-01
    carries `upfront_total` (frozen `Member.signup.upfront.totalDue`) and `payment_instructions` (copy
    `notif.N-01.upfront.*`); the admins get their own copy (`notif.N-01.admin.*`: name, dogs, plan) with `OPEN_SIGNUP`,
    which the applicant's copy never carries. `SystemEmailRenderer`/`SystemNotificationService` take a copy variant.
    Fixed: `{dogs}` of N-01 was always empty (`Criteria.in` received the id list as one value).
  - M5: `GET /signup.upfront.planQuotes[]`, one quote per offered plan (and the member's own plan in add-dog mode),
    computed with the submission's code; the add-dog `TODAY` option exists after `billing.upfrontCutoffDay` too.
  - M8: assignable plans (`active ∧ module`, whatever `showOnSignup`) for the family fare, the D2 plan and `dryRun`,
    add-dog with the member's own plan, and D2 loading; `GET /members/{id}/signup.planOptions[]`. The public offer
    (`GET /signup.plans`, the applicant's `planIdRequested`) keeps `showOnSignup`.
  - M10 (E39): every `UpfrontPayment` carries `submissionId` (also in `Member.signup`/`Dog.signup`); D2, validation,
    `dryRun`, rejection and checkout read only the rows of each pending dog's submission. A plan change cancels only
    `DUE` rows and never rewrites an amount (`PAID`/`PARTIAL` kept and deducted); with a `CHECKOUT_PENDING` row it is
    refused (`409 INVALID_STATE`, `details.reason = CHECKOUT_PENDING`; `dryRun` warns `CHECKOUT_PENDING`).
  - M11: submission, add-dog, validation, rejection and the D2 edits of a pending row evict the D1 caches right after
    their commit; `GET /members/{id}/signup` returns `warnDays`, and nothing pending → `409 INVALID_STATE NOT_PENDING`.
  - M20 (E36): `GET /me/dogs` lists the member's own `PENDING` dogs (`id, name, breed, sex, ageYears, status`) and
    every dog carries `status`.
  - M21: `nextInvoiceDate` ≥ the first-month start (validation, `dryRun`); `birthDate` in the past and ≥ 1900-01-01
    (signup and member PATCH); `chip` normalised and checked per country profile (`ES` 15 digits, `GENERIC` 8–15
    alphanumerics) in `POST /signup`, `POST /me/dogs/signup` and the D2 PATCH of a pending dog.
  - M12: `GET /members/{id}/signup.dogs[].version`. Flags `allowFamilyGroupPending`/`requireDogDocumentAtSignup` in
    `GET /signup`. E35: the D1 «Gossos per nivell» columns are the active progression levels; the rest count in `others`.
- E3-T08 round 2 (review `roadmap/reviews/E3-T08-20260924-1756-codex.md`):
  - E39b: a plan change or a rejection closes a `PARTIAL` row (`CANCELLED`, amounts untouched) and writes a `PAID`
    correction row for the money received (`UpfrontPayment.correctionOf`); the new rows are «new quote − paid». Paid
    beyond the new quote → `SignupWarning.PAID_EXCEEDS_QUOTE` + `paidExceedsQuote` in the `dryRun` and the validation
    result. A rejection with a `PARTIAL` row answers `paidPaymentRequiresRefund: true`.
  - Fixed: a plan change on legacy rows (no `submissionId`) threw a `NullPointerException` (500).
  - A plan's billed price follows its billing mode: Teràpia (`MAINTENANCE`) offers, accepts and stores its
    `MAINTENANCE_FEE` price (`planOptions`, `proposals.priceId`, `member.priceId`); its upfront stays entry-only.
  - The checkout scope is the member's current submission, whatever its dogs' status, plus every pending dog: a
    validation with nothing paid (R-04-16) no longer empties it.
  - N-01 APP rows use the copies: the admins' row is `variant = admin`, the member's add-dog row the applicant copy
    with `upfront_total` and `payment_instructions` (allow-listed). `Notification.variant` records the copy on every row.
- E5-T14: follow-ups of the E5-T09 and E5-T11 reviews.
  - Demo `seed:demo --reanchor`: registrants go only into the weeks the run generated (`DemoSeedStep.Input.generatedWeeks`),
    never into a kept week. A kept, still-draft, non-past week whose `planning.weeks` row says `validate` is validated,
    so a weekly re-anchor leaves a bookable current week (`seeds/README.md`).
  - `DemoSeedActor.as` refuses to run outside the `local`/`test` profiles (FORBIDDEN, fail-closed without an environment).
  - ArchUnit: `COUNTER_WRITERS` allows only `BookingCounters` and also catches `::counters` method references;
    `CONSUMER_ENVELOPES` covers `*ExternalEvent`, and `ActivityExternalEvent` is no longer a `DomainEvent`.
  - `SystemNotificationService.appOnce/smsIntentOnce/pushIntentOnce` are `Propagation.NEVER` again; the S08 N-15
    consumer uses the new `…InTransaction` (`MANDATORY`) variants.
  - Behaviour change (R-08-13): `WaitlistEntry.offerNotifiedAt` is set after the N-15 rows and only when at least one
    was queued (a member with no account and no phone gets no mark and no N-46); a FIFO expiry clears it.
  - The plans route declares `@SecurityRequirement(name = "clubApiKey")` like the pages route (the snapshot is
    byte-identical); new tests: a SUSPENDED club with a wrong key or none answers `403 INVALID_API_KEY` on every keyed
    public route.
- E3-T07: gate E3 audit run on `de0e17f`, evidence only with no product change.
  - `roadmap/evidence/E3-T07/` holds the S04/S14 spec-test traceability (`trace.py`, CSV and summary: 40 of the 44 ids in scope pass; the 4 missing are front-layer ids).
  - `clean verify` passes (513 unit + 826 IT), both seed commands are idempotent, and the snapshot shows no drift.
  - `bin/e3-smoke` fails on its stale E3-era «Future verticals must stay empty» assertion since the E4-T05 planning seed.
- E5-T12: Josep's answers B29–B33 in the Playoff migration (S18 `MappingConfig` v5, E32), level PENDENT, E29 coverage.
  - The adapter moves to `migration/playoff-v2.yaml` (`version: 2`): «Familiar Abonat/curs» → `ABONAT_FAMILIAR`
    with the family behaviour (B31); `pendent` → level `PENDENT` + `LEVEL_PENDING` (B32); `cadells` → `CAD`; the photo
    reference goes to `Dog.sourceIds.playoffPhoto` for the cutover download (B29). A unit test fails when a mapped plan
    or level code is missing from `seeds/club-canic.yaml`, so `instructors`/`competició 1 gos` stay `PLAN_UNMAPPED`.
  - Optional `persones.csv` (R-18-04 (f)): the joined record adds only its dog to the principal's person, which keeps
    the NIF of the file (`PERSON_MERGED`); the anonymizer keeps the joins.
  - Accounts only for `ACTIVE` members (R-18-12); among shared emails the oldest «Data alta» owns the account (tie:
    lowest member number); the others get `EMAIL_SHARED` and a `familyGroups PROPOSED … field=holder@<row>` report line.
  - Seed level `PENDENT` «Pendent»/«Pendiente» (order 90, #9AA0A6, capacity 5, outside the progression).
  - Behaviour change: the D3 coverage (`GET /coverage`, R-06-06) lists only the active progression levels (E29), so
    Teràpia and Pendent no longer appear; `GET /levels` on the Cànic seed returns 10 levels.
- E6-T01: S10 contract (WP-10-A).
  - 22 S10 routes (`/instructor/day|week|week/export`, `/class-sessions/{id}/attendance` GET/PUT, `/attendances`,
    `/dogs/{id}/instructor-card`, `/me/history`, `/dogs/{id}/observations`, `/tasks*`, `GET /attachments`,
    `DELETE /attachments/{id}`, `/followup*`) with typed S10 §6 forms; they answer 501 behind the real guards
    (`InstructorController`, `TasksController`, `FollowupController`, `E6ContractConfiguration`).
  - Mongo documents and indexes: `attendances` (`clubs.bookings`), `tasks`, `followup_items`, `followup_read_marks`
    (`clubs.followup`), and the `{clubId, entityType, entityId, removedAt}` index of `attachments`.
  - `ClassSession.attendanceSummary` (S10-owned; a planning PATCH keeps it); `AttendanceStatusCalculator` feeds
    `attendanceStatus` to the S06 calendar and instructor day grid through `AttendanceStatusPort`.
  - `DogFollowupPort` (null default) for what the sheet and the card read from the follow-up side.
  - `DogOwnerAccess.ownerOf`: the follow-up guards read a dog's owner without importing census.
  - Upload purposes `TASK` and `DOG_OBSERVATIONS` (INSTRUCTOR/ADMIN, `TASKS`).
  - Events `AttendanceEvent` (`AttendanceMarked`, `NoShowNoticeDue`) and `FollowupEvent` (`TaskCreated`, `TaskUpdated`,
    `TaskDeleted`, `TaskCompleted`, `TaskReopened`, `AttachmentRemoved`), not published yet.
  - Tests: `E6ContractIT`, `E6PersistenceIT`, `E6ResponseContractTest`, `JobCatalogContractTest`, unit tests of the
    window and the guards, ArchUnit `clubs.bookings` ⊬ `clubs.followup` and `platform` ⊬ `clubs`.

### Changed

- E8-T01 round 2 (ruling E85; review `roadmap/reviews/E8-T01-20261001-0822-codex.md`):
  - No `501` stub answers before its authorization and its references. `POST /checkout-sessions` with `bookingId` or
    `upfrontPaymentIds` runs the signup checkout's role, member and club checks (`CheckoutService.authorize`), then needs the
    booking and every upfront payment to be that member's in the club (another member's, another club's or an unknown one →
    404) through the new shared port `BookingOwnerAccess` (bookings supplies `BookingOwners`). `POST /pack-balances` and
    `POST /upfront-payments` need a dog of the named member; the `/me/*` stubs need the caller's member in the club (404; an
    erased member's write → 409 `MEMBER_ERASED`).
  - The Stripe webhook authenticates the body before anything else (`StripeWebhookSignatures`, R-12-21): HMAC-SHA256 over
    `{t}.{body}` under the club's webhook secret, Stripe's 5-minute tolerance, constant-time comparison. A missing, wrong, stale
    or another body's signature, an unknown club, a club without a secret or with one that does not decrypt → `401
    WEBHOOK_SIGNATURE_INVALID` with a `SecurityEvent`, nothing else stored; then `BILLING` and `STRIPE` as before. The secret is
    `paymentProviders.STRIPE.webhookSecretEnc`, decrypted by the new `ProviderSecretVault` with the new `BILLING_SECRETS_KEY`
    (the key E8-T04 step 2 names; AES-GCM, associated data `{clubId}:STRIPE.{field}`; `.env.example`, `application.yml`,
    `DEPLOY.md`). **The production Compose must forward `BILLING_SECRETS_KEY` before a club enables STRIPE** (without it every
    webhook answers 401).
  - `GET /me/inactivity-periods`: each period carries `version` (R-13-04, T-13-26). The four inactivity bodies publish `toMonth`
    (and `comments`) nullable; both PATCH bodies keep field presence (`LifecycleRequests.MonthsPatch.patch()`).
  - **One bank key** (ruling E85): `migration:apply` encrypts the imported IBANs with `BILLING_BANK_KEY` through
    `BankAccountVault` (`MigrationBankVault` delegates; both vaults share `AesGcmCipher`). `MIGRATION_BANK_KEY` leaves the code,
    `application.yml` and `.env.example`; no release used it. **A local database imported before needs a new
    `migration:apply`**: its `ibanEncrypted` values were encrypted under the old key and no longer decrypt.
  - `leave.reasons` defaults: the five MEMBER labels are mockup 15's in `ca` (S13 §10) — «Ja he après tot el que volia», «No trobo
    temps per anar-hi», «No és el que esperava», «Condicionants meus aliens al club», «Altres» — with `es`/`en` proposals for
    Josep's review; keys and audiences unchanged. Both `leave.reasons` rows of `CATALEG_PARAMETRES.md` follow.
  - `CATALEG_ESDEVENIMENTS.md`: the main billing and inactivity/leave rows list the payloads the code publishes (S12/S13 §7).


- E8-T02 round 2 (ruling E87; review `roadmap/reviews/E8-T02-20261001-1424-claude.md`):
  - A receipt number is never reused (R-12-08). A counter never hands out a number at or below the highest one its series has
    issued (rolled-back receipts aside), and a counter key that does not exist yet starts at the counter of another key of the
    same series: toggling `billing.invoiceResetYearly` from D11 goes on from the series' last receipt in both directions, and a
    new year with the reset still starts at `{YYYY}-0001` (`InvoiceNumbers`, `ClubRepository.reserveInvoiceNumbers`).
  - A member with unbilled `PendingCharge`s is billed for them at the month's run even without `nextInvoiceDate` (a validated
    single-class member has none), and the run gives no date to a plan without a periodic fee (R-12-25).
  - The club's next run puts the `PENDING` manual `SEPA_DD` receipts with `includeInNextRun` into its remittance (a `SEPA_XML`
    attempt, `COLLECTING`); a rollback returns them to `PENDING` with the flag kept (R-12-19).
  - A receipt cancelled by a rollback leaves `/me/invoices` (its detail and PDF are `404`), D10's recent receipts, D6's «Tots»
    count and the list's search; D6 lists it only under the `CANCELLED` filter with `rolledBack = true`. An admin may not
    cancel with the reason `ROLLBACK` (`400`). The universal list engine gains a per-query scope (`ListDataset.withScope`).
  - The simulation goes stale when the club's configuration changes (its `updatedAt`: payment providers, modules) (R-12-07).
  - A voided pending charge clears `Booking.charge.chargeInvoiceLineRef`; the receipt PDF names the tax after the club's
    country profile (`ES` → «IVA», `CountryProfile.taxLabelKey`); a `COMPLETED` run's rollback is `409 RUN_NOT_ROLLBACKABLE
    {COLLECTION_SUBMITTED}`.

- E8-T02: the unique `invoice_club_series_number` index of `invoices` now covers the invoices that are not cancelled (partial on
  `status ∈ PENDING, COLLECTING, PAID, FAILED`): a rolled-back run keeps its cancelled invoices and gives its numbers back to the
  next generation (R-12-14). The index E8-T01 created is replaced at start-up. `Club.billing` gains `counters` (the next number
  of each series); `Collection` stores a SEPA attempt's `mandateRef`/`endToEndId` and a manual payment's `channel`/`reference`
  outside the unique `providerRef`. `GET /me/invoices/{id}` reaches the family holder's receipts (R-12-27).

- E6-T06 step 4 (E6-T05's question, ruling E75): `HistoryItem.activityId` is sent only when the activity's page answers
  (`PUBLISHED` or `FINISHED`, S07 §6) and is `null` otherwise, so 25 never links a row to a 404: a registration cancelled in
  time whose activity the club cancels or unpublishes later, and a `CANCELLED_BY_CLUB` row, carry `null`. The rule is one
  method, `ActivityState.memberPage()`, which `GET /me/activities/{activityId}` uses too.
- E7-T03 round 2 (ruling E76):
  - A push subscription never changes owner. Another account on the same browser ends the previous owner's subscription
    and gets its own; the dispatcher checks at every attempt that the subscription is the recipient's. A key that is not a
    point on P-256 is `422 PUSH_SUBSCRIPTION_INVALID`. `push_subscriptions`: the unique `{clubId, endpointHash}` becomes
    unique among `ACTIVE` rows plus unique `{clubId, endpointHash, accountId}` (the old index is dropped at start-up).
  - One variable list per code for D9, the save, the preview and the delivery: the row's variables, their derived forms
    and `club_name`; the member variables of R-11-12 are for `CUSTOM` templates (N-24's list).
  - N-02's template is its APP copy, without the sign-in link, which only its welcome e-mail carries (`link` is required
    there only). S11 §8's rows of N-02, N-13, N-15 and N-16 are the implemented copy.
  - D9 shows and saves a template in the club's languages, also one stored earlier with every product language.
  - The notification log's export: «Destinatari» is the recipient's name, «Canals» each channel with its status, translated.
- E7-T03: the member texts of N-02, N-06, N-08a (SMS), N-13, N-15, N-16 and N-19 follow S11 §8 (the report lists the three
  readings: N-15's FIFO line, N-13's training line, N-16's S15 branches); the engine gives `gender` in lower case
  (`female`/`male`/`other`, S11 §10), so the staff copy of N-21/N-22 selects on `female`; a template is seeded in the club's
  languages only (R-11-01); `NotificationListItem.audience`/`NotificationDetail.audience` are nullable (rows written before
  E7-T02). The T-11-05 snapshots were regenerated.
- E6-T04 round 2 (organizer review, ruling E65):
  - P8 `class-finishing` step (a) decides by the class's own start in S06, never by `WaitlistEntry.classStartsAt` (a copy
    the `ClassSessionUpdated` consumer refreshes later): the plan (`WaitlistService.startedBy`) reads the classes' starts
    with one query (`ClassSessionBookingAccess.startsAt`), and each sweep re-reads the start under the class's seat lock,
    so a class moved from 18:50 to 19:50 is not swept at 18:55 and one moved earlier is swept at its new start.
    `WaitlistEntryRepository.liveStartedBy` is replaced by `liveAll`.
  - P8 step (a) runs only with the `WAITLIST` module (S15 R-15-03): no `SWEEP` in the plan, and a planned one does nothing
    once the module is off; the other steps still run.
  - P3 `no-show-notices` plans **one** item per club and day (`NoShowNoticeBatch`, keyed by the run's local date, with
    `detail {date, attendances: [{attendanceId, bookingId, memberId, dogName, classDate}]}`); its application is one
    claim with one `NoShowNoticeDue`, and the traced attendances and the counters `{notices, late}` come from that claim.
    A mark that leaves the scope and comes back while the run is in progress no longer makes a second batch.
  - N-19 carries `class_description`, the class's description in the recipient's language. Its e-mail follows the
    member's `PERSONAL` preference (through E7-T02's `ChannelResolver`; proven by `NoShowNoticesJobIT`).
  - `seed:demo` without `--week-start` anchors on the first club-local Monday on or after the run date (was the Monday of
    the current week), so the plain `bin/core seed:demo --club=canic --seed=42` seeds the E5/E6 `scenario` (the E6
    fixture of R-10-02's example) whatever the day; `--reanchor` keeps the current week's Monday. On a Tuesday–Sunday the
    E4 planning therefore starts on the next Monday.
  - `bin/e5-smoke` and `bin/e6-smoke` read notifications in the S11 shape of E7-T02 (`recipient.accountId`,
    `deliveries[]`; a skipped delivery is no row); `bin/e6-smoke` checks P3's single item (dry run = run) and N-19's
    `class_description`.
- E6-T04: a class the club cancels (S06) now passes its text to each cancelled booking (`cancelMessage`), so the member
  history (R-10-14) shows «“{adminText}”» on «cancel·lada pel club» and `GET /bookings/{id}` carries it as
  `cancellation.message`. `ClassSessionService.finishEnded` reads the ended classes through the `{clubId, state, endsAt}`
  index instead of every class of the club.
- E6-T01: `TASK_ALREADY_DONE` is 422 (was 409), as `CATALEG_ERRORS.md` §3 rule 0 says. The OpenAPI schema
  `AttachmentResponse` is now `Attachment`. `ATTACHMENT_LIMIT_REACHED` carries `details.max`.
- E6-T01 round 2 (organizer review):
  - `ClassSession.attendanceSummary.notifiedAfterEnd` (default 0 for summaries stored before it) counts the NOTIFIED
    rows whose booking stayed ACTIVE (R-10-05). The attendance total is `booked + notified − notifiedAfterEnd`, so each
    row counts once (R-10-02). A class with every row marked is now `DONE` in the calendar and the instructor day grid,
    not `PENDING`.
  - `POST /attachments` declares the optional `Idempotency-Key` (S10 §6). The same key replays the stored `201` body.
- E5-T12 round 2 (organizer review, R-18-14): two re-execution transitions of `migration:playoff` are rejected, not
  reconciled, with the report line `members ERROR REEXECUTION_UNSUPPORTED`: a record imported `ACTIVE` with an account
  or membership that now arrives `LEFT` (`field=status`), and a `persones.csv` join over a record already loaded as its
  own person (`field=persons`; every join of that principal is dropped). Unlike other errors they do not stop the
  apply: those records stay untouched, the rest is applied, the summary points to `--reset` on staging, and the
  command exits non-zero. Before, the apply kept a stale account link, or failed on `member_playoff_ids` /
  `ID_DOCUMENT_ALREADY_EXISTS` after a clean dry run.
- E5-T12 round 3 (organizer review, R-18-14): the re-execution protection of `migration:playoff` holds per
  destination member, not per source row.
  - Before planning, the planner resolves each record's member and protects every member of an unsupported record.
    It also protects a member that two persons of this load would share, such as a join removed or changed after a
    load, and a member that a record leaves for another one.
  - No row, own or alias, plans a member, dog or identity change for a protected member; each row gets its own
    `REEXECUTION_UNSUPPORTED` line. A joined record of a protected principal reports `field=persons`. A family group
    with a protected holder or member is left as it is (`familyGroups … field=familyGroup`). None of these blocks the
    rest of the load.
  - The summary line tells the dry run («would be left untouched; the rest would be applied») from the apply («were
    left untouched; the rest was applied»); a report with a blocking error says only «Validation failed».
  - Before, removing `persones.csv` after a load planned two changes for one member (the second overwrote the first).
    An ACTIVE same-NIF alias still changed a protected member, and a protected principal or family holder made the
    whole load fail.
- E5-T12 round 4 (organizer review; S18 R-18-14 amended 24-09; B34):
  - `REEXECUTION_UNSUPPORTED` now blocks the whole apply of `migration:playoff`, like any other error. The dry run
    still lists every such row. The report says «Validation failed; no changes applied» plus «N records cannot be
    reconciled with an earlier load (R-18-14). On staging, the way out is --reset and a new load.» The partial-apply
    wording and `MigrationReport.hasBlockingErrors()` are gone.
  - A join that disappears is detected against the stored relationships: a member that this input plans, with a stored
    alias (`externalIds.playoff[]`) that the input no longer resolves to it, is `field=persons`. That covers a joined
    record that is absent or skipped as an old leaver. A family group whose **stored** holder or member is protected is
    never planned (`field=familyGroup`).
  - Seed: new plan `COMPETICIO_1` «Competició 1 gos» (MONTHLY, 1 dog, entry STANDARD, `MONTHLY_FEE`, hidden on signup
    and web, order 50) with its `MONTHLY_FEE` price 4000 EUR (S05 §12), also in `club-canic-consumer.yaml`.
  - Mapping v2: «competició 1 gos» → `COMPETICIO_1`. The new required key `withoutPlan` lists typologies that are not
    migrated as a plan on purpose. «instructors» is the only one: no plan, no `PLAN_UNMAPPED`, and the INSTRUCTOR role
    stays.
- E5-T13 (rulings E33 and E34, follow-ups of the E5-T09 and E5-T10 reviews):
  - R-15-05 (E33): the first run of a process in a club with no `JobRun` of it, outside its window, records
    `SKIPPED{MISSED_WINDOW}` as a baseline without `JobFailed`/N-42, and the S17 matrix reads it as «never executed»
    (OK). The next misses alert as before.
  - R-15-17 (E34): a provider completion that reaches an `EXPIRED` PAY_TO_BOOK checkout, or an
    `UpfrontPaymentSucceeded` for a booking that is already cancelled, logs a WARN and marks the checkout session
    (`lateCompletionAt`, `providerPaymentId`) for the S12 refund (E8-T04 step 12). No event, no catalog change.
    `CheckoutService.complete` takes the provider payment id.
  - R-15-17 (E34, round 2): a completion of a `PENDING` PAY_TO_BOOK checkout past its `expiresAt` is a late
    completion, not an `INVALID_STATE`. The session is expired (line `CANCELLED`, `UpfrontPaymentFailed`, as P7 would
    do) and marked, with the WARN line, and the booking is never confirmed. This covers a booking the club cancelled
    (P7 never sees it) and a `PAYMENT_PENDING` booking whose deadline passed before P7 ran. A provider retry keeps the
    first mark.
  - P9: a run that claimed the platform cycle and ends `FAILED` (its own failure, a lost lease, or the reaper) gives
    the claim back through the new `Job.failed` hook. The claim records its `runId`.
  - AGENTS rule 4: the club-scoped views of a run leave out the platform-pass counters and items: `GET /jobs`
    `lastRun`, `GET /jobs/{name}/runs`, the run sheet, the club's `POST /jobs/{name}/trigger` response and the
    `JOB_TRIGGERED` audit. The stored `JobRun`, the platform trigger and `GET /platform/jobs/overview` keep them.
  - `TIME_FROM_CLOCK` also forbids `OffsetTime`, `Year`, `YearMonth` and `MonthDay` `now()`/`now(ZoneId)`.
  - OpenAPI: the five `/jobs*` operations and `/platform/clubs/{clubId}/jobs/{name}/trigger` no longer publish a bare
    `422` (`@ContractErrors(omit = 422)`); the snapshot loses 60 lines.
  - Tests renamed from `T_15_05_…` to `T_15_04_…` (T-15-04 is the R-15-05 test). `SchedulerTick` documents that it
    renews its lease only between clubs.

### Fixed

- E8-T07: E8-T02's round-2 review follow-ups (ruling E89; S12 R-12-07, R-12-12, R-12-14, R-12-19, §5, T-12-13).
  - A manual receipt whose total is zero or negative is never direct-debited: `POST /invoices` with `includeInNextRun` and such a
    total answers `400 VALIDATION_ERROR {field: includeInNextRun}` before taking a number; one stored with the flag before is
    never picked up (E8-T03's `forNextRun` filter); the admin settles it by hand (R-12-16).
  - A rollback rolls back the run's whole block: a receipt the admin cancelled meanwhile keeps its reason and date, gets the
    `FAILED{ROLLBACK}` collection and `InvoiceCancelled{ROLLBACK}` like the others, and the numbering floor leaves it out, so
    the next generation reissues the same numbers (before, it started after that receipt and left a gap).
  - A receipt is rolled back when its run is `ROLLED_BACK`, not when its `cancelReason` reads `ROLLBACK`: the admin's reason
    is free text again. `/me/invoices`, D6's counts and list (`rolledBack`), D10's recent receipts and the numbering reads all
    take it from the run; `Invoice` gains `rolledBack`.
  - The simulation previews and counts the waiting `includeInNextRun` receipts the run will remit (`invoicesPreview[]` rows with
    `invoiceId` and `displayNumber`; `kpis.count`, `kpis.total`, `byProvider.SEPA_XML`), so D6's confirmation is the remittance.
    A waiting receipt whose member has left, no longer pays by `SEPA_DD`, has no account or signed another mandate since is a
    `NO_BANK_ACCOUNT` incident (closest closed code; proposal in the task report) and stays out of the remittance with its flag;
    with `SEPA_XML` off, `PROVIDER_DISABLED`. A flagged receipt or a pending charge created (or voided) after the simulation
    makes it stale (`409 SIMULATION_STALE`): the simulation keeps the sets it saw.
  - Indexes: `invoices {clubId, series, number: -1}` (`invoice_club_series_number_all`, not partial, not unique), which
    `highestNumber` and `numberedFrom` name in a hint; `billing_runs {clubId, status}` for the rolled-back runs.
- E7-T07: E7-T04's round-3 review follow-ups (ruling E72).
  - The `ANNOUNCEMENT_SENT` audit entry carries the batch in `details {batchId, recipientCount, filters, selection}` (S14 §3),
    written in the send's transaction; its `changes` are empty, because the template does not change. `@Audited` gains a
    `details` expression, and `ANNOUNCEMENT_SENT` is an «event» action (R-14-10), so the entry is written without changes.
    The audit API (`GET /audit-entries`, `GET /audit-entries/{id}`) returns those `details`. Before, the batch was in `changes[]`.
  - `bin/e7-smoke`: the member's N-08a card expects SMS in `channels` only when the SMS delivery was sent. With the log sender
    the SMS badge is still required. With Twilio credentials the allow-list skips the fictional number (`SKIPPED_NOT_ALLOWED`),
    so the real-SMS branch now reaches its step. The smoke also checks the announcement's audit `details`.
    `bin/e7-smoke-test.py` covers both modes with the two recorded answers.
  - `NotificationActionsIT` asserts, for every real E5/E6 action, the complete set of notices it leaves in the club (no
    missing, extra or duplicate recipient, of any code), each with its whole rendered body in the recipient's language.

- E7-T06: notification template follow-ups (E7-T03's round-2 reviews; round 2, ruling E81).
  - Templates stored before E7-T03's round 2 are brought up to date at the API's start-up (`TemplateUpgrade`, before the web
    server and the schedulers; `bin/core` commands skip it). A catalog template the club never edited follows the current
    seed (E81), in the club's languages and in any other one it stores. An edited one, and a `CUSTOM` one, keep every stored
    value in every stored language with only the corrections: the `gender` select keys in lower case (`FEMALE` never matched
    since round 1, so women read «Benvingut»), N-02 without the sentence of its link (round 1's «…: [[link]].» rendered
    empty, and its unchanged save was `TEMPLATE_UNKNOWN_VARIABLE`) and N-08b without E7-T03's `{class_description}`. A
    language the club removed keeps its words (round 2: the upgrade never prunes; D9's next save does). Each change publishes
    `MessageTemplateChanged` and audits `CATALOG_CHANGED` by `system:template-upgrade` (D9's «last change»); nothing when
    nothing changes. Idempotent and conditional on the version read. A template or a whole club that fails is logged with its
    ids only and retried at the next start-up; the API always starts.
  - `AuditWriter.writeAsSystem`: a system process audits its own change (`actorName` = the process, role and origin `SYSTEM`).
  - The applicants' surnames reach N-01 and N-03: the engine derives `member_last_names` for any audience with the name
    facts, and the signup's `member_name` is the full name (first name and both surnames, as every other audience's), each
    part stripped. A readmission's `SignupSubmitted`/`SignupRejected` `applicant` carries `lastName2` (CATALEG_ESDEVENIMENTS, E81).
  - The notification preferences answer `locale` = `Account.locale` as stored, also outside the club's languages (12 and
    D10); only an account without a language reads the club's default.
  - A seed text prints only its row's variables: N-08b's body no longer prints `{class_description}`. N-32c's row gains `date`
    (CATALEG_NOTIFICACIONS, S07 §8; E81) and its SMS prints «([[date]])» again. A save and the preview accept, besides the
    code's variables, only the seed's `select`/`plural` argument names, and only in a `select`/`plural` position (`{active}`
    printed alone is `TEMPLATE_UNKNOWN_VARIABLE`).
  - A variable-parity test over every templated R1 code: each variable a template may use renders with the real facts of
    each audience that reads the template (`TemplateVariableParityIT`); the codes whose owners come later are listed.
- E7-T05: notification engine hardening (the four majors and the minor of E7-T02's round-2 review, and the dispatcher's
  failure-path table).
  - An e-mail, SMS or push the provider accepted is never sent again, whatever happens to its settlement (R-11-09). The
    acceptance goes on the delivery at once (`acceptedAt`, `providerRef`), `claimDue` never claims it again, and any
    dispatcher — another instance, or a new one after a restart — settles it with that acceptance once its lease expired.
  - Before every e-mail attempt, retries included, the address is checked against both bounce marks (the contact's
    `bounced`, the account's `emailStatus`); a suppressed one ends `SKIPPED_NO_CONTACT` without a provider call (R-11-08).
  - A push subscription's bookkeeping of the push service's answer — `lastSuccessAt`, the failure count, and on `GONE` or a
    3rd failure its `EXPIRED` with `PushUnsubscribed` — is part of the retried settlement; its failure is never swallowed
    (R-11-07).
  - The monthly SMS counter and the N-49 marker only move forward: a sender late on the old month counts in the new one
    and never restarts it, and its old-month notice never moves the marker back (R-11-06).
  - A provider call is made only while at least 30 s of the claim's lease are left, so a sender whose preparation outlived
    its lease never sends what another dispatcher claimed since (found with the failure-path table).
  - The e-mails' deep links follow the web's routes (ruling E72): a training booking opens `/entrenaments/{id}`, N-42 opens
    `/parametres#processos`, and N-31's `OPEN_SETUP` no longer opens `/training` (no button).
- E7-T03 round 2: the first use of a template survives a concurrent first use (a `WriteConflict` is read again and
  retried, not raised to the engine; CI of `ca83d97`, T-11-31).
- E5-T31 (ruling E80; the follow-ups of E5-T30's round-2 review):
  - Lapsed signup checkouts are released by P5 `expirations`, step h (daily at `jobs.dailyTime`, with `BILLING`), not by
    P7, so also in the clubs without `SINGLE_CLASS` such as the Cànic (S15 R-15-15, S04 R-04-26). Same effect as before:
    `EXPIRE_CHECKOUT` / `WOULD_EXPIRE_CHECKOUT {checkoutSessionId, minutesExpired}`, counter `expiredCheckouts`. P7 is
    bookings only again. P5 is registered for the first time, so `GET /jobs` and D11 now list `expirations` (no module).
    Its steps are independent beans (`ExpirationStep`), each with its module; step h reaches the checkouts through the new
    `LapsedCheckoutsPort`.
  - `PaymentProvider`'s contract: every call times out within `MAX_CALL_TIMEOUT` (30 s), well below the Idempotency-Key's
    10-minute claim lease (CONVENCIONS_API §7). The fake provider declares it, and the application refuses to start with a
    provider whose `callTimeout()` breaks it.
  - `IdempotencyFilter`: when checking or releasing a claim fails after a failed request (Mongo unreachable), the original
    failure still surfaces, with the new one suppressed, and the claim is still released when possible.
  - A signup checkout whose provider call failed after its key was taken over logs a WARN with the session and the club
    only, and keeps the provider's failure as suppressed.
  - `bin/e3-smoke`: the stranded checkout is released by P5's scheduled run, and P7 is checked to leave it alone.
- E5-T30: signup checkout hardening (the three findings of E5-T28's round-2 review, and the failure paths behind them).
  - A retry with the same `Idempotency-Key` after a lost answer sends the provider exactly the first request. The session keeps
    it (`providerRequest`) while it is open and unanswered, so an admin's edit of the e-mail or the payment method in between
    never reaches the provider under the same `sessionId`. The stored answer and the session's end drop that copy.
  - A provider call that fails, even after the provider opened its session, expires the session on both sides.
  - The provider's completion of a signup session is a late one (E34) unless every row it charged still waits for it. The
    session expires with `lateCompletionAt`, its surviving rows are payable again, and no row is paid.
  - A `PARTIAL` row that enters a checkout keeps its provider and `paidAt`; when the checkout expires or is rejected, the row
    is exactly what it was.
  - A signup completion that arrives after the session's `expiresAt` is a late one (E34); it used to fail with `INVALID_STATE`
    and leave no mark.
  - A new checkout expires the member's signup sessions past their `expiresAt` and charges their rows again. Before, a lost
    provider expiry kept them `CHECKOUT_PENDING` for good.
  - `UpfrontPaymentSucceeded.amountPaid` is what the provider charged for the row: the rest of a `PARTIAL` row, not its whole
    amount.
  - The provider double refuses a known `sessionId` with other parameters, as Stripe does.
- E5-T30 round 2 (CONVENCIONS_API §7, S04 R-04-26, ruling E79):
  - An `Idempotency-Key` whose request stopped (the process died) no longer blocks for 24 h. Past the claim's lease
    (`IdempotencyRepository.CLAIM_LEASE`, 10 min) the first retry with the same key and body takes the claim over, on every
    keyed route; a live claim still answers `409 IDEMPOTENCY_KEY_REUSED {reason: IN_PROGRESS}`. A request whose claim was
    taken over stores nothing, rolls its effects back and answers that same `409`.
  - A signup checkout past its `expiresAt` gives its rows back without a new checkout, with or without a provider session
    and with the provider switched off: P7 `payment-timeouts` expires it (`EXPIRE_CHECKOUT`), D2's validation releases it
    before the plan change or the cash allocation, and every read shows its rows payable.
  - The payment's time decides, not the callback's: a payment made before `expiresAt` whose confirmation arrives later
    settles the rows (paid at that time) while the session and every row still wait for it. E34's refund mark stays for the
    sessions already closed.
  - `bin/e3-smoke` covers the checkout on the fictional `fifo` club (STRIPE): create and replay, completion, expiry, and P7's
    release of a stranded checkout, with the new local/test-only `bin/core checkout:fake-provider`.
- E5-T29: one S08 value, P9 from the api, and the demo seed.
  - `BOOKING_LIMIT_REACHED.details.nextBookableAt` is the start of the next booking week, `week(now).end()`, for a NEXT class
    as for a CURRENT one (S08 §2 row 29 amended 26-09); it was the end of the class's own week, a week too late for a NEXT
    class. Seat hold, confirmation and waiting list alike.
  - `POST /jobs/{name}/trigger` with an `Idempotency-Key` (the web sends one on every POST) ran the process inside the
    request's transaction: P9's plan failed with `ClientSessionException` (`listCollections` in a transaction). Manual and
    platform triggers now run outside any caller's transaction (`JobAdminService`, `@Transactional(NOT_SUPPORTED)`), and
    `JobRunner` suspends a caller's transaction on the manual and scheduled paths; the JOB_TRIGGERED entry reads the
    committed run, as without a key.
  - `q` on a universal list without free-text search (`/bookings`, `/ring-blocks`, `/training-bookings`, `/class-sessions`,
    `/weeks`, `/attendances`, `/followup`, `/jobs/{name}/runs`, their `filter-values`) is `400 INVALID_FILTER`; the engine
    sent Mongo an empty `$or` and answered 500.
  - Round 2 (ruling E75, CONVENCIONS_API §4): a list without search no longer declares `q` (`@ListContract(searchable =
    false)`): `/bookings` and its `filter-values`, `/class-sessions`, `/weeks`, `/attendances`, `/jobs/{name}/runs`, and the
    notification log with its `filter-values` and export.
  - Round 2 (review #1, CONVENCIONS_API §7): a keyed `POST /jobs/{name}/trigger` keeps the request's reference on its run
    (`JobRun.requestRef`, a digest). The retry after a lost answer answers that run instead of running the process again and
    writing a second `JOB_TRIGGERED` entry.
  - Round 2 (review #3, S03 R-03-24): the dogs export's «Titular» cell is the owner's full name only, no longer every value of
    the owner object (id, full name, first name, number, status) (`ListDataset.exportProjection`).
  - `seed:demo` retries a transaction that fails with a `TransientTransactionError` (or a write conflict) up to 3 attempts
    with the shared 50–150 ms backoff, instead of failing the command.
  - `seed:demo --reanchor` without `--week-start` anchors on the later of the Monday of the current week and the recorded
    `weekStart`, so it never moves back (E6-T04 round-2 review #1, ruling E70): a plain run on a Wednesday anchors on the
    next Monday, and a `--reanchor` the same week changes nothing.
- E5-T28: corrections pulled forward by the global audit of 26-09 (census, signup, scheduling, seeds).
  - SEPA → SEPA `PATCH /members/{id}/payment-method` is partial (INC-17, ruling E42): the account (`iban`, or a migrated
    member's `ibanEncrypted` + `ibanLast4`), the holder and the holder tax id the request does not send are kept, with the
    mandate; `sepa.iban: null` clears the account; another type replaces the method. The audit's bank view carries
    `ibanLast4`, and `MemberPaymentMethodChanged.masked` reads it for a migrated account.
  - White-label sender name (INC-25, ruling E48): `messaging.email.fromName` defaults to `""`, which `ClubEmailSettings`
    resolves to `Club.name`; `seeds/club-minim.yaml` no longer overrides it; the row of `CATALEG_PARAMETRES.md` in `docs/`
    changes with `catalog.yaml`.
  - Mandate reference of new SEPA members (INC-30, ruling E43): the validation writes `{clubSlug}-{memberNumber}-1`
    (≤ 35 characters, a long slug is cut; a readmission takes the next sequence) instead of `AH-{memberId}` (39);
    `mandateSignedAt` stays the submission's (S04 R-04-10). `seed:demo` gives its SEPA members the same references.
  - Rejection with an open checkout (INC-32, A3-01): the rejection expires the signup's open session (rows `CANCELLED`) and
    asks the provider to expire it after the commit; a later provider completion of an `EXPIRED` signup session, or of
    one whose rows were closed, takes the E34 path (`lateCompletionAt`, WARN, no `PAID` row, no card on a LEFT record).
    `POST /checkout-sessions` runs in the signup's retried transaction (A3-06), with the provider call outside it.
  - A week is never validated around a loose DRAFT class (INC-34, A4-01): a DRAFT class writes its week (`version + 1`),
    so a concurrent validation conflicts and runs again; a VALIDATED week with DRAFT classes is validated again, keeping
    its `validatedAt`.
  - The ACTIVE dog's chip is normalised and checked per country profile on `PATCH /dogs/{id}` (INC-35, A2-08).
  - D1 and the members list read a pending readmission's submitted name, payment method, image consent and reused dog
    name (INC-33, A3-02); `Member.readmissionPending()` is the one accessor (A3 I-07).
  - Round 2:
    - A rejection that expires a signup checkout gives the rows of the other submissions it charged back to `DUE` (or
      `PARTIAL` when they had received money), so a new checkout charges them (R-04-23/26).
    - A rejection that commits while the provider opens the session: `POST /checkout-sessions` expires the provider's
      session and answers `409 INVALID_STATE`, with no checkout URL.
    - A checkout whose `201` could not be stored is answered again, with the same session, by a retry with the same
      Idempotency-Key. The session keeps a digest of the request that opened it (`requestRef`), and the provider is asked
      again for that session id, which it answers idempotently.
    - A re-validated week writes its `WEEK_VALIDATED` entry: event actions (`WEEK_VALIDATED`, `DATA_EXPORTED`) are audited
      without a field diff (S14 R-14-10).
    - A migrated member's account reads `···· ···· ···· ···· 1332` (R-03-27) on D10, the PATCH answer and the members list.
    - `seeds/club-template-default.yaml` no longer overrides `messaging.email.fromName`, so a new club sends with its own
      name (E48).
    - The spec test ids are in the names of the new tests.
- E5-T27: corrections pulled forward by the global audit of 26-09 (identity, security, shared).
  - Member routes for dual-role accounts (INC-16, ruling E41): the S07, S08 and S09 member routes authorise
    `hasRole('MEMBER')` alone; MEMBER + INSTRUCTOR or MEMBER + ADMIN is served, a token without MEMBER stays 403. The account's own
    (or family group's) booking cancellation and waiting-list exit take the member branch (reason MEMBER, no
    INSTRUCTOR_NOTICE); the instructor's notice stays for other members' bookings. `instructor.3@example.test` is
    `[INSTRUCTOR, MEMBER]` in the Cànic seed, with its own demo dogs.
  - Impersonation `launchUrl` (INC-15, rulings E17/E47): `https://{club app host}/entrar?handoff=<code>`, a one-shot 60 s
    handoff code bound to the grant, redeemed once by the handoff grant (`clubs-app`) into the grant's JWT without refresh.
  - Password recovery (INC-24, ruling E49): a RESET magic link marks its session (`refresh_tokens.passwordResetUntil`,
    15 min); `PUT /me/password` accepts it once without `current`; a LOGIN link never does.
  - `Idempotency-Key` on keyed PUT/DELETE (INC-23, ruling E46): `KeyedRoutes` reads the keyed routes from the handlers'
    own `@RequestHeader("Idempotency-Key")`, replacing the two hand-kept patterns; a GET is never filtered; a contract
    test checks every operation of the snapshot with a required key.
  - Health (A7-07, INC-01 semantics): `UP` only when a bounded (1 s) Mongo ping answers, otherwise `503 {status: DOWN}`
    with the same envelope and a WARN with the traceId (`DatabaseProbe`).
  - Test clock (A7-05): the movable clock and `POST /test/clock` follow `(local | test) & !staging & !prod`, and the
    route carries its own `@PreAuthorize` on that expression.
  - P2 write conflicts (A6-02): `SchedulingTransactions`' nested branch keeps the Mongo conflict as the cause of its
    contract error, and `JobRunner` retries an item on `TransactionRetries.conflict`, so a risk-review cancellation that
    meets a concurrent booking ends SUCCEEDED after a retry.
  - Signed downloads (ruling E61): an SVG is always an `attachment` (also on the public activity file route), every
    signed download carries `Content-Security-Policy: …; sandbox`, and CORS exposes `Content-Disposition`.
  - Round 2 (review of 28-09 14:59, ruling E71):
    - The public activity file route sandboxes every file except a PDF shown `inline` (images and videos `inline`, an
      SVG as an `attachment`).
    - The health never reaches the database through CORS: on `GET /api/v1/health` only the configured platform hosts are
      allowed, another origin gets the same `UP`/`DOWN` envelope without CORS headers.
    - `POST /bookings/{id}/cancellation` describes a dual-role account's own cancellation as `origin APP` (not MEMBER).
  - Round 3 (review of 30-09 11:45): the health never reads a bearer. The bearer resolver ignores `/api/v1/health`, as it
    ignores the signed-file routes, so a real bearer never sends the probe to the persisted signing key ring in Mongo, and
    a malformed or impersonation bearer no longer turns it into a 401/403. `HealthRequests` and the health's CORS match the
    decoded path Spring routes (`/api/v1/%68ealth` included). `bin/e1-smoke` persists its signing key ring and sends the
    member's live bearer during the outage.
- E7-T01 round 2 (review of 27-09 14:39, ruling E66): the S11 contract's four corrections.
  - `POST /email-unsubscribes` publishes `security: []` (it inherited the global bearer); `E7ContractIT` asserts the
    effective requirement of every S11 operation in the live document and the committed snapshot.
  - A `notifications` row written before E7-T01 loads before `messaging:migrate-notifications` runs: the new
    `LegacyNotificationReader` maps the E4–E6 SMS intent's bare-string `action` (and its `entityId`) exactly as the command
    converts it, so `findScoped`, the tenant's finds and the dispatcher's read no longer fail with a converter error.
  - The command converts each row from its values when it writes, never from its listing: one conditional update matches
    the row exactly as re-read and retries when a webhook moved it in between (QUEUED → DELIVERED stays DELIVERED).
  - Catalog alignment (E66): `CATALEG_NOTIFICACIONS.md` (the fourteen variables in «Variables disponibles», `club_name`
    general, the new «Variables noves» sentence), S11 §8 N-08a without `ring_name`, and `CATALEG_ESDEVENIMENTS.md`
    Annex A (`EmailBounced{memberId, email, type}`, `SmsCapReached{month, cap}`). In code:
    `NotificationCatalog.GENERAL_VARIABLES` (`club_name`, used by the engine), `class_description` on N-13/N-15/N-16,
    `gender` on N-21/N-22, `decision`, `source`, `member_first_name` and `dog_name` on N-28. The parity tests have no
    proposal left to pin.
  - Round 1's evidence logs lose their trailing whitespace.
- E6-T03 round 5 (review of 28-09 15:34, INC-47, ruling E41/E71): the keyed follow-up writes never answer 500 under
  concurrency, and a dual-role owner takes the member branch.
  - Every keyed follow-up write runs in its own Mongo transaction retried whole on a write conflict
    (`FollowupTransactions.keyed`), with its idempotency row inside it: the task's creation, completion, reopening and
    deletion, the attachments' upload URL, registration and removal, and the read marks (`IdempotencyFilter.FOLLOWUP`, next
    to round 4's observations). Two requests with different keys that meet on one document answer the spec's code: one 200
    and one `422 TASK_ALREADY_DONE` for two completions (T-10-25), `TASK_NOT_DONE`, `404`, `ATTACHMENT_ENTITY_MISMATCH`,
    `ATTACHMENT_LIMIT_REACHED`, or both succeed (read marks, registrations with room, upload URLs). A stored `204` is
    replayed without `Content-Type`.
  - An account with MEMBER and a staff role that owns the dog registers and removes its own note's files (it got 403) and
    completes its own dog's task as the member (`doneBy.role = MEMBER`); on another member's dog it stays staff.
- E6-T03 round 4 (review of 28-09 10:28): concurrent observation saves answer 409, and the note consumer deduplicates by
  `eventId`.
  - `PUT /dogs/{id}/observations` runs in its own Mongo transaction, retried whole on a write conflict
    (`FollowupTransactions`), with its idempotency row (`IdempotentOperation`), audit entry and outbox row inside it; the
    idempotency filter no longer wraps that route in the request's transaction. Two saves of one version with different keys
    give one 200 and one `409 STALE_VERSION` (the retry re-reads `remarksMeta.version`), never a `500 INTERNAL_ERROR`.
  - The `MemberNoteChanged` consumer stores the event it applied on the MEMBER_NOTE row (`FollowupItem.lastEventId`): the
    same event consumed again changes nothing. The event's instant is compared and stored at the millisecond Mongo keeps,
    so a sub-millisecond replay is never a newer change and never makes the row unread again.
- E6-T03 round 3 (review of 27-09 21:19): every N-20 attempt checks the owner, and the note's author is frozen when written.
  - The S11 dispatcher asks the owners of a notification's event before every attempt, retries included
    (`NotificationFactsPort.deliverable`, a new default hook). A `false` ends the delivery as `SKIPPED_STALE`, with no
    provider call and no event. A hook that throws is a retryable failure of that attempt.
  - N-20 answers it with the census: its recipient must still own the dog. An e-mail whose first attempt failed and that is
    retried after a transfer never reaches the previous owner.
  - `MemberNoteChanged` carries `author{accountId, displayName, gender}`, written in the note's transaction. The D14 row
    takes that snapshot, so a profile changed before the event is consumed never rewrites it. N-22 names the note's writer
    (the event's `memberId`), no longer whoever owns the dog when the event is consumed.
- E6-T03 round 2 (ruling E64, S10 R-10-10 amended 27-09): a task belongs to the dog's current owner.
  - Every owner check of a task, of its attachments and of its completion reads `DogOwnerAccess.ownerOf(task.dogId())`,
    never `Task.memberId`: right after a transfer, before its consumer runs, the previous owner gets 404 and the new one 200.
    `TaskCompleted.memberId` and the impersonated completion's audit entry name the census owner too.
  - The `DogTransferred` consumer moves the tasks and D14 rows to the dog's owner as the census holds it, never to the
    event's destination: transfers delivered late or out of order end with the last one.
  - N-20 goes to the event's `memberId` only while the census still holds them as the dog's owner, with the excerpt
    `TaskCreated` froze at the creation (new payload key `textExcerpt`), never the task's current text.
  - The D14 author (`authorAccountId`, `authorName`, `authorGender`) is whoever wrote the task or the note, stored with the
    row as they were then (`FollowupItem.authorGender`); a note event consumed after a transfer still names its writer.
  - D14 pages hold at most 50 rows (S10 §3): `ListDefinition.maxSize` / `@ListContract(maxSize)`; `GET /followup` publishes
    `size` `[20, 50]` and answers `size=200`/`1000` with `400 INVALID_FILTER`, as any size the list engine refuses.
- E6-T02 round 2: the review's two majors and two minors.
  - CONVENCIONS_API §7 (ruling E62): a repeated `Idempotency-Key` is never answered before the route's own authorization.
    `IdempotencyFilter` leaves the answer on the request (the stored response, or `IDEMPOTENCY_KEY_REUSED`) and
    `IdempotentReplayAspect` gives it in place of the handler method, after the MVC interceptors (impersonation, modules)
    and `@PreAuthorize`. Every keyed route is covered, POSTs included; `IdempotentReplayContractIT` fails if a handler
    method of the api is outside the aspect. The caller's roles and impersonating actor are part of the request hash, so a
    stored answer is never replayed to another authorization context (`409 IDEMPOTENCY_KEY_REUSED {DIFFERENT_REQUEST}`).
  - R-10-16: the attendance sheet and its waiting list no longer fail on a dog without a level with `levels.enabled = false`
    (`levelCode: null`).
  - T-10-03 runs R-10-05's six rows at 240 min through the real `PUT` and S08's cancellation; the parallel `NoticeRules`
    and its unit test are removed. T-10-11 saves at 14:00 (290 min), as the amended spec says.
- E5-T16: follow-ups of the E3-T16 round-2 review (contract nulls, the tax id, test names, one nullable helper).
  - INC-08: `GET /club` declares every `null` it sends (`ClubSettings` and the records it reaches, `Theme` and
    `LastChange.actorName` included); D1's null blocks (`Dashboard`, `DashboardKpis`) and the training booking's
    `override` are the OpenAPI 3.1 union `anyOf [$ref, null]`. Real `GET /club` and `GET /dashboard` responses are
    validated against the snapshot, and no `$ref` in it has a sibling `type`.
  - S02 §3, R-02-06: the club's `taxId` is stored normalized (upper case, without spaces or separators) by `PUT /club`,
    `club:apply` and every other writer (`Club`); the same id with other spacing is no change and is not re-checked.
    `/branding` publishes the normalized form.
  - One `NullableReferences` customizer replaces the four copies in the E3–E6 contract configurations; E2 uses it for
    `ClubSettings`. The regenerated document was byte-identical before the contract changes.
  - Tests named by rule instead of web or unrelated test ids (`R_02_02_…`, `R_02_06_…`, `R_04_10_…`,
    `R_04_19_R_04_25_R_04_26_…`).
- E5-T11: follow-ups of the E5-T08 review, and ruling E29.
  - R-08-13, N-46 gate: the N-15 consumer records the delivered offer on the waitlist entry (`offerNotifiedAt`) with
    a conditional update on `{state: NOTIFIED, notifiedAt}`, in the transaction of the N-15 rows. N-46 compares
    `offerNotifiedAt` with `notifiedAt` and no longer queries `notifications` (`appSentSince`/`appRowSince` removed).
    A seat taken before the N-15 consumer runs now gets neither a late N-15 nor an N-46. The three row-only
    notification writers (`appOnce`, `smsIntentOnce`, `pushIntentOnce`) join the caller's transaction.
  - `notifications.N-46.held` ignores a `SeatHoldReleased` without a live booking of its dog (a released hold): no
    demotion and no N-46.
  - `CensusRepository.save` fails fast (`IllegalStateException`) when a `@ForeignOwned` field differs from the value
    it was read with; `ForeignOwnedSnapshots` records those values when an entity is read.
  - S07 promotion: payload and envelope origin `SYSTEM` (`DomainEvent.Origin.SYSTEM`, no actor), whoever's request
    freed the seat.
  - Keyed public routes (plans, club pages, activities): the key is checked before the club; an unknown slug is 403
    `INVALID_API_KEY`, never 404 `CLUB_NOT_FOUND`.

- E5-T07 round 2: the organizer's six points.
  - Integration tests: the `BookingFixtures.impersonating:126 NoSuchElement` CI flake. `DemoScenarioSeedIT` and
    `DemoPlanningSeedIT` emptied every collection, `signing_keys` included, so a Spring context cached before them
    could no longer sign (`SigningKeys.ring()`). They now use `AbstractIntegrationTest.wipeDatabaseKeepingBootstrap()`,
    which keeps the bootstrap-owned collections (`signing_keys`). No production change.
  - R-09-13 serialisation: one document per ring and training grid slot (`ring_slot_locks`) replaces `ring_day_locks`,
    and the `day:` training lane is dropped. With the lanes off, 20 bookings on 20 different slots of one ring-day
    ended 15 × `409 STALE_VERSION` on the ring-day document; they now all commit. A booking touches its slot; a ring
    block, a class moved onto a ring or an activity block touches every grid slot its range overlaps
    (`TrainingConflictPort.lockSlots`, S09 `TrainingSlotLocks` computes the grid over any number of days).
  - R-09-13, S05 side: a ring deactivated or no longer open to free training touches every slot of its booking
    window (`RingTrainingBookings.lockBookableSlots`), so it conflicts in Mongo with a concurrent booking of the ring.
  - S06 `SchedulingTransactions` waits 50–150 ms (jittered) between its 6 attempts, like the other contexts.
  - `cancelMatching` (S07) takes the lanes of live registrations' activities only.
- E5-T06 round 2: the organizer's seven points.
  - Caches: `shared.application.CacheLoads` is now a per-cache wrapper with a generation counter. A lock-free load
    that overlaps an invalidation drops the value it stored, so a module toggle, a parameter change or a domain
    change can no longer leave the old `ClubConfig` or host lookup (negative lookups included) cached for 5 min.
    `CacheInvalidationRaceIT` reproduces the race (4 failures before the fix) and `CacheLoadsTest` covers the helper.
  - k6 (ruling E28): new fictional load-test club `seeds/club-perf.yaml` + `demo-perf.yaml` (330 members, empty
    5-seat classes). `bin/e5-perf` runs the gated peak with 300 distinct members within 5 s on 10 empty classes (all
    50 seats booked), last seat 50 at once, and the burst (correctness only). RESULT lines give the distinct
    members, the seats filled and the answer histogram. `perf/e5-seat-holds.js` asserts every error code, confirms
    with `Idempotency-Key` = `seatHoldId` and runs exactly one iteration per member.
  - Aggregates: with `ACTIVITIES` off, `/me/bookable-classes.activities` is `null` (nullable schema, S08 §9).
    `/me/home` rows carry `dogName` only with «Tots». The labels of the CLASS and CLASS_WAITLIST rows come from one
    batched class query (`ClassSessionBookingAccess.labels(ids, locale)`).
  - `BookingContext.asOf` may be called only by `Demo*` seed classes (ArchUnit `BOOKING_TIME_OVERRIDE`).
  - The seat-hold pre-check leaves a `CLASS_FULL{heldOnly}` to the locked path (holds may expire in the meantime).
  - `seeds/README.md` gives the exact seed and `POST /test/clock` commands for the web T-08-40. `bin/e5-smoke`'s
    `start()` takes its seed list.

- E5-T10: round-2 review follow-ups (E5-T01, E5-T02, E5-T05), ruling E30 and the platform purge.
  - Jobs: the R-15-22 clock rule also forbids `now(ZoneId)` and `Calendar.getInstance()`. A holder whose lease renewal
    fails applies no further item and closes as a lost lease. The reaper's `FAILED` is counted in
    `jobs.run.duration`. The WARN of a reaped holder carries its local counters.
  - PAY_TO_BOOK: a failed provider call cancels the booking only if it is still `PAYMENT_PENDING`, then abandons the
    checkout and rethrows the original failure. The idempotency key is always released
    (`IdempotentOperation.release()`). The provider must be enabled for the club (`422 PAYMENT_PROVIDER_NOT_ENABLED`).
    `checkoutUrl` is kept on `Booking.charge` while `PAYMENT_PENDING`, so `GET /bookings/{id}` shows it again. P7 also
    expires the timed-out booking's checkout session and line.
  - E30: a booking cancelled because the provider call failed carries `checkoutFailed: true` in `BookingCancelled` and
    sends no N-40. The P7 timeout still sends N-40.
  - D1: the risk rows come from one batched read per collection (`activeBookingsByClass`, `clubCancelledByClass`,
    `bookings`, `people`, `dogs`). The D1 labels (the three languages, the no-ring text, the club's default locale)
    are built by `SessionProjection`. `bin/e5-smoke` asserts that `GET /dashboard .riskReview` equals
    `GET /risk-review`.
  - N-17 stores `class_description` and `ring_name` (its catalog row since 24-09). The notification contract fixture
    covers N-16 (both audiences), N-17, N-33 and N-54.
  - P9: a platform pass purges the `domain_events` and `job_runs` without `clubId` (catalog retention, the last five
    real executions per process kept), once per UTC day, claimed by the first real P9 run of the day.

- E5-T09: review follow-ups for S09/S15/S06 and the seeds (E4-T05, E5-T01, E5-T04, E5-T05 reviews) and two organizer
  rulings of 2026-09-24.
  - Errors: `JOB_UNKNOWN` is 404, `SLOT_NOT_ON_GRID` 400 and `OVERRIDE_NOT_ALLOWED` 403 (`ErrorCode` and §1 of
    `CATALEG_ERRORS.md`; they were 422 by rule 0).
  - S05 rings follow S09 R-09-13 (R-05-08 amended): turning `allowsFreeTraining` off, or deactivating a ring, with
    live training bookings answers `422 RING_HAS_BOOKINGS{bookings[]}`; `PATCH /rings/{id}` with `cancelBookings: true`
    cancels them (`CANCELLED_BY_CLUB` / `RING_NOT_RESERVABLE`, N-47) in the same transaction. `409 RING_IN_USE` stays
    for future live classes.
  - S15: `jobs.tick.overrun` counts the minute ticks a tick lasting past the next one made the scheduler skip (not
    same-minute contention); a long tick renews and then settles its lease. A dry run takes no lease (R-15-08) and a
    dead dry run is reaped after the lease time. P1 `week-opening` drops the grid caches itself, with or without
    `FREE_TRAINING`.
  - S09: the MEMBER occupancy carries no block id (the day grid de-duplicates blocks by ring and time); the
    impersonating admin's late cancellation has no end (R-09-10/R-09-16), also at `now ≥ endsAt`.
  - S08: `ClassSessionBookingAccess.counters` refuses to raise `booked` above the capacity (`CLASS_FULL`).
  - ArchUnit: only `Demo*` seed classes call `DemoSeedActor`; only `clubs.bookings`/`clubs.scheduling` write the class
    counters; the consumer envelopes (`*ForeignEvent`) are no longer `DomainEvent`s, so they cannot be published.
  - Seeds: `seed:demo --reanchor` re-anchors the planning weeks (and their registrants) to the run date on a
    long-lived stack, once per week; `seeds/README.md` says that the demo phone numbers are real-format and that SMS
    must never be sent from a non-production stack.
- E5-T08: review follow-ups for S07/S08 (E4-T04, E5-T02, E5-T03 reviews).
  - S07: a FIFO promotion publishes `ActivityRegistrationChanged{origin: SYSTEM, promoted: true}` (N-32b APP only),
    whatever the promoted registration's origin. The public activities API checks `X-Api-Key` before the club and the
    module: without a valid key every slug answers `403 INVALID_API_KEY` (an unknown slug too, instead of
    `404 CLUB_NOT_FOUND`).
  - Census: `Member.lastDogForClass` / `lastDogForTraining` are `@ForeignOwned`. Bookings, training bookings and the
    census consumers write them without touching `Member.version` (the entity-class `updateFirst` bumped `@Version` by
    itself; `trainingSeq` increments did too), and census saves never rewrite them. An admin editing a member no
    longer gets `STALE_VERSION` because the member booked meanwhile.
  - S08: a same-class swap never raises `ClassBelowMinimum`. `cancelFutureByMember(memberId, by, reason)` takes the
    actor. `GET /bookings` reads a page with one `$in` per collection. Booking events are stamped with the business
    instant (`occurredAt` = `bookedAt` in «as of» seeds; `seeds/README.md`).
  - S08 waiting list: the N-46 consumers return before any write or class lock unless the class has offered entries,
    send N-46 only to entries whose N-15 of that offer was delivered, and also run on the confirmation's
    `SeatHoldReleased`, so a PAY_TO_BOOK booking that takes the last seat notifies when the seat is taken. The claim of
    a demoted entry answers `SEAT_TAKEN` only while the class is full (as the hold). `counters.waiting` is recounted when
    WAITLIST is switched back on (`ClubModulesChanged`).
  - API: `WaitlistEntry.position` is `null` (and no longer required) when `waitlist.mode = ALL_AT_ONCE`; the web must
    regenerate its types.

### Added

- E5-T11 / E29: `Level.progression` (S05 §3; default `true`, levels stored before read `true`; the Cànic seed sets
  Teràpia to `false`). The automatic «{first} i sup.» of S06 R-06-03 counts only the active progression levels.
- E5-T07: concurrency guarantees proven on Mongo, and deterministic outbox dispatch in the integration tests.
  - `shared.application.LocalLanes` replaces the three copies of 256 hashed `ReentrantLock` lanes in
    `ActivityTransactions`, `BookingTransactions` and `TrainingTransactions`. It keeps one fair lock per aggregate
    key (`activity:`, `class:`, `dog:`, `member:`, `slot:`, `day:`, prefixed with the open tenant), never one per
    tenant, taken in key order. The infrastructure property `core.concurrency.local-lanes` (default `true`) switches
    it. `application.yml` and `docs/DEPLOY.md` record the single-instance assumption (ADR-003).
  - `shared.application.TransactionRetries`: the meters `core.transactions.retries{context,cause}` and
    `core.transactions.exhausted{context}` for the retried S07/S08/S09 transactions. The retry budgets are unchanged.
  - S09: every training booking now `$inc`s `Dog.trainingSeq` whatever `bookings.limitUnit` is, so a shared dog
    cannot be booked on two rings at once (review E5-T04 #2). The booking and the S06 writes that check the ring's
    live bookings (ring block create/patch, activity blocks, class moved onto a ring) share a ring-day sequence in
    the new technical collection `ring_day_locks` (R-09-13, review E5-T04 #3). Training lanes add `day:`.
  - Mongo-path ITs with the lanes off: `ActivityConcurrencyIT` (T-07-24/25), `BookingLanesOffIT` (T-08-29/31/32)
    and `TrainingLanesOffIT` (T-09-28/32/33, the dog and ring-day conflicts). Each proves its mechanism with a held
    transaction and the retry meter.
  - Integration tests: `AbstractIntegrationTest` discards the PENDING outbox backlog before each test. The claim is
    global, oldest first and 100 per `dispatch()` call; earlier tests left up to 724 PENDING records, which starved
    a test's own events depending on class order. The T-07-23 Awaitility loop is removed; `OutboxIT` reproduces the
    starvation. `ActivityFixtures` is extracted from `ActivityIT`; `support.ConcurrencySupport` is new.

- E5-T06: S08 aggregates (WP-08-D), the E5 demo scenario, `bin/e5-smoke` and the k6 evidence (WP-08-G, WP-09-F, back
  half of WP-15-E).
  - `GET /me/home` (03, `MemberHomeQuery`): the chips (own dogs, plus the family group's with FAMILY_GROUP), the
    R-08-02 counters of W0/W1 summed over the filtered dogs, and one chronological list of future rows from class
    bookings, waiting-list entries, free training (`MemberTrainingRowsPort`, adapter in `clubs.training`) and activity
    registrations (`MemberActivityRowsPort`, adapter in `clubs.activities`). It also returns the R-08-20 instructor
    visibility, `history.monthsVisible`, `notifications.unreadCount` (in-app rows without `readAt`) and the
    impersonation actor. Module off removes its rows (§9).
  - `GET /me/bookable-classes` (04, `BookableClassesQuery`): exactly one dog (requested, `lastDogForClass`, or the
    first own dog), the pack card (`PackCard` state), the single-class terms and price, the booking-block banner and
    the activities block. Classes come from W0…W2, level-admitted, minus the ones already booked or waited for, with the
    R-08-03 state through `BookableRow` over `BookingEligibility` and `BookingLimits`. The class list and counters come
    from `BookableClassesCache` (30 s); the per-dog state is live.
  - Demo seed: the current week is validated. The E4 waiting registrants join through `WaitlistService.join`. The new
    `scenario` section (applied with a future `--week-start`) books, cancels, joins, trains, blocks and exempts
    through the real services «as of» scenario instants. It adds `seeds/club-fifo.yaml` + `seeds/demo-fifo.yaml` (a
    fictional FIFO + PAY_TO_BOOK club, so P6 and P7 have work). `DemoMembers`, `DemoScenarioSeeder` and
    `DemoTrainingSeeder` are new; `DemoPlanningSeeder` creates the instructor ring reservations; `DemoActivitySeeder`
    adds the scenario registrations.
  - `bin/e5-smoke [--image]` (gate E5 on a disposable stack, with the scheduler on and the test clock moved), and
    `bin/e5-perf` + `perf/e5-seat-holds.js` (k6 peak and last seat, zero-overbooking check).
  - Messages `bookings.home.classTitle` / `trainingTitle` in ca/es/en.
  - Changed: `HomeMember.gender` is optional and nullable (OpenAPI). `TrainingContext.now()` reads
    `BookingContext.now()`, which is identical outside the demo seed. `DemoSeedStep.Input` carries the census member
    ids and the run date. The Dockerfile ships the FIFO club seeds. `E5ContractIT` treats the two aggregates as served.

- E5-T05: S15 scheduled processes of E5 (WP-15-C + the api half of WP-15-B).
  - P1 `week-opening` (R-15-11): one transaction per opening; it invalidates the config cache, warms the S08
    `BookableClassesCache` (W0…W2, 30 s, key `{clubId}:{W0 key}`), sets `Week.openedAt` and emits `WeekOpened` and, with
    FREE_TRAINING, `TrainingCounterReset` (S09 drops its grid cache). N-33 goes out right away, or later from the
    `WeekValidated` consumer. APP rows use one `insertMany` per 500 (`NotificationFanout`); PUSH intents go in batches
    of 100 on their own pool.
  - P2 `risk-review` (R-15-12): the counted dogs are recounted in the item transaction; today's under-strength
    classes are cancelled through S06 (`ClassAutoCancelled`, N-17 to the admins and instructors, N-08a to the
    registrants with the text in each recipient's language); the next days get `ClassAtRisk` → N-16, once per
    booking and once for the admins (`risk` marks). A late run never cancels a class that has started.
  - R-15-12b: N-54 handler of `ClassBelowMinimum`, plus the `WaitlistExpired` re-check.
  - P6 `waitlist-fifo` (R-15-16), P7 `payment-timeouts` (R-15-17), P9 `cleanup` (R-15-19; orphan signup uploads, finished
    exports, processed outbox events, `stripe_events` when present, `job_runs` except the last five per process; the
    TTL collections are only reported).
  - `/jobs*`, `GET /risk-review` (form A, also feeding the S14 D1 card's names) and `/platform/jobs*` served;
    `bin/core jobs:run <route-id> [--club=] [--dry-run]`.
  - Messages `notif.N-16/N-17/N-33/N-54.*` in ca/es/en; `scheduling.autoCancel.text` now takes `{minDogs}`.

- E5-T04: S09 free training (WP-09-B + WP-09-C).
  - `GET /training-slots` (R-09-02/03/04/15): computed grid (never persisted) from opening hours, holidays, DRAFT/ACTIVE
    classes, ACTIVE ring blocks and ACTIVE bookings, with Java DST semantics; MEMBER clipped to the booking window, staff
    ≤ 31 days with `occupants[]`, `block`, `classSession`; `setup` with COURSES through the new `RingSetupPort` (null
    object until S16). Static layer cached per `{clubId, date}` (60 s, invalidated by the `training` consumers); the
    booking path always reads live data.
  - `POST /training-bookings` (R-09-05…09, R-09-16): one Mongo transaction retried whole on DuplicateKey/WriteConflict,
    `trainingSeq` `$inc` per unit, the partial unique seat index as final guard, «Qualsevol» in catalog order, counter by
    session week, impersonation (`BACKOFFICE`, `override.limit`, audit `TRAINING_BOOKED_BY_CLUB`).
  - `POST /training-bookings/{id}/cancellation` (R-09-10): threshold on instants, ADMIN_LATE with a reason for the
    impersonating admin (audit `TRAINING_CANCELLED_BY_CLUB`); system paths `cancelFutureByMember`, `cancelForInactivity`,
    `cancelForDog` (not scheduled here) and `cancelByClub` (R-09-13, `Propagation.MANDATORY`).
  - `GET /me/training-summary`, `GET /me/training-bookings`, `GET /training-bookings/{id}`, the universal list
    `GET /training-bookings` and its ADMIN export.
  - Real `TrainingOccupancyPort`, `TrainingConflictPort` (S06 day grids, class and ring-block conflicts, S07) and
    `TrainingBookingsQuery` (S14 dashboard), registered by `TrainingAutoConfiguration`.
  - Notifications N-06, N-07 and N-47 (APP + EMAIL + SMS intent) from outbox consumers, with `notif.*` keys in ca/es/en.

### Changed

- E5-T05 Round 2: S15 review fixes.
  - S14 D1 risk card = `GET /risk-review`. The dashboard maps the form-A rows of `RiskReviewQuery.rows()`
    (`AUTO_CANCELLED` → `CANCELLED`, `WILL_REVIEW` → `PENDING_DECISION`) through the new `RiskReviewSource` port and no
    longer evaluates risk itself. The `ClassSessionsQuery` and `RiskEvaluator` dashboard ports are removed. The OpenAPI
    is unchanged.
  - P2 `risk-review` neither cancels nor warns about a class that has already started (`skippedStarted`), also with
    `classes.riskAutoCancelSameDay = false`. Form A leaves such classes out.
  - R-15-12b after a FIFO expiry: P6 re-checks the minimum inside its own item transaction. The separate
    `alerts.WaitlistExpired` consumer is removed.
  - N-16: the admins' copy has its own wording (ICU `select` on the new variable `audience` = `STAFF` | `MEMBER`), in
    ca/es/en.
  - P9 `cleanup`: `CleanupRepository` binds every query to the open tenant (`TENANT_MISMATCH` otherwise). The five
    `job_runs` kept per process are the latest real executions, so dry runs and `SKIPPED` rows no longer count.

- E5-T02 Round 2: S08 R-08-18 PAY_TO_BOOK now runs end to end.
  - The booking transaction only prepares the checkout in Mongo: the `SINGLE_CLASS` `UpfrontPayment` line with the new
    `bookingId` (model `UpfrontPayment.bookingId?`) and a `checkout_sessions` row with `bookingId`.
  - The provider checkout opens once, after the commit, with no seat lock held. The 201 with `checkoutUrl` is stored for
    idempotent replay after that.
  - If the provider call fails, the checkout is abandoned and the booking is cancelled at once (`PAYMENT_TIMEOUT`).
  - The provider's completion or expiry (`CheckoutService.complete` / `expire`) emits `UpfrontPaymentSucceeded` /
    `UpfrontPaymentFailed` carrying `bookingId` and `concept`. The booking consumer settles the booking (ACTIVE + N-04,
    or CANCELLED + `SeatReleased` + N-40).
  - The signup flows never list, charge, replace or cancel booking lines, and a booking payment never replaces the
    member's payment method.
  - An impersonated late cancellation is audited as `BOOKING_CANCELLED_LATE` too (S14 R-14-09).
- E5-T01 Round 2: the final write of a job run is conditional (R-15-04/R-15-06). `JobRunRepository.finish` replaces the
  row only while it is still `RUNNING` under the same lease holder. `SchedulerRun`/`JobFailed` are published only when
  that write closed the row, so a reaper with a stale read and a slow holder whose lease was reaped change nothing. A
  reaped run gives up its claim (`exclusive = false`), so a dead `CATCH_UP` is retaken as `CATCH_UP` on the next tick.
  The R-15-22 ArchUnit rule also forbids `Clock.systemUTC()`, `Clock.systemDefaultZone()`, `Clock.system(zone)` and
  `new Date()` outside `ClockConfiguration`.
- E5-T04: `MongoUsageCounter` counts `training_bookings.state = ACTIVE` (was the provisional `status`); the export of
  `/training-bookings` is ADMIN only (S14 R-14-12, the shared `ExportPolicy`); the APP notification variables keep
  `time` and `has_admin_text`; the idempotency filter runs `/training-bookings` and its cancellation in their own
  retried transaction and replays business 409/422 like S08.

### Added

- E5-T03: S08 class waiting list (WP-08-C).
  - `POST /waitlist-entries` (R-08-12): the class must be full by bookings alone, then the booking eligibility
    chain, then `waitlist.maxPerClass`, `maxPerDogPerWeek` / `maxPerDogPerWeekIfAttended` (per owner with
    `limitUnit = MEMBER`), and the seat must be acceptable. `position = max + 1`; writes `lastDogForClass`.
  - Reads: `GET /waitlist-entries/{id}` and `GET /class-sessions/{id}/waitlist-entries`.
  - Leaving: `POST /waitlist-entries/{id}/cancellation` sets `MEMBER` or `ADMIN` and emits `WaitlistLeft`.
  - Claim: `POST /waitlist-entries/{id}/claim` runs the R-08-08 confirmation transaction (swap, BR-01). A hold
    through a taken offer answers `SEAT_TAKEN`, an expired FIFO offer `WAITLIST_OFFER_EXPIRED`.
  - Offers: the `SeatReleased` consumer notifies every entry (`ALL_AT_ONCE`) or one per free seat (`FIFO`, with
    `confirmBy`). The `WaitlistExpired` consumer calls `offerNext`. Both are idempotent by state.
  - Demotion: in `ALL_AT_ONCE`, the booking that takes the last seat sends the other NOTIFIED entries back to
    ACTIVE, inside the same transaction.
  - Consolidation: a direct booking consolidates the dog's entry (`BOOKED_DIRECTLY`).
  - Silent cancellations: `WaitlistTransitions.cancelAll` (S06), and `WaitlistService.sweepStarted` (for E6's P8,
    not scheduled here) and `cancelByMember` (`MEMBER_LEFT`, S15 §13 proposal).
  - Notifications, only from outbox consumers: N-15 (APP + SMS intent + PUSH intent, action `CLAIM_SEAT`) and
    N-46 (APP).
  - `counters.waiting` is kept in each transaction and is 0 with WAITLIST off.
  - The `ClassSessionUpdated` consumer also refreshes the class start and week copied onto live entries.
- E5-T02: S08 class bookings (WP-08-B). Booking weeks from `bookings.weekOpensAt` in club-local
  time (DST-safe, no weekday literal), weekly limits by dog or owner with swappable / not
  selectable bookings, one ordered eligibility pipeline (dog, member, block, leaving, inactivity,
  level, class, week, pack), `POST /seat-holds` in one Mongo transaction serialised by
  `seat_locks` (retry ≤ 3, in-process lanes, live holds only), `DELETE /seat-holds/{id}`,
  `POST /bookings` with the atomic swap, PAY_TO_BOOK / CHARGE_ON_ATTENDANCE (SINGLE_CLASS),
  idempotent replay including stored 409/422, `GET /bookings/{id}` (`displayState`, R-08-20
  instructor visibility), `GET /me/bookings`, `GET /bookings` (universal list),
  `GET /class-sessions/{id}/bookings`, HMAC-signed `.ics`, cancellation in time / late at
  `bookings.lateCancelThresholdMinutes` (240) with `SeatReleased{notifyWaitlist}` (strictly
  above 30 min), `ClassBelowMinimum` guarded by `risk.lowAlertSentAt`, instructor «ha avisat»,
  system cancellations, audit `BOOKING_CREATED_BY_CLUB` / `BOOKING_CANCELLED_BY_CLUB` /
  `BOOKING_CANCELLED_LATE`, outbox consumers N-04 / N-05 / N-36 (APP + EMAIL + SMS intent) /
  N-40 and `ClassSessionUpdated` / `UpfrontPayment*` consumers. Real `ClassBookingsPort`
  (`cancelAllByClub` also cancels live waiting-list entries) and `BookingActivity` adapters;
  ports with null-object defaults for E6/E8/E5-T03 (`AttendanceStatePort`, `PackBalancePort`,
  `InactivityPort`, `WaitlistConsolidationPort`) plus local/test pack and inactivity stand-ins;
  `SingleClassChargePort` over `payments.application`. New env var `BOOKING_CALENDAR_KEY`.
- E5-T01: contract of S08 (bookings, seat holds, waiting list), S09 (free training) and S15
  (scheduled processes): 32 guarded `501` operations, wire forms, error `details` schemas and
  the `bookings`, `seat_holds` (TTL), `waitlist_entries`, `seat_locks`, `training_bookings`
  (partial unique active-seat guard), `job_runs` and `job_locks` documents with their indexes;
  `Week.openedAt/openingNotifiedAt`. Process framework in `platform.application.jobs`:
  `JobCatalog` (ten R-15-01 rows), `Job {plan/apply}`, `JobOccurrences` (club-local occurrences,
  DST, catch-up windows), `SchedulerTick` (every minute, `tick` lease), `JobRunner` (switch,
  module, club status, leases with renewal and reaping, one transaction per item, dry run,
  `SchedulerRun`/`JobFailed` on the outbox, Micrometer `jobs.*`), audited manual trigger
  (`JOB_TRIGGERED`), N-42 consumer (one per process and local day), the test-profile
  `TEST_NOOP` job and `POST /api/v1/test/clock` (`test`/`local` only). `BookingEvent`,
  `TrainingEvent` and `SchedulerEvent` envelopes; ArchUnit rule R-15-22 (time from the Clock).
- E4-T05: `seed:demo` adds the E4 planning/activities demo (`--week-start`, default
  the club-local current Monday) through the S06/S07 services in one transaction:
  templates «Setmana A»/«Setmana B» (one `RING_DOUBLE_BOOKED`)/«Dissabtes», week +1
  GENERATED (draft), week +2 VALIDATED with registrants, the R-06-10 class (4 + 2
  waiting), a RISK_REVIEW cancellation, a maintenance block, an
  `INSTRUCTOR_DOUBLE_BOOKED` loose class and the four D7 activities (tournament
  published over a class → `CANCELLED{ACTIVITY}`). New shared `DemoSeedStep` hook,
  local/test `DemoClassBookings` adapter (`demo_class_bookings`, replaced by E5's
  `ClassBookingsPort`), `ClassSessionService.bookingCounters` (S08 counter writer path)
  and fictional member phones (`phoneNumberFormat`). `bin/e4-smoke` rehearses gate
  E4 (back) on a disposable stack; `DemoPlanningSeedIT` covers T-06-28/T-07-32 (back)
  and `DemoBookingsTest` the demo bookings adapter/seeder guards (branch coverage gate).
  No API, parameter, event, notification or error-code change.

### Changed

- E5-T02: the E4-T05 demo bookings adapter and `demo_class_bookings` are removed; `seed:demo`
  books the same registrants through `SeatHoldService` + `BookingConfirmationService` (as of the
  W+2 opening) and waiting registrants become `waitlist_entries`. `ClassSessionService.bookingCounters`
  is replaced by `ClassSessionBookingAccess.counters` (no catalog reference lock inside booking
  transactions). The idempotency filter replays stored 409/422 outcomes of `POST /bookings` and
  the claim route. OpenAPI: only nine operation descriptions change (no longer 501).
- E4-T04 Round 2: Wait for durable impersonation notifications with a bounded
  assertion in T-07-23 instead of assuming notification rows are immediately ready.
  After the organizer removed the backticks from the deferred S14 R-14-09 names,
  full verification passes again (401 unit / 580 integration tests); the OpenAPI
  snapshot is unchanged.

- E4-T05: Record blocked integration-seed requirements: current-week fixtures
  conflict with past-date guards, and the tournament's ACTIVE-class cancellation
  conflicts with keeping its week in GENERATED state. Resolved by the organizer's
  week +1/+2 arrangement (2026-09-19); implemented in the E4-T05 entry under Added.

- E4-T04: Implement activity editing, publication and ring synchronization,
  per-person registration with FIFO promotion, member views and public localized
  activity feeds with signed files. Add audited lifecycle changes, N-32a/b/c/d
  notification delivery, universal lists/exports, system cancellations and the
  finish-ended CLI. Preserve atomic idempotent responses through transaction retries.

- E4-T03: Implement transactional week validation, class edits/cancellation,
  ring blocking and activity synchronization; serve calendar and privacy-aware
  member/instructor day grids. Add replaceable booking/training ports, risk and
  dashboard projections, the finish-ended CLI, audited changes and durable
  localized N-08a/N-08b delivery with SMS intents. Cover rollback, concurrency,
  tenant/role/module variants and the disposable HTTP rehearsal.

- E4-T02: Implement planning template edits, localized automatic descriptions,
  live inconsistencies and coverage, and transactional draft week generation
  with holidays, club-local time, concurrency protection and idempotent replay.
  Add audited physical deletions, catalog reference locks, cache invalidation,
  universal week lists and tenant/role/domain/integration tests.

- E4-T01: Publish 31 scheduling and 24 activity contract operations with typed
  OpenAPI projections and guarded 501 responses; add tenant-scoped Mongo documents
  and indexes, final scheduling usage projections, activity upload purposes,
  catalog event/notification fixtures, and security/privacy/persistence tests.

- E3-T05: Add the one-command Compose signup/dashboard gate (`bin/e3-smoke`,
  including image mode), reviewable fictional pending signup fixtures with
  one overdue missing-account warning, and the E3 deployment/browser checklist.

- E3-T04: Serve the admin dashboard and menu counters from tenant-scoped census
  aggregations with club-local calendar boundaries, cached locale variants and
  outbox invalidation. Add shared dog activity and replaceable scheduling,
  booking and follow-up ports, risk/pending builders, tenant/role tests, and
  nullable occupancy plus optional billing-warning contract corrections.

- E3-T03: Implement public signup, signed documents, recognition, tenant-scoped
  encrypted replay, review/edit/validation/rejection, and authenticated add-dog.
  Persist census consent history, atomic member numbers, identity membership and
  upfront payments with the outbox; deliver N-01/02/03/37/39 through SYSTEM mail.
  Add the local/test checkout gateway, rate limits, explicit signup seeds, amended
  OpenAPI choices and checkout ownership, and a disposable curl/mailbox rehearsal.

- E3-T06: Keep public health independent of tenant data, preserve framework error
  statuses, and log unexpected failures with their response trace ID. Release
  idempotency keys and roll back writes on handled 5xx responses. Add explicit
  Compose healthchecks, configurable MONGO_PORT, and always serialize token scope.
  Document the Mac IPv4 gate and cover health, error, rollback and token regressions.

- E3-T02: Add pure signup contact, postal lookup, first-month and upfront-payment
  rules, family matching and fare proposals, consent renewal and state transitions.
  Reuse country profiles and catalog prices, preserve census document normalization,
  and add ca/es/en gender-aware signup messages with S04 unit and architecture tests.

- E3-T01: Publish eleven S04 signup, checkout, add-dog and validation contract
  stubs with tenant/role/module guards, typed request/response schemas and fictional
  fixtures. Reserve signup list fields, align dashboard enums and nullable blocks,
  and correct signup error mappings to the closed catalog's canonical status rule.

- E2-T11: Apply and export typed club catalogs with idempotent references, audited
  updates and protected price history. Seed the Cànic levels, rings, plans, prices,
  provisional FAQ and cleaned page text. Add the deterministic local demo census
  (184 active members, 242 dogs), family/team/document fixtures and repeat-run guards.
  Adopt the approved MIGRATION_APPLIED audit action with migration counters and
  update its public contract.

- E2-T10: Add the versioned Playoff census mapping, documented input schema,
  deterministic anonymizer and fictional incident fixtures. Import members,
  dogs, explicit families and identity memberships through an atomic tenant-scoped
  apply with encrypted bank details, cutover mandates, outbox/audit and idempotent
  source IDs. Preview reports write nothing; unresolved mappings remain warnings.

- E2-T13: Count export admission on tenant/base-field matches with a maxRows + 1
  bound, skipping census enrichment while preserving joined/computed filters.
  Keep exact rendered totals and cover 5,000/5,001 and 100,000/100,001 boundaries,
  selected IDs, tenant isolation and timed oversized rejection with an unordered bulk fixture.
  Align the existing audit contract assertion with S14's approved ONBOARDING_COMPLETED entry.

- E2-T09: Implement tenant-scoped admin audit lists, member impersonation history,
  filters, detail reads and synchronous/background XLSX/PDF exports with nested
  sensitive-value masking and localized column labels. Verify parameter/level
  lastChange summaries and exhaustive audit-action coverage; document object
  storage deployment and publish the updated OpenAPI contract.

- E2-T12: Add tenant-scoped club pages, publication history, limited Markdown validation,
  admin editing, member/public reads, transactional audit/outbox, and idempotent
  draft-text seeds through club:apply. Publish the OpenAPI contract.

- E2-T06: Implement the S03 census with tenant-scoped members, dogs, family groups,
  document uploads, booking blocks, payment-method masking, owner profiles, tasks
  projections and audited outbox consumers. Preserve identity/onboarding compatibility,
  normalize country-profile phones, expose handler and license fields, retain bookings
  on level changes, and derive billing mode from plans. Add private local/S3 attachments,
  concurrency and permission tests, and refresh OpenAPI.

- E2-T08: Complete asynchronous list exports with tenant-scoped claims, per-club
  concurrency and account rate limits, streamed XLSX/PDF rendering, localized
  headers, masked values, seven-day signed downloads, retries and file cleanup.
  Add local/S3 storage with persistent development volumes, caller-owned job
  endpoints and POST export aliases;
  retain transactional completion audit/outbox and refresh OpenAPI.

- E2-T05: Implement tenant-scoped plans and dated prices, monthly billing modes,
  atomic price supersession and invoice locks, entry-fee and discount proposals,
  and localized public plans with club-key access. Add role, tenant, concurrency
  and pricing tests; refresh the OpenAPI snapshot.

- E2-T04: Implement instructor and administrator profiles, shared member-role
  assignment, tenant-scoped usage guards and concurrent last-administrator
  protection. Process member leave through the outbox, retain the last admin
  with an audit reason, and publish audited membership/profile changes atomically.
  Add team integration tests and update the OpenAPI snapshot.

- E2-T07: Implement reusable tenant-scoped member/dog lists, typed filters,
  facets, sparse fields, saved-view CRUD and masked XLSX/PDF exports. Queue
  exports above 5,000 rows for E2-T08, record completed exports in audit and the outbox,
  document list-provider integration, and refresh the OpenAPI contract.

- E1-T10: Widen identity account locales to all seven product languages and
  interpret timezone-free Learn imports in Europe/Madrid. Add regression tests,
  an opt-in private local email mailbox and a disposable E1 identity smoke script;
  refresh local authentication documentation and the OpenAPI snapshot.

- E1-T13: Browser refresh tokens now use host-only HttpOnly cookies with rotation,
  same-host request validation and logout/revocation clearing. BODY clients retain
  their token responses. Added audited platform-role GET/PUT endpoints with a
  concurrent last-admin guard, an idempotent deployment bootstrap CLI, proxy
  recipes, regression tests and the regenerated OpenAPI contract.

- E1-T11: Make OpenAPI model properties required by default, with explicit optional
  fields across existing contracts, preserved empty required arrays, and regression
  checks for model annotations and byte-identical snapshot regeneration.

- E1-T03 Round 2: Return the approved `WEBHOOK_SIGNATURE_INVALID` error with HTTP 401
  and record signature failures as security events. Audit account email suppression
  as `ACCOUNT_EMAIL_STATUS_CHANGED`, with webhook regression tests and the updated OpenAPI contract.

- E1-T01 Round 2: Align onboarding schemas and the postpone route with S01 v0.3;
  move public magic-link requests to `/api/v1/auth/magic-link` with the existing
  authentication IP quota; add password, verification, onboarding and gender fields
  to `Me`, with contract, serialization and tenant/role tests.

### Added

- E1-T14: Publish green main builds to private GHCR for amd64 and arm64. Add a
  consumer Compose stack with image-contained fictional seeds, private local mail,
  up/down helpers and an image mode for the disposable E1 smoke; document pulls,
  local proxy hosts and the staging image handoff. Disable Mongo's wall-clock TTL
  worker only in the disposable integration-test server to preserve clock-controlled fixtures.

- E2-T03: Tenant-scoped levels, rings and FAQs with localized text, ordering,
  usage guards, optimistic edits, transactional audit/outbox records and reduced
  reader views. Add pure class/ring capacity and D3 coverage calculations. Remove
  the obsolete club-level difficulty field and align the OpenAPI contract.

- E2-T02: Audited parameter and club settings APIs with scoped overrides, retained
  reset history, optimistic concurrency, immediate cache refresh, self-service
  module toggles, labeled holidays and country-profile lookups. Suspended clubs
  now reject identity sessions. Added tenant/role, rollback and concurrent-edit
  tests and updated the OpenAPI contract.

- E1-T07: Learn CSV import CLI with unchanged bcrypt credentials, idempotent
  account linking, explicit audited platform-admin grants, guest exclusion,
  write-free previews and reports without personal data. Added a fictional
  50-account fixture and T-01-14 import, login, conflict and rollback tests.

- E1-T09: Fictional Cànic/minimal account definitions,
  tenant role reconciliation, insert-only credentials and onboarding defaults,
  environment password guards, and an accounts-only identity seed alias.
  Updated seed schema, regression tests and local setup instructions. Aligned the
  Cànic parameter fixture and public audit-action enum with the approved catalogs.

- E1-T06: First-access onboarding with versioned platform and tenant-specific club
  consent history, configurable profile fields, mandatory initial acceptance and bounded
  postponements for policy renewals. Account/member updates and completion audits share
  a transaction; integration tests cover concurrency, rollback, roles and tenant isolation.

- E1-T05: OIDC discovery, S256 authorization-code flow, scoped userinfo and RP logout,
  with cookie-bound apps/id login continuation and five configurable first-party clients.
- AES-256-GCM encrypted Mongo signing-key ring and `identity:rotate-keys`, retaining
  the previous RSA verification key; code/session/rotation tests and `bin/oidc-smoke`.

- E1-T04: Tenant-bound impersonation grants with member-only JWTs, no refresh tokens,
  live grant validation, revocation events, and admin/member attribution on audited writes.
- Single-use 60-second app handoff codes, stored as hashes and bound to the account,
  club, destination client and source session, with verified destination URLs and security telemetry.
- Grant integration tests for roles, tenants, expiry, concurrency, rollback and credential
  isolation; refreshed the OpenAPI snapshot for the implemented identity contracts.

- E2-T01: S02/S03/S05/S14 API contracts for settings, census, catalogs, saved views,
  audit, exports, privacy requests and dashboard schemas, with standard 501 stubs.
- Universal list metadata, role-specific response projections, canonical catalog errors,
  explicit binary/queued export responses, and public postal-code/API-key contracts.
- Contract and response fixtures covering every new operation's role/tenant boundaries,
  module guards, wire formats and sensitive-field allowlists; updated OpenAPI snapshot.


- E1-T02: Idempotent account creation, tenant membership services, single-use magic
  links through SYSTEM email, sliding refresh rotation, device sessions, progressive
  login lockout, and per-email/IP magic-link quotas.
- Optional password changes with HIBP checks, remembered profiles, account updates,
  and account-wide or club-specific session revocation with transactional events.
  Added identity integration tests, a curl/mailbox smoke test, and Cànic branding city.

- E1-T03: SendGrid transactional email with local/test sinks, fixed N-25/N-26/N-27
  copy in Catalan, Spanish and English, Thymeleaf club branding, and a SYSTEM
  notification log with transactional outbox state events.
- Signed SendGrid callbacks with atomic event deduplication, delivery tracking,
  account email suppression and audit; environment-only provider configuration,
  startup guards, mocked-provider tests, and the webhook OpenAPI contract.
- Synchronized the executable parameter catalog with the organizer-approved
  `signup.onboardingFields` and `legal.maxPostpones` entries already in the catalog document.

- E1-T01: Complete S01 identity OpenAPI contract with typed request/response schemas,
  five documented token grants, OIDC routes, account/profile/session/onboarding APIs,
  handoff, impersonation and Learn account synchronization endpoints.
- Standard localized 501 responses for pending identity implementations, tested account,
  scope, role and tenant boundaries, and the R-01-15 `Me` bootstrap shape with profiles
  and features. Existing club password/refresh grants and public JWKS remain active.

- E0-T14: Five source-linked playbooks for entities, endpoints, schedulers, event
  consumers and task reports, with E0 examples and explicit boundaries for S15 jobs.

- E0-T12: OpenAPI 3.1 at `/api/v1/openapi.json` in local/test, context tags, bearer security,
  shared error responses, token/JWKS contracts and an endpoint changelog.
- Reproducible Testcontainers snapshot generation and CI regeneration/diff enforcement.
- Security-event retention now follows the 90-day catalog default, retains system overrides,
  and updates existing TTL indexes when retention changes.

- E0-T11: Configurable Bucket4j quotas for token, branding, public and account routes,
  standard rate-limit errors with Retry-After, and cached CORS for registered club and platform hosts.
- Production HSTS, CSP and referrer headers; global security events for failed logins,
  refresh reuse, rate limits and tenant mismatches with configurable TTL and no stored credentials.
- Private actuator listener on port 8081 with health, info and Prometheus; security integration
  tests, narrowly scoped generated-PEM scan exceptions, and club-schema packaging for Docker.

- E0-T10: Non-web CLI dispatcher with club apply/export and the local/test identity seed command;
  JSON Schema 2020-12 validation, per-section diffs, dry runs, and transactional idempotent applies.
- Cànic, minimal, and template club seeds, admin provisioning, host uniqueness, parameter history,
  catalog-only outbox events, audit summaries, and branding/parameter fixture regression tests.
- Organizer-approved defaults for all 14 previously unspecified parameters, including three-language
  signup texts, leave reasons, dog documents, and signup rate limits; synchronized catalog contract.

- E0-T09: Global accounts, tenant-scoped memberships, Learn bcrypt verification,
  argon2id password creation, SAS password/refresh grants and RSA JWT/JWKS.
- Protected bearer-token routes, host-scoped `/me`, hashed refresh rotation with
  family reuse revocation, and local/test-only account seeding with explicit passwords.
- Identity normalization, credential, tenant/role, JWT/key, refresh, and seed tests;
  local authentication documentation and the updated OpenAPI snapshot.

- E0-T08: UTF-8 ICU message source with all 241 catalog errors in Catalan,
  Spanish and English; account/club-aware response locales and scoped recipient locales.
- Club time-zone date/time, exact money and localized duration formatting, plus
  message parity, ICU plural/select, locale isolation and HTTP integration tests.
- Approved `IDEMPOTENCY_KEY_REUSED` conflicts with `DIFFERENT_REQUEST` / `IN_PROGRESS`
  reasons and localized messages; response replay preserves the original language.

- E0-T07: Reusable audit aspect, manual writer and tenant-scoped last-change query,
  append-only Mongo entries with startup indexes, persisted in the aggregate transaction.
- Detached annotated audit snapshots with nested diffs, IBAN/document masking and
  hidden secrets; rollback, tenant/platform isolation and audit-action coverage tests.
- E0-T07 Round 2: Audit insert failures roll back aggregate and outbox writes;
  audit storage, annotations and queries use S14's entityType, entityId and changes.path names.

- E0-T06: One public module enum with catalog-checked dependencies, self-service
  flags and MINIM/CANIC presets; dependency validation with missing/dependent details.
- Tenant-aware module guards for services and schedulers, plus controller/method
  interception before request body validation using the standard MODULE_DISABLED error.
- S02 module catalog, dependency and integration tests covering module toggles,
  tenant/role checks, cumulative annotations and unaffected endpoints.

- E0-T05: Club and scoped parameter persistence with startup indexes, the complete
  146-key parameter catalog and Markdown contract, typed validation, immutable
  cached club configuration, and outbox-driven cache invalidation.
- Tenant context/filter with JWT/verified-host resolution, local host override,
  request cleanup, and repository isolation for reads, inserts, replacements and
  deletes; public branding and PWA manifest with ETags and secret-free responses.
- ES/GENERIC country profiles, DNI/NIE and IBAN checks, E.164 normalization,
  attributed full GeoNames Spanish postal data, and S02 unit/integration tests.

- E0-T04: Shared Money arithmetic and ICU formatting, localized text fallback,
  all 240 catalog error codes, consistent API errors with request trace IDs,
  and injectable club-local clocks.
- Tenant/account-scoped Mongo idempotency with transactional response replay,
  conflict detection, and 24-hour retention; transactional outbox with consumer
  checkpoints, fenced claims, exponential retries, 90-day retention, and metrics.
- Error/event catalog contracts and unit/Mongo integration tests for shared
  primitives, authorization/isolation, rollback, concurrency, and retries.

- E0-T03: GitHub Actions build, Testcontainers and architecture checks, JaCoCo
  artifact upload, independent Gitleaks scanning, and a conditional OpenAPI diff hook.
- Weekly Maven and GitHub Actions Dependabot updates and documented `main`
  branch protection requiring one review and both CI checks.
- Corrected JaCoCo package matching so domain/application line and branch gates
  and API line gates are enforced, including nested packages; excluded wiring,
  application entry points, and generated code from coverage analysis.
- E0-T02: Local Docker Compose stack with a persistent MongoDB 7 replica set,
  PRIMARY readiness, and a multi-stage Java 21 API image running as a non-root user.
- Shared Testcontainers integration-test base, mutable test clock, JSON fixture
  loader, and Mongo transaction commit/rollback smoke tests executed by Maven Failsafe.
- Mongo transaction manager and UTC clock configuration; local Mongo connectivity
  and Docker/test instructions with documented environment defaults.
- E0-T01: Java 21 / Spring Boot 3.5 Maven skeleton with pinned dependencies,
  Maven wrapper, build metadata, coverage checks, and an optional mutation profile.
- All 15 bounded contexts and four layers, protected by ArchUnit architecture rules.
- Public `GET /api/v1/health`, endpoint security and tenant-independence tests,
  and the initial generated OpenAPI snapshot.
- Local/test/staging/prod configuration, environment template, editor and ignore
  conventions, and five-command getting-started instructions.

- 2026-11-08: Add an explicit public email delivery opt-in while preserving hosted storage, payment, SMS and push policy; validate it at startup and release preflight.

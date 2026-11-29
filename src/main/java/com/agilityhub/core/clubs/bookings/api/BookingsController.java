package com.agilityhub.core.clubs.bookings.api;

import com.agilityhub.core.clubs.bookings.application.*;
import com.agilityhub.core.clubs.bookings.domain.BookingState;
import com.agilityhub.core.shared.application.IdempotentOperation;
import com.agilityhub.core.shared.application.lists.ListEngine;
import com.agilityhub.core.shared.application.lists.SparseItems;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.agilityhub.core.platform.application.Module;
import com.agilityhub.core.platform.application.RequiresModule;
import com.agilityhub.core.shared.application.CurrentUser;
import com.agilityhub.core.shared.application.contract.AllowsImpersonation;
import com.agilityhub.core.shared.application.contract.ContractErrors;
import com.agilityhub.core.shared.application.contract.ListContract;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import static com.agilityhub.core.clubs.bookings.api.BookingContracts.*;
import static com.agilityhub.core.clubs.bookings.api.BookingRequests.*;
import static com.agilityhub.core.shared.application.contract.ApiContracts.ListPage;
import static com.agilityhub.core.shared.application.contract.ApiContracts.FilterValues;
import static com.agilityhub.core.shared.domain.ErrorCode.*;

/**
 * S08: class bookings, seat holds and waiting list. WP-08-B (E5-T02) serves holds, confirmation, detail, lists,
 * `.ics` and cancellation; WP-08-C (E5-T03) the waiting list (join, detail, leave, claim, class list); WP-08-D (E5-T06)
 * the aggregates `/me/home` (03) and `/me/bookable-classes` (04).
 */
@RestController
public class BookingsController {
    /**
     * S01 R-01-07 (E5-T27, ruling E41): the roles are a union, so the MEMBER role alone opens a member route, also next to ADMIN or
     * INSTRUCTOR; the impersonation token carries MEMBER only. A token without MEMBER gets 403.
     */
    static final String MEMBER = "hasRole('MEMBER')";
    private final BookingContractAccess access; private final BookingActors actors; private final SeatHoldService holds;
    private final BookingConfirmationService confirmations; private final BookingCancellationService cancellations; private final BookingQueryService queries;
    private final BookingViews views; private final BookingTransactions transactions; private final ListEngine lists; private final ObjectMapper mapper;
    private final WaitlistService waitlist; private final MemberHomeQuery home; private final BookableClassesQuery bookable;
    public BookingsController(BookingContractAccess access, BookingActors actors, SeatHoldService holds, BookingConfirmationService confirmations,
            BookingCancellationService cancellations, BookingQueryService queries, BookingViews views, BookingTransactions transactions,
            ListEngine lists, ObjectMapper mapper, WaitlistService waitlist, MemberHomeQuery home, BookableClassesQuery bookable) {
        this.access = access; this.actors = actors; this.holds = holds; this.confirmations = confirmations; this.cancellations = cancellations;
        this.queries = queries; this.views = views; this.transactions = transactions; this.lists = lists; this.mapper = mapper; this.waitlist = waitlist;
        this.home = home; this.bookable = bookable;
    }
    private <T> T view(Object value, Class<T> type) { return mapper.convertValue(value, type); }
    private static boolean instructorOnly() {
        var user = CurrentUser.current();
        return (user == null || user.impersonation() == null) && SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_INSTRUCTOR"));
    }

    private static String memberId(Jwt jwt) {
        var user = CurrentUser.current();
        return user != null && user.impersonation() != null ? user.impersonation().memberId() : jwt.getClaimAsString("memberId");
    }
    private static boolean staff() {
        var user = CurrentUser.current();
        return (user == null || user.impersonation() == null) && SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN") || authority.getAuthority().equals("ROLE_INSTRUCTOR"));
    }
    private static boolean adminOnly() {
        var user = CurrentUser.current();
        return (user == null || user.impersonation() == null) && SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }
    /** R-01-07 (ruling E41): a token with the MEMBER role whose member reaches the resource (own or family group) acts on it as a member. */
    private static boolean member() {
        return SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_MEMBER"));
    }

    @GetMapping("/api/v1/me/home")
    @PreAuthorize(MEMBER)
    @AllowsImpersonation
    @ContractErrors({VALIDATION_ERROR, DOG_NOT_ACCESSIBLE})
    @Operation(summary = "memberHome", description = "Roles: MEMBER (also the impersonation token). S08 screen 03. dogId absent = «Tots». Chips = own dogs plus the family group's (FAMILY_GROUP); limits = R-08-02 counters of W0/W1 summed over the filtered dogs; reservations = future rows (endsAt > now) of CLASS, CLASS_WAITLIST (WAITLIST), TRAINING (FREE_TRAINING) and ACTIVITY (ACTIVITIES) by startsAt; instructorName per R-08-20. Tenant comes from the JWT.",
            responses = @ApiResponse(responseCode = "200", description = "MeHome", useReturnTypeSchema = true))
    public MeHome memberHome(@RequestParam(required = false) String dogId, @AuthenticationPrincipal Jwt jwt) {
        access.tenant();
        return view(home.home(memberId(jwt), dogId), MeHome.class);
    }

    @GetMapping("/api/v1/me/bookable-classes")
    @PreAuthorize(MEMBER)
    @AllowsImpersonation
    @ContractErrors({VALIDATION_ERROR, DOG_NOT_ACCESSIBLE})
    @Operation(summary = "bookableClasses", description = "Roles: MEMBER (also the impersonation token). S08 screen 04, horizon until the end of W2; dogId absent = proposed dog (Member.lastDogForClass while accessible, else the first own dog); no accessible dog → 404 DOG_NOT_ACCESSIBLE. Classes the dog has booked or waits for are left out; row states per R-08-03, decided by the server. The class list and counters come from a 30 s base cache; the per-dog state is live, and so are the open FIFO offers of other dogs, whose seats freeSeats leaves out (R-08-14). SINGLE_CLASS off: no price. Tenant comes from the JWT.",
            responses = @ApiResponse(responseCode = "200", description = "BookableClasses", useReturnTypeSchema = true))
    public BookableClasses bookableClasses(@RequestParam(required = false) String dogId, @AuthenticationPrincipal Jwt jwt) {
        access.tenant();
        return view(bookable.bookable(memberId(jwt), dogId), BookableClasses.class);
    }

    @PostMapping("/api/v1/seat-holds")
    @PreAuthorize(MEMBER)
    @AllowsImpersonation
    @ResponseStatus(HttpStatus.CREATED)
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, DOG_NOT_ACCESSIBLE, MODULE_DISABLED, CLASS_FULL, CLASS_NOT_BOOKABLE, NOT_YET_OPEN, BOOKING_LIMIT_REACHED,
            BOOKING_BLOCKED, INACTIVITY_PERIOD, MEMBER_LEAVING, MEMBER_NOT_ACTIVE, LEVEL_NOT_ALLOWED, ALREADY_BOOKED, PACK_EMPTY, SEAT_TAKEN,
            WAITLIST_NOT_NOTIFIED, WAITLIST_OFFER_EXPIRED})
    @Operation(summary = "holdSeat", description = "Roles: MEMBER (also the impersonation token). R-08-07: one Mongo transaction serialised by seat_locks; re-entering refreshes the same hold; a live hold of the same dog by another account is never taken over (CLASS_FULL{heldOnly: true}, SEAT_TAKEN for a claim's hold), and in FIFO an open offer of another dog keeps its seat until confirmBy (R-08-14). waitlistEntryId requires WAITLIST. details: CLASS_FULL{heldOnly}, NOT_YET_OPEN{opensAt}, BOOKING_LIMIT_REACHED{unit, week, limit, current, swappable[], notSelectable[], nextBookableAt}, INACTIVITY_PERIOD{from, to}. Tenant comes from the JWT.",
            responses = @ApiResponse(responseCode = "201", description = "SeatHoldResponse", useReturnTypeSchema = true))
    public SeatHoldResponse holdSeat(@Valid @RequestBody SeatHoldRequest request, @AuthenticationPrincipal Jwt jwt) {
        access.tenant();
        access.waitlistModule(request.waitlistEntryId() != null);
        var held = holds.hold(actors.member(memberId(jwt)), request.classSessionId(), request.dogId(), request.waitlistEntryId());
        return view(views.hold(held), SeatHoldResponse.class);
    }

    @DeleteMapping("/api/v1/seat-holds/{id}")
    @PreAuthorize(MEMBER)
    @AllowsImpersonation
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @ContractErrors({VALIDATION_ERROR})
    @Operation(summary = "releaseSeat", description = "Roles: MEMBER owner of the hold (also the impersonation token). 204 also when the hold is already gone (expired or consumed). Tenant comes from the JWT.",
            responses = @ApiResponse(responseCode = "204", description = "void", content = @Content))
    public void releaseSeat(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
        access.tenant();
        holds.release(actors.member(memberId(jwt)), id);
    }

    @PostMapping("/api/v1/bookings")
    @PreAuthorize(MEMBER)
    @AllowsImpersonation
    @ResponseStatus(HttpStatus.CREATED)
    @ContractErrors({OVERRIDE_NOT_ALLOWED, VALIDATION_ERROR, NOT_FOUND, SEAT_HOLD_EXPIRED, SWAP_NOT_ALLOWED, CLASS_FULL, CLASS_NOT_BOOKABLE, NOT_YET_OPEN, BOOKING_LIMIT_REACHED,
            BOOKING_BLOCKED, INACTIVITY_PERIOD, MEMBER_LEAVING, MEMBER_NOT_ACTIVE, LEVEL_NOT_ALLOWED, ALREADY_BOOKED, DOG_ALREADY_BOOKED, PACK_EMPTY, SEAT_TAKEN, IDEMPOTENCY_KEY_REUSED, FORBIDDEN})
    @Operation(summary = "confirmBooking", description = "Roles: MEMBER (also the impersonation token: origin BACKOFFICE). COMM-03: notifyMember false (an ADMIN's impersonation token only, otherwise 403 FORBIDDEN) books without N-36 to the member, also for a swap's cancellation; recorded in BOOKING_CREATED_BY_CLUB details.notifyMember. R-08-08 confirmation (or R-08-09 atomic swap with swapBookingId). Idempotency-Key (R-08-08): one client UUID per request body. A retry of the same body reuses its key and returns the same response, a stored 409 or 422 included; a different body, such as another swapBookingId chosen after a failed attempt, takes a new key; the same key with another body → 409 IDEMPOTENCY_KEY_REUSED. PAY_TO_BOOK (SINGLE_CLASS) → PAYMENT_PENDING + checkoutUrl. BOOK-02: 422 DOG_ALREADY_BOOKED when the dog holds another live class booking (ACTIVE or PAYMENT_PENDING) whose class overlaps this one in time, or an ACTIVE free-training booking over it; the booking a swap cancels (swapBookingId) does not count; back-to-back classes do not overlap. Tenant comes from the JWT.",
            responses = @ApiResponse(responseCode = "201", description = "Booking", useReturnTypeSchema = true))
    public Booking confirmBooking(@Valid @RequestBody BookingRequest request,
            @io.swagger.v3.oas.annotations.Parameter(description = "One client UUID per request body (R-08-08): reused by a retry of the same body, new for a different body")
            @RequestHeader("Idempotency-Key") @Schema(format = "uuid") java.util.UUID idempotencyKey, @AuthenticationPrincipal Jwt jwt) {
        access.tenant();
        var actor = actors.member(memberId(jwt)).notifying(request.notifyMember());
        return confirmed(confirmations.classes(request.seatHoldId(), request.swapBookingId()),
                () -> confirmations.confirm(actor, request.seatHoldId(), request.swapBookingId(), Boolean.TRUE.equals(request.overrideWeeklyLimit())));
    }
    /**
     * Confirmation and claim: the booking and the idempotent 201 commit together; a PAY_TO_BOOK booking (R-08-18)
     * commits first, then its provider checkout opens outside the retried transaction, its `checkoutUrl` is kept on
     * the booking, and the 201 carrying it is stored in a second, short transaction. A checkout that cannot be opened
     * releases the idempotency key, whatever the status of the failure.
     */
    private Booking confirmed(java.util.Collection<String> classes, java.util.function.Supplier<BookingConfirmationService.Confirmed> work) {
        var committed = transactions.write(classes, () -> {
            IdempotentOperation.lock();
            var confirmed = work.get();
            return confirmed.checkout() == null ? new Committed(stored(confirmed), null) : new Committed(null, confirmed);
        });
        if (committed.pendingCheckout() == null) { return committed.response(); }
        BookingConfirmationService.Confirmed opened;
        try { opened = confirmations.openCheckout(committed.pendingCheckout()); }
        catch (RuntimeException failure) {
            // E5-T10: the booking is already cancelled (or settled by the consumer); no outcome of this key is ever replayed.
            IdempotentOperation.release();
            throw failure;
        }
        return transactions.write(java.util.List.of(), () -> { IdempotentOperation.lock(); return stored(opened); });
    }
    private record Committed(Booking response, BookingConfirmationService.Confirmed pendingCheckout) { }
    private Booking stored(BookingConfirmationService.Confirmed confirmed) {
        var result = view(views.booking(confirmed.booking(), false, confirmed.checkoutUrl()), Booking.class);
        try { IdempotentOperation.complete(201, mapper.writeValueAsBytes(result)); }
        catch (com.fasterxml.jackson.core.JsonProcessingException invalid) { throw new IllegalStateException(invalid); }
        return result;
    }

    @GetMapping("/api/v1/me/bookings")
    @PreAuthorize(MEMBER)
    @AllowsImpersonation
    @ContractErrors({VALIDATION_ERROR, DOG_NOT_ACCESSIBLE})
    @Operation(summary = "memberBookings", description = "Roles: MEMBER (also the impersonation token). Own and family-group bookings for 03/07; the history is /me/history (S10). Tenant comes from the JWT.",
            responses = @ApiResponse(responseCode = "200", description = "MemberBookings", useReturnTypeSchema = true))
    public MemberBookings memberBookings(@RequestParam(required = false) String dogId, @RequestParam(required = false) BookingState state,
            @RequestParam(required = false) LocalDate from, @RequestParam(required = false) LocalDate to, @AuthenticationPrincipal Jwt jwt) {
        access.tenant();
        return new MemberBookings(queries.mine(memberId(jwt), dogId, state, from, to).stream().map(b -> view(b, Booking.class)).toList());
    }

    @GetMapping("/api/v1/bookings/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR','MEMBER')")
    @AllowsImpersonation
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND})
    @Operation(summary = "booking", description = "Roles: MEMBER (own or family group, also the impersonation token), INSTRUCTOR, ADMIN. Detail 07 with cancellation{at, byDisplayName, byRole, late, minutesBefore, message} and displayState. Tenant comes from the JWT.",
            responses = @ApiResponse(responseCode = "200", description = "Booking", useReturnTypeSchema = true))
    public Booking booking(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
        access.tenant();
        return view(queries.detail(id, memberId(jwt), staff()), Booking.class);
    }

    @GetMapping("/api/v1/bookings/{id}/calendar.ics")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND})
    @Operation(summary = "bookingCalendar", description = "Roles: anyone holding the signed token of calendarLinks.ics (no JWT; the club comes from the host). Token valid until classEndsAt; any mismatch is 404. RFC 5545: stable UID, STATUS CONFIRMED (TENTATIVE while PAYMENT_PENDING, CANCELLED once the booking or its class is cancelled), a SEQUENCE that only grows, DTSTAMP = when it is served.",
            responses = @ApiResponse(responseCode = "200", description = "iCalendar file", content = @Content(mediaType = "text/calendar", schema = @Schema(type = "string"))))
    public String bookingCalendar(@PathVariable String id, @RequestParam(required = false) String token,
            @io.swagger.v3.oas.annotations.Parameter(hidden = true) jakarta.servlet.http.HttpServletResponse response) {
        access.tenant();
        var body = queries.calendar(id, token);
        response.setContentType("text/calendar;charset=UTF-8"); response.setHeader("Content-Disposition", "attachment; filename=\"booking.ics\"");
        return body;
    }

    @PostMapping("/api/v1/bookings/{id}/cancellation")
    @PreAuthorize("(hasRole('INSTRUCTOR') and principal.claims['imp'] != true) or (" + MEMBER + ")")
    @AllowsImpersonation
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, BOOKING_NOT_CANCELLABLE, FORBIDDEN})
    @Operation(summary = "cancelBooking", description = "Roles: MEMBER (own or family group, also the impersonation token), INSTRUCTOR when bookings.instructorLastMinuteNotice (origin INSTRUCTOR, otherwise 403). COMM-03: notifyMember false (an ADMIN's impersonation token only, otherwise 403 FORBIDDEN) cancels without N-36 to the member; recorded in BOOKING_CANCELLED_BY_CLUB details.notifyMember. ADMIN without impersonation and without MEMBER → 403. An account with MEMBER and INSTRUCTOR cancels its own (or its family group's) booking as a member (origin APP, cancelReason MEMBER; R-08-19) and another member's as an instructor (origin INSTRUCTOR) (R-01-07). R-08-10: late = now > classStartsAt - bookings.lateCancelThresholdMinutes. Tenant comes from the JWT.",
            responses = @ApiResponse(responseCode = "200", description = "Booking", useReturnTypeSchema = true))
    public Booking cancelBooking(@PathVariable String id, @Valid @RequestBody(required = false) BookingCancellationRequest request, @AuthenticationPrincipal Jwt jwt) {
        access.tenant();
        boolean instructor = instructorOnly() && !(member() && queries.reachable(id, memberId(jwt)));
        queries.visible(id, memberId(jwt), instructor);
        var actor = (instructor ? actors.instructor() : actors.member(memberId(jwt))).notifying(request == null ? null : request.notifyMember());
        var cancelled = cancellations.cancel(id, actor, request == null ? null : request.message());
        return view(views.booking(cancelled, instructor, null), Booking.class);
    }

    @GetMapping("/api/v1/bookings")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @ListContract(filterable = {"id", "state", "dogId", "memberId", "classSessionId", "bookingWeekKey", "origin", "classStartsAt", "dogName", "levelId", "weekday", "startMinute"}, sortable = {"classStartsAt", "bookedAt"},
            columns = {"classStartsAt*", "dogName*", "memberName*", "state*", "origin*", "bookedAt", "bookingWeekKey", "late"}, paged = true, searchable = false,
            exportable = false,
            fields = {"id", "state", "origin", "classSessionId", "classStartsAt", "bookingWeekKey", "dogId", "dogName", "memberId", "memberName", "bookedAt", "cancelledAt", "late",
                    "classDescription", "ringId", "ringName", "ringColor", "levelNames"})
    @ContractErrors({VALIDATION_ERROR, INVALID_FILTER, IMPERSONATION_DENIED})
    @Operation(summary = "bookings", description = "Roles: ADMIN, INSTRUCTOR (MEMBER → 403; impersonation → IMPERSONATION_DENIED). Universal list (CONVENCIONS_API §4) for D10/D12: each row carries its class's display description in the reader's language, its levels, ring and ring colour. Filter by dogName, class levelId, ISO weekday (1–7) and startMinute (minutes since midnight in the club time zone). Without fields every item property is sent; with fields an item has id and the requested keys only. The list has no free-text search, so it declares no q, and a non-blank q is INVALID_FILTER (CONVENCIONS_API §4, E75). Tenant comes from the JWT.",
            responses = @ApiResponse(responseCode = "200", description = "ListPage<BookingListItem>", useReturnTypeSchema = true))
    public ListPage<BookingListItem> bookings(@io.swagger.v3.oas.annotations.Parameter(hidden = true) @RequestParam org.springframework.util.MultiValueMap<String, String> params) {
        access.tenant();
        var page = queries.list(lists, params);
        // E5-T22: the rows are rebuilt whole from the page's bookings; `fields` then leaves out the keys that were not requested.
        return SparseItems.apply(mapper, new ListPage<>(page.items().stream().map(item -> view(item, BookingListItem.class)).toList(), page.page(), page.size(),
                page.totalItems(), page.totalPages(), page.appliedFilters()), params, "id");
    }

    @GetMapping("/api/v1/bookings/filter-values")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    // CONVENCIONS_API §4 (E5-T24): filter-values takes no `fields`.
    @ListContract(filterable = {"id", "state", "dogId", "memberId", "classSessionId", "bookingWeekKey", "origin", "classStartsAt", "dogName", "levelId", "weekday", "startMinute"}, sortable = {}, columns = {},
            paged = false, exportable = false, acceptsFields = false)
    @ContractErrors({VALIDATION_ERROR, INVALID_FILTER, IMPERSONATION_DENIED})
    @Operation(summary = "bookingFilterValues", description = "Roles: ADMIN, INSTRUCTOR (MEMBER → 403; impersonation → IMPERSONATION_DENIED). CONVENCIONS_API §4 for D10/D12's universal filter: the top 50 values of field (one of GET /bookings' x-filterable fields; any other is INVALID_FILTER), each with its count over the whole set that filter selects, never one page; the filters on field itself are left out. Labels: the dog's name, the member's name, the class's start and description; any other field its value. The list has no free-text search: no q is declared, and a non-blank one is INVALID_FILTER. Tenant comes from the JWT.",
            responses = @ApiResponse(responseCode = "200", description = "FilterValues", useReturnTypeSchema = true))
    public FilterValues bookingFilterValues(@RequestParam String field,
            @io.swagger.v3.oas.annotations.Parameter(description = "The list's filters (field:op:value, repeated); only x-filterable fields") @RequestParam(required = false) java.util.List<String> filter,
            @io.swagger.v3.oas.annotations.Parameter(hidden = true) @RequestParam org.springframework.util.MultiValueMap<String, String> params) {
        access.tenant();
        return queries.filterValues(lists, field, params);
    }

    @PostMapping("/api/v1/waitlist-entries")
    @PreAuthorize(MEMBER)
    @AllowsImpersonation
    @RequiresModule(Module.WAITLIST)
    @ResponseStatus(HttpStatus.CREATED)
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, DOG_NOT_ACCESSIBLE, MODULE_DISABLED, CLASS_NOT_FULL, ALREADY_BOOKED, ALREADY_ON_WAITLIST, WAITLIST_LIMIT,
            BOOKING_LIMIT_REACHED, BOOKING_BLOCKED, INACTIVITY_PERIOD, MEMBER_LEAVING, PACK_EMPTY, LEVEL_NOT_ALLOWED, MEMBER_NOT_ACTIVE, IDEMPOTENCY_KEY_REUSED})
    @Operation(summary = "joinWaitlist", description = "Roles: MEMBER (also the impersonation token). R-08-12: the class must be full by bookings alone, in FIFO counting the open offers of other dogs (R-08-14) (CLASS_NOT_FULL otherwise), the booking eligibility chain runs, then waitlist.maxPerClass, waitlist.maxPerDogPerWeek / maxPerDogPerWeekIfAttended (details WAITLIST_LIMIT{scope: CLASS|DOG_WEEK}) and the seat must be acceptable (BOOKING_LIMIT_REACHED). Requires WAITLIST. Joins of one class are serialised by its seat lock, so a dog is never twice on the list (ALREADY_ON_WAITLIST). An optional Idempotency-Key replays the same 201 to a retry whose answer was lost (CONVENCIONS_API §7). Tenant comes from the JWT.",
            responses = @ApiResponse(responseCode = "201", description = "WaitlistEntry", useReturnTypeSchema = true))
    public WaitlistEntry joinWaitlist(@Valid @RequestBody WaitlistEntryRequest request,
            @RequestHeader(value = "Idempotency-Key", required = false) @Schema(format = "uuid") java.util.UUID idempotencyKey, @AuthenticationPrincipal Jwt jwt) {
        access.tenant();
        var entry = waitlist.join(actors.member(memberId(jwt)), request.classSessionId(), request.dogId());
        return view(views.waitlistEntry(entry, false), WaitlistEntry.class);
    }

    @GetMapping("/api/v1/waitlist-entries/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR','MEMBER')")
    @AllowsImpersonation
    @RequiresModule(Module.WAITLIST)
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, MODULE_DISABLED})
    @Operation(summary = "waitlistEntry", description = "Roles: MEMBER (own or family group, also the impersonation token), INSTRUCTOR, ADMIN. Screen 07 «/espera/:id»: class card, position (FIFO only; null with waitlist.mode = ALL_AT_ONCE), confirmBy (FIFO only), state. Requires WAITLIST. Tenant comes from the JWT.",
            responses = @ApiResponse(responseCode = "200", description = "WaitlistEntry", useReturnTypeSchema = true))
    public WaitlistEntry waitlistEntry(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
        access.tenant();
        boolean staff = staff();
        return view(views.waitlistEntry(waitlist.visible(id, memberId(jwt), staff), staff), WaitlistEntry.class);
    }

    @PostMapping("/api/v1/waitlist-entries/{id}/cancellation")
    @PreAuthorize("(hasRole('ADMIN') and principal.claims['imp'] != true) or (" + MEMBER + ")")
    @AllowsImpersonation
    @RequiresModule(Module.WAITLIST)
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, MODULE_DISABLED, WAITLIST_ENTRY_NOT_LIVE})
    @Operation(summary = "leaveWaitlist", description = "Roles: MEMBER (own or family group, also the impersonation token), ADMIN (D4/D12). R-08-16: ACTIVE or NOTIFIED only (WAITLIST_ENTRY_NOT_LIVE otherwise) → CANCELLED with cancelReason MEMBER, or ADMIN when an administrator acts (directly or impersonating); WaitlistLeft. An account with MEMBER and a staff role leaves its own (or its family group's) entry as a member (R-01-07). Requires WAITLIST. Tenant comes from the JWT.",
            responses = @ApiResponse(responseCode = "200", description = "WaitlistEntry", useReturnTypeSchema = true))
    public WaitlistEntry leaveWaitlist(@PathVariable String id, @AuthenticationPrincipal Jwt jwt) {
        access.tenant();
        boolean admin = adminOnly() && !(member() && waitlist.reachable(id, memberId(jwt)));
        waitlist.visible(id, memberId(jwt), admin);
        var left = waitlist.leave(admin ? actors.admin() : actors.member(memberId(jwt)), id);
        return view(views.waitlistEntry(left, staff()), WaitlistEntry.class);
    }

    @PostMapping("/api/v1/waitlist-entries/{id}/claim")
    @PreAuthorize(MEMBER)
    @AllowsImpersonation
    @RequiresModule(Module.WAITLIST)
    @ResponseStatus(HttpStatus.CREATED)
    @ContractErrors({OVERRIDE_NOT_ALLOWED, VALIDATION_ERROR, NOT_FOUND, MODULE_DISABLED, SEAT_TAKEN, SEAT_HOLD_EXPIRED, WAITLIST_NOT_NOTIFIED, WAITLIST_OFFER_EXPIRED,
            BOOKING_LIMIT_REACHED, INACTIVITY_PERIOD, MEMBER_LEAVING, SWAP_NOT_ALLOWED, DOG_ALREADY_BOOKED, IDEMPOTENCY_KEY_REUSED, FORBIDDEN})
    @Operation(summary = "claimSeat", description = "Roles: MEMBER (own or family group, also the impersonation token). COMM-03: notifyMember as POST /bookings. R-08-15: the entry must be NOTIFIED (FIFO: confirmBy > now) and the seat hold taken with its waitlistEntryId; then the same transaction as R-08-08 (checks, swap with swapBookingId, BR-01) plus entry → CONSOLIDATED and WaitlistConsolidated; in ALL_AT_ONCE the last seat sends the other NOTIFIED entries back to ACTIVE. Waiting-list limits do not apply. BOOK-02: 422 DOG_ALREADY_BOOKED as POST /bookings (the dog's overlapping class or training booking; a swapped one does not count). Idempotency-Key: as R-08-08's, one UUID per request body (a swap included); a repeated key returns the same response, also a 409/422 (INC-42). Requires WAITLIST. Tenant comes from the JWT.",
            responses = @ApiResponse(responseCode = "201", description = "Booking", useReturnTypeSchema = true))
    public Booking claimSeat(@PathVariable String id, @Valid @RequestBody ClaimRequest request,
            @RequestHeader("Idempotency-Key") @Schema(format = "uuid") java.util.UUID idempotencyKey, @AuthenticationPrincipal Jwt jwt) {
        access.tenant();
        waitlist.visible(id, memberId(jwt), false);
        var actor = actors.member(memberId(jwt)).notifying(request.notifyMember());
        return confirmed(waitlist.classes(id, request.swapBookingId()), () -> waitlist.claim(actor, id, request.seatHoldId(), request.swapBookingId(), Boolean.TRUE.equals(request.overrideWeeklyLimit())));
    }

    @GetMapping("/api/v1/class-sessions/{id}/bookings")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, IMPERSONATION_DENIED})
    @Operation(summary = "classBookings", description = "Roles: INSTRUCTOR, ADMIN (impersonation → IMPERSONATION_DENIED). Read for 21/D4/D12: every booking of the class, any state. Tenant comes from the JWT.",
            responses = @ApiResponse(responseCode = "200", description = "ClassBookings", useReturnTypeSchema = true))
    public ClassBookings classBookings(@PathVariable String id) {
        access.tenant();
        access.classSession(id);
        return new ClassBookings(queries.forClass(id).stream().map(item -> view(item, ClassBookingItem.class)).toList());
    }

    @GetMapping("/api/v1/class-sessions/{id}/waitlist-entries")
    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @RequiresModule(Module.WAITLIST)
    @ContractErrors({VALIDATION_ERROR, NOT_FOUND, MODULE_DISABLED, IMPERSONATION_DENIED})
    @Operation(summary = "classWaitlist", description = "Roles: INSTRUCTOR, ADMIN (impersonation → IMPERSONATION_DENIED). Read for 21/D4/D12 and the S06 cancellation preview: every entry of the class, any state, in position order. Requires WAITLIST. Tenant comes from the JWT.",
            responses = @ApiResponse(responseCode = "200", description = "ClassWaitlist", useReturnTypeSchema = true))
    public ClassWaitlist classWaitlist(@PathVariable String id) {
        access.tenant();
        access.classSession(id);
        return new ClassWaitlist(views.waitlistEntries(waitlist.forClass(id), true).stream().map(e -> view(e, WaitlistEntry.class)).toList());
    }
}

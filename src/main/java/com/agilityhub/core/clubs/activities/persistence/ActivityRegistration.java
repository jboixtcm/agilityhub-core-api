package com.agilityhub.core.clubs.activities.persistence;

import com.agilityhub.core.shared.domain.TenantEntity;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.*;
import java.util.List;
import com.agilityhub.core.clubs.activities.domain.*;

@Document("activity_registrations")
public record ActivityRegistration(@Id String id, String clubId,
        String activityId, String memberId, @com.agilityhub.core.shared.domain.audit.AuditField String dogId, String dogName, @com.agilityhub.core.shared.domain.audit.AuditField RegistrationState state, @com.agilityhub.core.shared.domain.audit.AuditField RegistrationOrigin origin, Instant registeredAt,
        @com.agilityhub.core.shared.domain.audit.AuditField RegisteredBy registeredBy, Integer position, Instant promotedAt, Instant cancelledAt, @com.agilityhub.core.shared.domain.audit.AuditField CancelledBy cancelledBy,
        @com.agilityhub.core.shared.domain.audit.AuditField RegistrationCancelReason cancelReason, Instant activityStartsAt, String upfrontPaymentId,
        @Version Long version, Instant createdAt, String createdByAccountId, Instant updatedAt, String updatedByAccountId) implements TenantEntity {
    /** An unassigned registration created by an earlier client can be assigned without taking another place. */
    public ActivityRegistration assignDog(String selectedId, String selectedName, Instant now, String actor) {
        return new ActivityRegistration(id, clubId, activityId, memberId, selectedId, selectedName, state, origin, registeredAt,
                registeredBy, position, promotedAt, cancelledAt, cancelledBy, cancelReason, activityStartsAt, upfrontPaymentId,
                version + 1, createdAt, createdByAccountId, now, actor);
    }
    public boolean matchesDog(String selectedId) { return dogId == null || selectedId == null || dogId.equals(selectedId); }
    public record RegisteredBy(String accountId, String impersonatedMemberId, String displayName) { }
    public record CancelledBy(String accountId, CancelledByRole role) { }
    public enum CancelledByRole { MEMBER, ADMIN, SYSTEM }
}

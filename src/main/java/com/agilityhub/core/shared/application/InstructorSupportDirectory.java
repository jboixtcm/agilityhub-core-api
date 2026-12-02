package com.agilityhub.core.shared.application;

import java.util.Optional;

/** Active club support assignment for the signed-in member's own account. */
public interface InstructorSupportDirectory {
    record Profile(String id, String shortName) { }
    Optional<Profile> supportProfile(String memberId, String accountId);
}

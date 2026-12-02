package com.agilityhub.core.shared.application;

/** Checks the member, class assignment and pupil in the current tenant on every support operation. */
public interface ClassSupportRoster {
    InstructorSupportDirectory.Profile requireStudent(String memberId, String accountId, String classId, String dogId);
}

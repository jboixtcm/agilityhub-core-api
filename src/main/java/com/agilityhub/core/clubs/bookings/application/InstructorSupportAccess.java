package com.agilityhub.core.clubs.bookings.application;

import com.agilityhub.core.clubs.scheduling.application.InstructorScheduleAccess;
import com.agilityhub.core.shared.application.ClassSupportRoster;
import com.agilityhub.core.shared.application.CurrentUser;
import com.agilityhub.core.shared.application.InstructorSupportDirectory;
import com.agilityhub.core.shared.domain.ApiException;
import com.agilityhub.core.shared.domain.ErrorCode;
import org.springframework.stereotype.Service;

@Service
public class InstructorSupportAccess implements ClassSupportRoster {
    private final InstructorSupportDirectory directory;
    private final InstructorScheduleAccess schedule;
    private final AttendanceSheetQuery sheets;

    public InstructorSupportAccess(InstructorSupportDirectory directory, InstructorScheduleAccess schedule, AttendanceSheetQuery sheets) {
        this.directory = directory;
        this.schedule = schedule;
        this.sheets = sheets;
    }

    public InstructorSupportDirectory.Profile profile(String memberId, String accountId) {
        var user = CurrentUser.current();
        if (user == null || user.impersonation() != null || user.support() != null || !accountId.equals(user.accountId())) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
        return directory.supportProfile(memberId, accountId).orElseThrow(() -> new ApiException(ErrorCode.FORBIDDEN));
    }

    public AttendanceCaller classCaller(String memberId, String accountId, String classId) {
        var profile = profile(memberId, accountId);
        schedule.find(classId).filter(c -> !c.draft() && c.instructorIds().contains(profile.id()))
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
        return new AttendanceCaller(accountId, profile.shortName(), false, profile.id());
    }

    @Override public InstructorSupportDirectory.Profile requireStudent(String memberId, String accountId, String classId, String dogId) {
        var caller = classCaller(memberId, accountId, classId);
        if (sheets.rows(classId).stream().noneMatch(r -> dogId.equals(r.booking().dogId()))) { throw new ApiException(ErrorCode.NOT_FOUND); }
        return new InstructorSupportDirectory.Profile(caller.instructorId(), caller.displayName());
    }
}

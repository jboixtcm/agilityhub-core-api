package com.agilityhub.core.clubs.activities.application;

import com.agilityhub.core.clubs.activities.domain.ActivityType;
import com.agilityhub.core.clubs.activities.domain.RegistrationState;
import com.agilityhub.core.clubs.activities.persistence.ActivityRepository;
import com.agilityhub.core.clubs.activities.persistence.ActivityRegistrationRepository;
import com.agilityhub.core.clubs.census.application.ActivityMemberAccess.Participant;
import com.agilityhub.core.shared.application.LocaleContext;
import com.agilityhub.core.shared.domain.ApiException;
import com.agilityhub.core.shared.domain.ErrorCode;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.stream.Collectors;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

@Service
public class LeagueScoreSheet {
    private final ActivityRepository activities;
    private final ActivityRegistrationRepository registrations;
    private final ActivityContext context;

    public LeagueScoreSheet(ActivityRepository activities, ActivityRegistrationRepository registrations, ActivityContext context) {
        this.activities = activities;
        this.registrations = registrations;
        this.context = context;
    }

    public byte[] workbook(String activityId) {
        context.require();
        if (context.impersonated()) { throw new ApiException(ErrorCode.IMPERSONATION_DENIED); }
        var activity = activities.require(activityId);
        if (activity.type() != ActivityType.SOCIAL_LEAGUE) { throw new ApiException(ErrorCode.INVALID_STATE); }
        var locale = LocaleContext.current();
        var participants = registrations.forActivity(activityId).stream().filter(r -> r.state() == RegistrationState.ACTIVE)
                .map(r -> new Participant(r.memberId(), r.dogId(), r.dogName())).toList();
        var entries = context.members.leagueEntries(participants);
        var catalog = context.catalogs.snapshot().levels();
        var levelNames = new java.util.HashMap<String, String>();
        catalog.forEach(level -> levelNames.put(level.id(), level.name().resolve(locale).value()));
        var levels = catalog.stream().filter(level -> activity.levelIds() != null && activity.levelIds().contains(level.id()))
                .map(level -> level.name().resolve(locale).value()).collect(Collectors.joining(", "));
        try (var book = new XSSFWorkbook(); var out = new ByteArrayOutputStream()) {
            var sheet = book.createSheet(context.messages.getMessage("league.sheet", null, locale));
            var heading = book.createCellStyle();
            var bold = book.createFont();
            bold.setBold(true);
            heading.setFont(bold);
            var title = sheet.createRow(0).createCell(0);
            title.setCellValue(activity.title().resolve(locale).value());
            title.setCellStyle(heading);
            sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 8));
            var details = sheet.createRow(1);
            details.createCell(0).setCellValue(java.time.format.DateTimeFormatter.ofLocalizedDate(java.time.format.FormatStyle.MEDIUM).withLocale(locale).format(activity.date()));
            details.createCell(1).setCellValue(levels);
            details.createCell(2).setCellValue("TRS");
            details.createCell(4).setCellValue("TRM");
            var columns = List.of("dog","handler","level","faults","refusals","time","penalty","place","points");
            var header = sheet.createRow(3);
            for (int col = 0; col < columns.size(); col++) {
                var cell = header.createCell(col);
                cell.setCellStyle(heading);
                cell.setCellValue(context.messages.getMessage("league." + columns.get(col), null, locale));
                sheet.setColumnWidth(col, 256 * (col < 2 ? 24 : 11));
            }
            var ruled = book.createCellStyle();
            ruled.setBorderBottom(BorderStyle.THIN);
            ruled.setBorderRight(BorderStyle.THIN);
            for (int index = 0; index < entries.size() + 5; index++) {
                var row = sheet.createRow(index + 4);
                row.setHeightInPoints(22);
                for (int col = 0; col < columns.size(); col++) { row.createCell(col).setCellStyle(ruled); }
                if (index < entries.size()) {
                    var entry = entries.get(index);
                    row.getCell(0).setCellValue(entry.dog() == null ? context.messages.getMessage("league.unassigned", null, locale) : entry.dog());
                    row.getCell(1).setCellValue(entry.handler());
                    row.getCell(2).setCellValue(levelNames.getOrDefault(entry.levelId(), ""));
                }
            }
            sheet.createFreezePane(0, 4);
            sheet.setRepeatingRows(new CellRangeAddress(0, 3, -1, -1));
            sheet.getPrintSetup().setLandscape(true);
            sheet.setFitToPage(true);
            sheet.getPrintSetup().setFitWidth((short)1);
            sheet.getPrintSetup().setFitHeight((short)0);
            book.write(out);
            return out.toByteArray();
        } catch (IOException error) { throw new UncheckedIOException(error); }
    }
}

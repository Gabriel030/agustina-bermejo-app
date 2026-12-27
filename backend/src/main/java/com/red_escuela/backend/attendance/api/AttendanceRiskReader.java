package com.red_escuela.backend.attendance.api;

import com.red_escuela.backend.attendance.repository.AttendanceRiskCounts;
import com.red_escuela.backend.attendance.repository.AttendanceRiskRepository;
import com.red_escuela.backend.attendance.repository.AttendanceRiskRow;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.persistence.LikePatterns;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
@Transactional(readOnly = true)
public class AttendanceRiskReader {

    public static final int MAX_PAGE_SIZE = 100;

    private final AttendanceRiskRepository attendanceRiskRepository;
    private final AttendanceStandingReader attendanceStandingReader;
    private final AttendanceRiskThresholdReader thresholdReader;

    public AttendanceRiskReader(AttendanceRiskRepository attendanceRiskRepository,
                                AttendanceStandingReader attendanceStandingReader,
                                AttendanceRiskThresholdReader thresholdReader) {
        this.attendanceRiskRepository = attendanceRiskRepository;
        this.attendanceStandingReader = attendanceStandingReader;
        this.thresholdReader = thresholdReader;
    }

    public AttendanceRiskPageView readProgramEnrollmentRiskPage(AttendanceRiskScope scope, int page, int size) {
        return readProgramEnrollmentRiskPage(scope, null, null, false, page, size);
    }

    public AttendanceRiskPageView readProgramEnrollmentRiskPage(AttendanceRiskScope scope, String query, AttendanceRiskSort sort,
                                                                boolean descending, int page, int size) {
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Percentage nearLimitShare = thresholdReader.nearLimitShare();
        List<AttendanceRiskRow> rows = attendanceRiskRepository.findRiskPage(absenceStatuses(), enrollmentStatuses(),
                nearLimitShare.fraction(), scope.programId(), scope.termId(), scope.statusName(), scope.unrestricted(),
                scope.subjectSectionIdsForQuery(), scope.programCohortIdsForQuery(), patternOf(query),
                sort == null ? null : sort.name(), descending, boundedSize, (long) boundedPage * boundedSize);
        if (rows.isEmpty()) {
            long total = boundedPage == 0 ? 0 : countProgramEnrollmentRisks(scope).total();
            return new AttendanceRiskPageView(List.of(), total);
        }
        Map<Long, AttendanceStanding> standings = attendanceStandingReader.readProgramEnrollmentStandings(
                rows.stream().map(AttendanceRiskRow::getEnrollmentId).toList());
        List<AttendanceRiskRowView> views = rows.stream()
                .map(row -> toView(row, standings.get(row.getEnrollmentId()), nearLimitShare))
                .toList();
        return new AttendanceRiskPageView(views, rows.get(0).getTotalCount());
    }

    public AttendanceRiskCountView countProgramEnrollmentRisks(AttendanceRiskScope scope) {
        Percentage nearLimitShare = thresholdReader.nearLimitShare();
        AttendanceRiskCounts counts = attendanceRiskRepository.countRisk(absenceStatuses(), enrollmentStatuses(),
                nearLimitShare.fraction(), scope.programId(), scope.termId(), scope.statusName(),
                scope.unrestricted(), scope.subjectSectionIdsForQuery(), scope.programCohortIdsForQuery());
        return new AttendanceRiskCountView(orZero(counts.getNearLimit()), orZero(counts.getFree()));
    }

    private static String patternOf(String query) {
        if (query == null || query.isBlank()) {
            return null;
        }
        return LikePatterns.contains(query.trim().toLowerCase(Locale.ROOT));
    }

    private AttendanceRiskRowView toView(AttendanceRiskRow row, AttendanceStanding standing, Percentage nearLimitShare) {
        return new AttendanceRiskRowView(row.getEnrollmentId(), row.getStudentId(), row.getFirstName(), row.getLastName(),
                row.getDocumentNumber(), row.getProgramId(), row.getProgramName(), row.getSubjectName(), row.getSectionName(),
                StudentAttendanceRiskPolicy.classify(standing, nearLimitShare), standing, row.getLastClassDate());
    }

    private Collection<String> absenceStatuses() {
        return attendanceStandingReader.countableAbsenceStatusNames();
    }

    private Collection<String> enrollmentStatuses() {
        return EnrollmentStatus.attending().stream().map(Enum::name).toList();
    }

    private long orZero(Long value) {
        return value == null ? 0L : value;
    }
}

package com.red_escuela.backend.attendance.api;

import com.red_escuela.backend.academicstructure.api.AttendanceRegimeFinder;
import com.red_escuela.backend.attendance.entity.AttendanceStatus;
import com.red_escuela.backend.attendance.entity.ClassSession;
import com.red_escuela.backend.attendance.policy.ClassHourWeightPolicy;
import com.red_escuela.backend.attendance.policy.HourlyAttendanceTotals;
import com.red_escuela.backend.attendance.repository.AttendanceDayRow;
import com.red_escuela.backend.attendance.repository.AttendanceReinstatementRepository;
import com.red_escuela.backend.attendance.repository.ClassSessionRepository;
import com.red_escuela.backend.attendance.repository.AttendanceRepository;
import com.red_escuela.backend.attendance.repository.EnrollmentAttendanceCounts;
import com.red_escuela.backend.enrollment.api.SectionEnrollmentFinder;
import com.red_escuela.backend.enrollment.entity.CourseSubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.shared.domain.Percentage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

@Component
@Transactional(readOnly = true)
public class AttendanceStandingReader {

    private final AttendanceRepository attendanceRepository;
    private final SectionEnrollmentFinder sectionEnrollmentFinder;
    private final AttendanceRegimeFinder attendanceRegimeFinder;
    private final ClassSessionRepository classSessionRepository;
    private final AttendanceReinstatementRepository reinstatementRepository;
    private final ClassHourWeightPolicy weightPolicy = new ClassHourWeightPolicy();

    public AttendanceStandingReader(AttendanceRepository attendanceRepository,
                                    SectionEnrollmentFinder sectionEnrollmentFinder) {
        this(attendanceRepository, sectionEnrollmentFinder, null, null, null);
    }

    @Autowired
    public AttendanceStandingReader(AttendanceRepository attendanceRepository,
                                    SectionEnrollmentFinder sectionEnrollmentFinder,
                                    AttendanceRegimeFinder attendanceRegimeFinder,
                                    ClassSessionRepository classSessionRepository,
                                    AttendanceReinstatementRepository reinstatementRepository) {
        this.attendanceRepository = attendanceRepository;
        this.sectionEnrollmentFinder = sectionEnrollmentFinder;
        this.attendanceRegimeFinder = attendanceRegimeFinder;
        this.classSessionRepository = classSessionRepository;
        this.reinstatementRepository = reinstatementRepository;
    }

    public AttendanceStanding readProgramEnrollmentStanding(Long enrollmentId) {
        return withReinstatements(Map.of(enrollmentId, computeProgramEnrollmentStanding(enrollmentId))).get(enrollmentId);
    }

    public Map<Long, AttendanceStanding> readProgramEnrollmentStandings(Collection<Long> enrollmentIds) {
        return withReinstatements(computeProgramEnrollmentStandings(enrollmentIds));
    }

    public Map<Long, AttendanceStanding> readProgramSectionStandings(Long sectionId, Percentage maxAbsenceRate) {
        return withReinstatements(computeProgramSectionStandings(sectionId, maxAbsenceRate));
    }

    private Map<Long, AttendanceStanding> withReinstatements(Map<Long, AttendanceStanding> standings) {
        if (reinstatementRepository == null || standings.isEmpty()) {
            return standings;
        }
        Set<Long> reinstated = new HashSet<>(reinstatementRepository.findReinstatedEnrollmentIds(standings.keySet()));
        if (reinstated.isEmpty()) {
            return standings;
        }
        Map<Long, AttendanceStanding> adjusted = new HashMap<>(standings);
        reinstated.forEach(id -> adjusted.computeIfPresent(id, (key, standing) -> standing.reinstatedStanding()));
        return adjusted;
    }

    private AttendanceStanding computeProgramEnrollmentStanding(Long enrollmentId) {
        SubjectSectionEnrollment enrollment = sectionEnrollmentFinder.findProgramEnrollment(enrollmentId);
        Percentage max = enrollment.getSubjectSection().getMaxAbsenceRate();
        Map<Long, Integer> minutes = perHourMinutes(List.of(enrollment.getSubjectSection().getId()));
        if (!minutes.isEmpty()) {
            return hourlyStandingOf(max, indexByEnrollment(queryProgramEnrollments(List.of(enrollmentId))).get(enrollmentId),
                    hourlyByEnrollments(List.of(enrollmentId), minutes).get(enrollmentId));
        }
        return standingOf(max, indexByEnrollment(queryProgramEnrollments(List.of(enrollmentId))).get(enrollmentId));
    }

    public AttendanceStanding readCourseEnrollmentStanding(Long enrollmentId) {
        CourseSubjectSectionEnrollment enrollment = sectionEnrollmentFinder.findCourseEnrollment(enrollmentId);
        Percentage max = enrollment.getCourseSubjectSection().getMaxAbsenceRate();
        return standingOf(max, indexByEnrollment(queryCourseEnrollments(List.of(enrollmentId))).get(enrollmentId));
    }

    private Map<Long, AttendanceStanding> computeProgramEnrollmentStandings(Collection<Long> enrollmentIds) {
        Map<Long, AttendanceStanding> standings = new HashMap<>();
        if (enrollmentIds.isEmpty()) {
            return standings;
        }
        Map<Long, EnrollmentAttendanceCounts> counts = indexByEnrollment(queryProgramEnrollments(enrollmentIds));
        List<SubjectSectionEnrollment> enrollments = sectionEnrollmentFinder.findProgramEnrollmentsWithSection(enrollmentIds);
        Map<Long, Integer> minutes = perHourMinutes(
                enrollments.stream().map(enrollment -> enrollment.getSubjectSection().getId()).distinct().toList());
        Map<Long, HourlyAttendanceTotals> hourly = hourlyByEnrollments(enrollmentIds, minutes);
        for (SubjectSectionEnrollment enrollment : enrollments) {
            Percentage max = enrollment.getSubjectSection().getMaxAbsenceRate();
            standings.put(enrollment.getId(), minutes.containsKey(enrollment.getSubjectSection().getId())
                    ? hourlyStandingOf(max, counts.get(enrollment.getId()), hourly.get(enrollment.getId()))
                    : standingOf(max, counts.get(enrollment.getId())));
        }
        return standings;
    }

    private Map<Long, AttendanceStanding> computeProgramSectionStandings(Long sectionId, Percentage maxAbsenceRate) {
        Map<Long, Integer> minutes = perHourMinutes(List.of(sectionId));
        if (minutes.isEmpty()) {
            return standingsOf(maxAbsenceRate, queryProgramSection(sectionId));
        }
        Map<Long, HourlyAttendanceTotals> hourly = readHourlyBySection(sectionId, minutes);
        Map<Long, AttendanceStanding> standings = new HashMap<>();
        queryProgramSection(sectionId).forEach(row ->
                standings.put(row.getEnrollmentId(), hourlyStandingOf(maxAbsenceRate, row, hourly.get(row.getEnrollmentId()))));
        return standings;
    }

    public Map<Long, AttendanceStanding> readCourseSectionStandings(Long sectionId, Percentage maxAbsenceRate) {
        return standingsOf(maxAbsenceRate, queryCourseSection(sectionId));
    }

    public Map<Long, AttendanceStanding> readProgramEnrollmentCounts(Collection<Long> enrollmentIds) {
        if (enrollmentIds.isEmpty()) {
            return Map.of();
        }
        List<EnrollmentAttendanceCounts> rows = queryProgramEnrollments(enrollmentIds);
        Map<Long, Integer> sectionMinutes = perHourMinutes(
                sectionEnrollmentFinder.findProgramEnrollmentsWithSection(enrollmentIds).stream()
                        .map(enrollment -> enrollment.getSubjectSection().getId()).distinct().toList());
        if (sectionMinutes.isEmpty()) {
            return standingsOf(null, rows);
        }
        Map<Long, HourlyAttendanceTotals> hourly = hourlyByEnrollments(enrollmentIds, sectionMinutes);
        Map<Long, AttendanceStanding> standings = new HashMap<>();
        rows.forEach(row -> standings.put(row.getEnrollmentId(), hourly.containsKey(row.getEnrollmentId())
                ? hourlyStandingOf(null, row, hourly.get(row.getEnrollmentId())) : standingOf(null, row)));
        return standings;
    }

    public Map<Long, AttendanceStanding> readCourseEnrollmentCounts(Collection<Long> enrollmentIds) {
        return enrollmentIds.isEmpty() ? Map.of() : standingsOf(null, queryCourseEnrollments(enrollmentIds));
    }

    public List<String> countableAbsenceStatusNames() {
        return AttendanceStatus.absenceStatuses().stream().map(Enum::name).toList();
    }

    public AttendanceStanding emptyStanding(Percentage maxAbsenceRate) {
        return standingOf(maxAbsenceRate, null);
    }

    private AttendanceStanding standingOf(Percentage maxAbsenceRate, EnrollmentAttendanceCounts counts) {
        long total = counts == null ? 0L : orZero(counts.getTotal());
        long present = counts == null ? 0L : orZero(counts.getPresent());
        long absences = counts == null ? 0L : orZero(counts.getAbsences());
        long pending = counts == null ? 0L : orZero(counts.getPending());
        return build(maxAbsenceRate, total, present, absences, pending);
    }

    private Map<Long, AttendanceStanding> standingsOf(Percentage max, List<EnrollmentAttendanceCounts> rows) {
        Map<Long, AttendanceStanding> standings = new HashMap<>();
        rows.forEach(row -> standings.put(row.getEnrollmentId(), standingOf(max, row)));
        return standings;
    }

    private Map<Long, HourlyAttendanceTotals> hourlyByEnrollments(Collection<Long> enrollmentIds, Map<Long, Integer> minutes) {
        return minutes.isEmpty() ? Map.of() : readHourlyByEnrollments(enrollmentIds, minutes);
    }

    private Map<Long, Integer> perHourMinutes(Collection<Long> sectionIds) {
        return attendanceRegimeFinder == null ? Map.of() : attendanceRegimeFinder.classHourMinutesBySectionId(sectionIds);
    }

    private AttendanceStanding hourlyStandingOf(Percentage max, EnrollmentAttendanceCounts counts, HourlyAttendanceTotals totals) {
        if (totals == null) {
            return standingOf(max, counts);
        }
        BigDecimal held = totals.heldHours();
        Optional<Percentage> absencePercent = ratio(totals.absentHours(), held);
        Optional<Percentage> presencePercent = ratio(totals.presentHours(), held);
        boolean exceeds = max != null && absencePercent.map(percent -> percent.exceeds(max)).orElse(false);
        BigDecimal allowedExact = max == null || held.signum() == 0 ? null : max.fraction().multiply(held);
        Integer allowed = allowedExact == null ? null : allowedExact.setScale(0, RoundingMode.FLOOR).intValue();
        Integer remaining = allowedExact == null ? null
                : allowedExact.subtract(totals.absentHours()).max(BigDecimal.ZERO).setScale(0, RoundingMode.FLOOR).intValue();
        return new AttendanceStanding(orZero(counts.getTotal()), orZero(counts.getPresent()), orZero(counts.getAbsences()),
                orZero(counts.getPending()), absencePercent.orElse(null), presencePercent.orElse(null), max, exceeds,
                allowed, remaining, held, totals.absentHours(), totals.classesWithoutSchedule(), false);
    }

    private Optional<Percentage> ratio(BigDecimal part, BigDecimal whole) {
        if (whole.signum() == 0) {
            return Optional.empty();
        }
        return Optional.of(Percentage.ofFraction(part.divide(whole, 6, RoundingMode.HALF_UP)));
    }

    private AttendanceStanding build(Percentage max, long total, long present, long absences, long pending) {
        Optional<Percentage> absencePercent = Percentage.ratio(absences, total);
        Optional<Percentage> presencePercent = Percentage.ratio(present, total);
        boolean exceeds = max != null && absencePercent.map(percent -> percent.exceeds(max)).orElse(false);
        Integer allowed = max == null || total == 0 ? null : allowedAbsences(max, total);
        Integer remaining = allowed == null ? null : (int) Math.max(0, allowed - absences);
        return new AttendanceStanding(total, present, absences, pending, absencePercent.orElse(null),
                presencePercent.orElse(null), max, exceeds, allowed, remaining);
    }

    private int allowedAbsences(Percentage max, long total) {
        return max.fraction().multiply(BigDecimal.valueOf(total)).setScale(0, RoundingMode.FLOOR).intValue();
    }

    private List<EnrollmentAttendanceCounts> queryProgramEnrollments(Collection<Long> ids) {
        return attendanceRepository.countsByProgramEnrollmentIds(
                ids, AttendanceStatus.presenceStatuses(), AttendanceStatus.absenceStatuses(), AttendanceStatus.JUSTIFICATION_PENDING);
    }

    private List<EnrollmentAttendanceCounts> queryCourseEnrollments(Collection<Long> ids) {
        return attendanceRepository.countsByCourseEnrollmentIds(
                ids, AttendanceStatus.presenceStatuses(), AttendanceStatus.absenceStatuses(), AttendanceStatus.JUSTIFICATION_PENDING);
    }

    private List<EnrollmentAttendanceCounts> queryProgramSection(Long sectionId) {
        return attendanceRepository.countsByProgramSection(
                sectionId, AttendanceStatus.presenceStatuses(), AttendanceStatus.absenceStatuses(), AttendanceStatus.JUSTIFICATION_PENDING);
    }

    private List<EnrollmentAttendanceCounts> queryCourseSection(Long sectionId) {
        return attendanceRepository.countsByCourseSection(
                sectionId, AttendanceStatus.presenceStatuses(), AttendanceStatus.absenceStatuses(), AttendanceStatus.JUSTIFICATION_PENDING);
    }

    private Map<Long, EnrollmentAttendanceCounts> indexByEnrollment(List<EnrollmentAttendanceCounts> rows) {
        Map<Long, EnrollmentAttendanceCounts> byEnrollment = new HashMap<>();
        rows.forEach(row -> byEnrollment.put(row.getEnrollmentId(), row));
        return byEnrollment;
    }

    private long orZero(Long value) {
        return value == null ? 0L : value;
    }

    private Map<Long, HourlyAttendanceTotals> readHourlyByEnrollments(Collection<Long> enrollmentIds, Map<Long, Integer> classHourMinutesBySection) {
        if (enrollmentIds.isEmpty() || classHourMinutesBySection.isEmpty()) {
            return Map.of();
        }
        return totalsOf(attendanceRepository.dayRowsByProgramEnrollmentIds(enrollmentIds), classHourMinutesBySection);
    }

    private Map<Long, HourlyAttendanceTotals> readHourlyBySection(Long sectionId, Map<Long, Integer> classHourMinutesBySection) {
        if (!classHourMinutesBySection.containsKey(sectionId)) {
            return Map.of();
        }
        return totalsOf(attendanceRepository.dayRowsByProgramSection(sectionId), classHourMinutesBySection);
    }

    private Map<Long, HourlyAttendanceTotals> totalsOf(List<AttendanceDayRow> rows, Map<Long, Integer> minutesBySection) {
        Map<Long, Map<LocalDate, ClassSession>> sessions = new HashMap<>();
        classSessionRepository.findBySubjectSectionIdIn(minutesBySection.keySet()).forEach(session ->
                sessions.computeIfAbsent(session.getSubjectSection().getId(), id -> new HashMap<>())
                        .put(session.getClassDate(), session));
        Map<Long, HourlyAttendanceTotals> totals = new HashMap<>();
        for (AttendanceDayRow row : rows) {
            Integer minutes = minutesBySection.get(row.sectionId());
            if (minutes == null) {
                continue;
            }
            ClassSession session = sessions.getOrDefault(row.sectionId(), Map.of()).get(row.classDate());
            var scheduled = session == null ? java.util.Optional.<BigDecimal>empty()
                    : weightPolicy.weightOf(session.getStartTime(), session.getEndTime(), minutes);
            BigDecimal weight = scheduled.orElse(weightPolicy.unscheduledWeight());
            totals.merge(row.enrollmentId(), HourlyAttendanceTotals.ofClass(weight,
                    AttendanceStatus.presenceStatuses().contains(row.status()),
                    AttendanceStatus.absenceStatuses().contains(row.status()),
                    row.status() == AttendanceStatus.JUSTIFICATION_PENDING, scheduled.isEmpty()), HourlyAttendanceTotals::plus);
        }
        return totals;
    }
}

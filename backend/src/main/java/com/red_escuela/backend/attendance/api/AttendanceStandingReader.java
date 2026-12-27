package com.red_escuela.backend.attendance.api;

import com.red_escuela.backend.attendance.entity.AttendanceStatus;
import com.red_escuela.backend.attendance.entity.ClassSession;
import com.red_escuela.backend.attendance.policy.ClassHourWeightPolicy;
import com.red_escuela.backend.attendance.policy.HourlyAttendanceTotals;
import com.red_escuela.backend.attendance.repository.AttendanceDayRow;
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
import java.util.Set;
import java.util.Optional;

@Component
@Transactional(readOnly = true)
public class AttendanceStandingReader {

    private final AttendanceRepository attendanceRepository;
    private final SectionEnrollmentFinder sectionEnrollmentFinder;
    private final ClassSessionRepository classSessionRepository;
    private final ClassHourWeightPolicy weightPolicy = new ClassHourWeightPolicy();

    public AttendanceStandingReader(AttendanceRepository attendanceRepository,
                                    SectionEnrollmentFinder sectionEnrollmentFinder) {
        this(attendanceRepository, sectionEnrollmentFinder, null);
    }

    @Autowired
    public AttendanceStandingReader(AttendanceRepository attendanceRepository,
                                    SectionEnrollmentFinder sectionEnrollmentFinder,
                                    ClassSessionRepository classSessionRepository) {
        this.attendanceRepository = attendanceRepository;
        this.sectionEnrollmentFinder = sectionEnrollmentFinder;
        this.classSessionRepository = classSessionRepository;
    }

    public AttendanceStanding readProgramEnrollmentStanding(Long enrollmentId) {
        return computeProgramEnrollmentStanding(enrollmentId);
    }

    public Map<Long, AttendanceStanding> readProgramEnrollmentStandings(Collection<Long> enrollmentIds) {
        return computeProgramEnrollmentStandings(enrollmentIds);
    }

    public Map<Long, AttendanceStanding> readProgramSectionStandings(Long sectionId, Percentage maxAbsenceRate) {
        return computeProgramSectionStandings(sectionId, maxAbsenceRate);
    }

    private AttendanceStanding computeProgramEnrollmentStanding(Long enrollmentId) {
        SubjectSectionEnrollment enrollment = sectionEnrollmentFinder.findProgramEnrollment(enrollmentId);
        Percentage max = enrollment.getSubjectSection().getMaxAbsenceRate();
        EnrollmentAttendanceCounts counts = indexByEnrollment(queryProgramEnrollments(List.of(enrollmentId))).get(enrollmentId);
        Map<Long, Integer> minutes = perHourMinutes(Map.of(enrollmentId, enrollment.getSubjectSection().getId()),
                counts == null ? List.<EnrollmentAttendanceCounts>of() : List.of(counts));
        if (!minutes.isEmpty()) {
            return hourlyStandingOf(max, counts, hourlyByEnrollments(List.of(enrollmentId), minutes).get(enrollmentId));
        }
        return standingOf(max, counts);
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
        Map<Long, Long> sectionByEnrollment = new HashMap<>();
        enrollments.forEach(enrollment -> sectionByEnrollment.put(enrollment.getId(), enrollment.getSubjectSection().getId()));
        Map<Long, Integer> minutes = perHourMinutes(sectionByEnrollment, counts.values());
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
        List<EnrollmentAttendanceCounts> rows = queryProgramSection(sectionId);
        Map<Long, Integer> minutes = new HashMap<>();
        rows.stream().map(EnrollmentAttendanceCounts::getClassHourMinutes).filter(value -> value != null && value > 0)
                .findFirst().ifPresent(value -> minutes.put(sectionId, value));
        if (minutes.isEmpty()) {
            return standingsOf(maxAbsenceRate, rows);
        }
        Map<Long, HourlyAttendanceTotals> hourly = readHourlyBySection(sectionId, minutes);
        Map<Long, AttendanceStanding> standings = new HashMap<>();
        rows.forEach(row ->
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
        Map<Long, Long> sectionByEnrollment = new HashMap<>();
        sectionEnrollmentFinder.findProgramEnrollmentsWithSection(enrollmentIds)
                .forEach(enrollment -> sectionByEnrollment.put(enrollment.getId(), enrollment.getSubjectSection().getId()));
        Map<Long, Integer> sectionMinutes = perHourMinutes(sectionByEnrollment, rows);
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
        return withReinstatement(rawStandingOf(maxAbsenceRate, counts), counts);
    }

    private AttendanceStanding withReinstatement(AttendanceStanding standing, EnrollmentAttendanceCounts counts) {
        boolean reinstated = counts != null && counts.getReinstated() != null && counts.getReinstated() > 0;
        return reinstated && standing.exceedsAbsenceLimit() ? standing.reinstatedStanding() : standing;
    }

    private AttendanceStanding rawStandingOf(Percentage maxAbsenceRate, EnrollmentAttendanceCounts counts) {
        long total = counts == null ? 0L : orZero(counts.getTotal());
        long present = counts == null ? 0L : orZero(counts.getPresent());
        long absences = counts == null ? 0L : orZero(counts.getAbsences());
        long pending = counts == null ? 0L : orZero(counts.getPending());
        BigDecimal load = counts == null || counts.getAbsenceLoad() == null
                ? BigDecimal.valueOf(absences) : counts.getAbsenceLoad();
        return build(maxAbsenceRate, total, present, absences, pending, load);
    }

    private Map<Long, AttendanceStanding> standingsOf(Percentage max, List<EnrollmentAttendanceCounts> rows) {
        Map<Long, AttendanceStanding> standings = new HashMap<>();
        rows.forEach(row -> standings.put(row.getEnrollmentId(), standingOf(max, row)));
        return standings;
    }

    private Map<Long, HourlyAttendanceTotals> hourlyByEnrollments(Collection<Long> enrollmentIds, Map<Long, Integer> minutes) {
        return minutes.isEmpty() ? Map.of() : readHourlyByEnrollments(enrollmentIds, minutes);
    }

    private Map<Long, Integer> perHourMinutes(Map<Long, Long> sectionByEnrollment, Collection<EnrollmentAttendanceCounts> rows) {
        Map<Long, Integer> minutes = new HashMap<>();
        for (EnrollmentAttendanceCounts row : rows) {
            Long sectionId = row == null ? null : sectionByEnrollment.get(row.getEnrollmentId());
            if (sectionId != null && row.getClassHourMinutes() != null && row.getClassHourMinutes() > 0) {
                minutes.put(sectionId, row.getClassHourMinutes());
            }
        }
        return minutes;
    }

    private AttendanceStanding hourlyStandingOf(Percentage max, EnrollmentAttendanceCounts counts, HourlyAttendanceTotals totals) {
        return withReinstatement(rawHourlyStandingOf(max, counts, totals), counts);
    }

    private AttendanceStanding rawHourlyStandingOf(Percentage max, EnrollmentAttendanceCounts counts, HourlyAttendanceTotals totals) {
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

    private AttendanceStanding build(Percentage max, long total, long present, long absences, long pending, BigDecimal load) {
        Optional<Percentage> absencePercent = Percentage.ratio(load, total);
        Optional<Percentage> presencePercent = Percentage.ratio(present, total);
        boolean exceeds = max != null && absencePercent.map(percent -> percent.exceeds(max)).orElse(false);
        BigDecimal allowedExact = max == null || total == 0 ? null : max.fraction().multiply(BigDecimal.valueOf(total));
        Integer allowed = allowedExact == null ? null : allowedExact.setScale(0, RoundingMode.FLOOR).intValue();
        Integer remaining = allowedExact == null ? null
                : allowedExact.subtract(load).max(BigDecimal.ZERO).setScale(0, RoundingMode.FLOOR).intValue();
        return new AttendanceStanding(total, present, absences, pending, absencePercent.orElse(null),
                presencePercent.orElse(null), max, exceeds, allowed, remaining);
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
            BigDecimal typeWeight = row.absenceWeight() == null ? BigDecimal.ONE : row.absenceWeight();
            boolean absence = AttendanceStatus.absenceStatuses().contains(row.status());
            totals.merge(row.enrollmentId(), HourlyAttendanceTotals.ofClass(weight,
                    AttendanceStatus.presenceStatuses().contains(row.status()),
                    absence ? weight.multiply(typeWeight) : BigDecimal.ZERO,
                    row.status() == AttendanceStatus.JUSTIFICATION_PENDING, scheduled.isEmpty()), HourlyAttendanceTotals::plus);
        }
        return totals;
    }

    public Map<Long, AttendanceStanding> readCourseEnrollmentStandings(Collection<Long> enrollmentIds) {
        Map<Long, AttendanceStanding> standings = new HashMap<>();
        if (enrollmentIds.isEmpty()) {
            return standings;
        }
        Map<Long, EnrollmentAttendanceCounts> counts = indexByEnrollment(queryCourseEnrollments(enrollmentIds));
        for (CourseSubjectSectionEnrollment enrollment : sectionEnrollmentFinder.findCourseEnrollmentsWithSection(enrollmentIds)) {
            Percentage max = enrollment.getCourseSubjectSection().getMaxAbsenceRate();
            standings.put(enrollment.getId(), standingOf(max, counts.get(enrollment.getId())));
        }
        return standings;
    }
}

package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.HolidayFinder;
import com.red_escuela.backend.academicstructure.api.HolidayView;
import com.red_escuela.backend.academicstructure.api.SectionScheduleFinder;
import com.red_escuela.backend.academicstructure.api.SectionSlotView;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.evaluation.dto.TeachingSectionProgressResponse;
import com.red_escuela.backend.evaluation.dto.TeachingSectionResultResponse;
import com.red_escuela.backend.evaluation.policy.TeachingSectionAssessmentLabelPolicy;
import com.red_escuela.backend.evaluation.policy.TeachingSectionClassCalendarPolicy;
import com.red_escuela.backend.evaluation.repository.TeachingSectionHeldSessionRow;
import com.red_escuela.backend.evaluation.repository.TeachingSectionProgressRepository;
import com.red_escuela.backend.evaluation.repository.TeachingSectionProgressRow;
import com.red_escuela.backend.evaluation.repository.TeachingSectionUnpublishedGradesRow;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TeachingSectionProgressReader {

    private static final List<String> COUNTED_STATUSES = EnrollmentStatus.occupyingSeat().stream().map(Enum::name).toList();
    private static final Comparator<TeachingSectionUnpublishedGradesRow> NEAREST_ASSESSMENT = Comparator
            .comparing((TeachingSectionUnpublishedGradesRow row) -> "EXAM".equals(row.getGradeType()) ? 0 : 1)
            .thenComparing(TeachingSectionUnpublishedGradesRow::getSequenceNumber,
                    Comparator.nullsLast(Comparator.naturalOrder()));

    private final TeachingSectionProgressRepository progressRepository;
    private final SectionScheduleFinder scheduleFinder;
    private final HolidayFinder holidayFinder;
    private final Clock clock;

    public TeachingSectionProgressReader(TeachingSectionProgressRepository progressRepository,
                                         SectionScheduleFinder scheduleFinder, HolidayFinder holidayFinder, Clock clock) {
        this.progressRepository = progressRepository;
        this.scheduleFinder = scheduleFinder;
        this.holidayFinder = holidayFinder;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<TeachingSectionProgressResponse> read(Long instructorId) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<TeachingSectionProgressRow> rows = progressRepository.findProgressRows(instructorId, COUNTED_STATUSES);
        List<TeachingSectionProgressRow> active = rows.stream().filter(row -> !finished(row, now)).toList();
        List<Long> programIds = idsOf(active, SectionKind.PROGRAM);
        List<Long> courseIds = idsOf(active, SectionKind.COURSE);
        LocalDate today = now.toLocalDate();
        Map<Long, List<SectionSlotView>> programSlots = programIds.isEmpty() ? Map.of()
                : scheduleFinder.findProgramSectionSlots(programIds);
        Map<Long, List<SectionSlotView>> courseSlots = courseIds.isEmpty() ? Map.of()
                : scheduleFinder.findCourseSectionSlots(courseIds);
        Map<String, TeachingSectionUnpublishedGradesRow> grades = firstUnpublishedGrades(programIds, courseIds);
        Map<String, Set<LocalDate>> resolvedSessions = resolvedSessions(programIds, courseIds, today);
        Set<LocalDate> holidays = active.isEmpty() ? Set.of() : holidayFinder
                .findBetween(today.minusDays(TeachingSectionClassCalendarPolicy.UNTAKEN_CLASS_LOOKBACK_DAYS), today)
                .stream().map(HolidayView::date).collect(Collectors.toSet());
        return rows.stream().map(row -> {
            boolean program = SectionKind.PROGRAM.name().equals(row.getSectionKind());
            TeachingSectionResultResponse result = intOf(row.getSnapshotCount()) > 0
                    ? new TeachingSectionResultResponse(intOf(row.getApprovedCount()), intOf(row.getToFinalCount()),
                            intOf(row.getFreeCount()))
                    : null;
            if (finished(row, now)) {
                return new TeachingSectionProgressResponse(SectionKind.valueOf(row.getSectionKind()), row.getSectionId(), 0,
                        null, null, result);
            }
            TeachingSectionUnpublishedGradesRow grade = grades.get(keyOf(row.getSectionKind(), row.getSectionId()));
            List<SectionSlotView> slots = (program ? programSlots : courseSlots).getOrDefault(row.getSectionId(), List.of());
            LocalDate termStart = row.getTermStart() == null ? null : row.getTermStart().toLocalDate();
            LocalDate lastUntaken = intOf(row.getStudentCount()) > 0
                    ? TeachingSectionClassCalendarPolicy.lastUntakenClass(slots, today, now.toLocalTime(), termStart, holidays,
                            resolvedSessions.getOrDefault(keyOf(row.getSectionKind(), row.getSectionId()), Set.of())).orElse(null)
                    : null;
            return new TeachingSectionProgressResponse(SectionKind.valueOf(row.getSectionKind()), row.getSectionId(),
                    grade == null ? 0 : intOf(grade.getTotal()),
                    grade == null ? null
                            : TeachingSectionAssessmentLabelPolicy.gradeLabel(grade.getGradeType(), grade.getSequenceNumber()),
                    lastUntaken, result);
        }).toList();
    }

    private static boolean finished(TeachingSectionProgressRow row, LocalDateTime now) {
        return "CLOSED".equals(row.getClosureStatus()) || (row.getTermEnd() != null && !row.getTermEnd().isAfter(now));
    }

    private Map<String, TeachingSectionUnpublishedGradesRow> firstUnpublishedGrades(List<Long> programIds, List<Long> courseIds) {
        Map<String, TeachingSectionUnpublishedGradesRow> first = new HashMap<>();
        if (!programIds.isEmpty()) {
            progressRepository.findUnpublishedProgramGrades(programIds, COUNTED_STATUSES).forEach(
                    row -> first.merge(keyOf(SectionKind.PROGRAM.name(), row.getSectionId()), row, TeachingSectionProgressReader::nearest));
        }
        if (!courseIds.isEmpty()) {
            progressRepository.findUnpublishedCourseGrades(courseIds, COUNTED_STATUSES).forEach(
                    row -> first.merge(keyOf(SectionKind.COURSE.name(), row.getSectionId()), row, TeachingSectionProgressReader::nearest));
        }
        return first;
    }

    private static TeachingSectionUnpublishedGradesRow nearest(TeachingSectionUnpublishedGradesRow left,
            TeachingSectionUnpublishedGradesRow right) {
        return NEAREST_ASSESSMENT.compare(left, right) <= 0 ? left : right;
    }

    private Map<String, Set<LocalDate>> resolvedSessions(List<Long> programIds, List<Long> courseIds, LocalDate today) {
        LocalDate from = today.minusDays(TeachingSectionClassCalendarPolicy.UNTAKEN_CLASS_LOOKBACK_DAYS);
        Map<String, Set<LocalDate>> sessions = new HashMap<>();
        if (!programIds.isEmpty()) {
            collect(sessions, SectionKind.PROGRAM, progressRepository.findProgramSessions(programIds, from, today));
        }
        if (!courseIds.isEmpty()) {
            collect(sessions, SectionKind.COURSE, progressRepository.findCourseSessions(courseIds, from, today));
        }
        return sessions;
    }

    private static void collect(Map<String, Set<LocalDate>> sessions, SectionKind kind, List<TeachingSectionHeldSessionRow> rows) {
        rows.forEach(row -> sessions.computeIfAbsent(keyOf(kind.name(), row.getSectionId()), key -> new HashSet<>())
                .add(row.getClassDate()));
    }

    private static List<Long> idsOf(List<TeachingSectionProgressRow> rows, SectionKind kind) {
        return rows.stream().filter(row -> kind.name().equals(row.getSectionKind()))
                .map(TeachingSectionProgressRow::getSectionId).toList();
    }

    private static String keyOf(String kind, Long sectionId) {
        return kind + ":" + sectionId;
    }

    private static int intOf(Long value) {
        return value == null ? 0 : Math.toIntExact(value);
    }
}

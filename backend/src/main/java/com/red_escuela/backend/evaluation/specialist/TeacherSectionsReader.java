package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.HolidayFinder;
import com.red_escuela.backend.academicstructure.api.HolidayView;
import com.red_escuela.backend.academicstructure.api.SectionScheduleFinder;
import com.red_escuela.backend.academicstructure.api.SectionSlotView;
import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.evaluation.domain.TeacherCurrentSectionsFilter;
import com.red_escuela.backend.evaluation.domain.TeacherHistoryClosureStatus;
import com.red_escuela.backend.evaluation.domain.TeacherSectionSort;
import com.red_escuela.backend.evaluation.dto.TeacherCurrentSectionRowResponse;
import com.red_escuela.backend.evaluation.dto.TeacherCurrentSectionsPageResponse;
import com.red_escuela.backend.evaluation.dto.TeacherHistoryResultResponse;
import com.red_escuela.backend.evaluation.dto.TeacherHistorySectionRowResponse;
import com.red_escuela.backend.evaluation.dto.TeacherHistorySectionsPageResponse;
import com.red_escuela.backend.evaluation.dto.TeacherSectionNextClassResponse;
import com.red_escuela.backend.evaluation.dto.TeacherSectionPendingResponse;
import com.red_escuela.backend.evaluation.dto.TeacherSectionSlotResponse;
import com.red_escuela.backend.evaluation.dto.TeacherSectionsSummaryResponse;
import com.red_escuela.backend.evaluation.policy.TeacherSectionAssessmentLabelPolicy;
import com.red_escuela.backend.evaluation.policy.TeacherSectionClassCalendarPolicy;
import com.red_escuela.backend.evaluation.policy.TeacherSectionPendingPolicy;
import com.red_escuela.backend.evaluation.repository.TeacherHeldSessionRow;
import com.red_escuela.backend.evaluation.repository.TeacherSectionLinkRow;
import com.red_escuela.backend.evaluation.repository.TeacherSectionOverviewRepository;
import com.red_escuela.backend.evaluation.repository.TeacherUnpublishedGradesRow;
import com.red_escuela.backend.shared.pagination.PageResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class TeacherSectionsReader {

    private static final String CURRENT = "CURRENT";
    private static final String HISTORY = "HISTORY";
    private static final List<String> CURRENT_STATUSES = names(EnrollmentStatus.occupyingSeat());
    private static final List<String> HISTORY_STATUSES = names(EnrollmentStatus.occupyingOrGraded());
    private static final Comparator<String> NAME_ORDER = Comparator.nullsLast(Comparator.comparing(
            (String value) -> value.toLowerCase(Locale.ROOT)));

    private final TeacherSectionOverviewRepository overviewRepository;
    private final SectionScheduleFinder scheduleFinder;
    private final HolidayFinder holidayFinder;
    private final SectionEvaluationConfigDueDaysReader dueDaysReader;
    private final Clock clock;

    public TeacherSectionsReader(TeacherSectionOverviewRepository overviewRepository,
                                 SectionScheduleFinder scheduleFinder, HolidayFinder holidayFinder,
                                 SectionEvaluationConfigDueDaysReader dueDaysReader, Clock clock) {
        this.overviewRepository = overviewRepository;
        this.scheduleFinder = scheduleFinder;
        this.holidayFinder = holidayFinder;
        this.dueDaysReader = dueDaysReader;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public TeacherCurrentSectionsPageResponse readCurrent(Long instructorId, TeacherCurrentSectionsFilter filter, int page,
            int size) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<TeacherCurrentSectionRowResponse> all = loadCurrent(instructorId, now);
        long historyCount = overviewRepository.countSections(instructorId, now, HISTORY, HISTORY_STATUSES);
        List<TeacherCurrentSectionRowResponse> filtered = all.stream()
                .filter(row -> matchesQuery(filter.query(), row.subjectName(), row.sectionName(), row.code()))
                .filter(row -> filter.career() == null || filter.career().isBlank()
                        || filter.career().equalsIgnoreCase(row.careerName()))
                .filter(row -> filter.pending() == null || filter.pending().accepts(row.pending().kind()))
                .sorted(comparatorOf(filter.sort()))
                .toList();
        PageResponse<TeacherCurrentSectionRowResponse> paged = PageResponse.of(filtered, page, size);
        return new TeacherCurrentSectionsPageResponse(paged.items(), paged.page(), paged.size(), paged.totalElements(),
                summaryOf(all, historyCount));
    }

    @Transactional(readOnly = true)
    public TeacherHistorySectionsPageResponse readHistory(Long instructorId, String query, int page, int size) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<TeacherSectionLinkRow> rows = bestLinks(overviewRepository.findLinks(instructorId, now, HISTORY, HISTORY_STATUSES));
        List<TeacherHistorySectionRowResponse> items = rows.stream()
                .filter(row -> matchesQuery(query, row.getSubjectName(), row.getSectionName(), row.getCode()))
                .sorted(Comparator.comparing(TeacherSectionLinkRow::getTermEnd, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(TeacherSectionLinkRow::getSubjectName, NAME_ORDER)
                        .thenComparing(TeacherSectionLinkRow::getSectionName, NAME_ORDER))
                .map(TeacherSectionsReader::historyRowOf)
                .toList();
        PageResponse<TeacherHistorySectionRowResponse> paged = PageResponse.of(items, page, size);
        List<TeacherCurrentSectionRowResponse> current = loadCurrent(instructorId, now);
        return new TeacherHistorySectionsPageResponse(paged.items(), paged.page(), paged.size(), paged.totalElements(),
                summaryOf(current, rows.size()));
    }

    private List<TeacherCurrentSectionRowResponse> loadCurrent(Long instructorId, LocalDateTime now) {
        List<TeacherSectionLinkRow> rows = bestLinks(overviewRepository.findLinks(instructorId, now, CURRENT, CURRENT_STATUSES));
        if (rows.isEmpty()) {
            return List.of();
        }
        LocalDate today = now.toLocalDate();
        LocalTime time = now.toLocalTime();
        List<Long> programIds = idsOf(rows, SectionKind.PROGRAM);
        List<Long> courseIds = idsOf(rows, SectionKind.COURSE);
        Map<Long, List<SectionSlotView>> programSlots = scheduleFinder.findProgramSectionSlots(programIds);
        Map<Long, List<SectionSlotView>> courseSlots = scheduleFinder.findCourseSectionSlots(courseIds);
        Map<String, TeacherUnpublishedGradesRow> grades = firstUnpublishedGrades(programIds, courseIds);
        Map<String, Set<LocalDate>> resolvedSessions = resolvedSessions(programIds, courseIds, today);
        Set<LocalDate> holidays = holidayFinder
                .findBetween(today.minusDays(TeacherSectionClassCalendarPolicy.UNTAKEN_CLASS_LOOKBACK_DAYS),
                        today.plusDays(TeacherSectionClassCalendarPolicy.NEXT_CLASS_HORIZON_DAYS))
                .stream().map(HolidayView::date).collect(Collectors.toSet());
        int dueDays = dueDaysReader.read();
        return rows.stream()
                .map(row -> currentRowOf(row, slotsOf(row, programSlots, courseSlots), grades.get(keyOf(row)),
                        resolvedSessions.getOrDefault(keyOf(row), Set.of()), holidays, today, time, dueDays))
                .toList();
    }

    private static TeacherCurrentSectionRowResponse currentRowOf(TeacherSectionLinkRow row, List<SectionSlotView> slots,
            TeacherUnpublishedGradesRow grade, Set<LocalDate> resolvedDates, Set<LocalDate> holidays, LocalDate today,
            LocalTime time, int dueDays) {
        boolean program = SectionKind.PROGRAM.name().equals(row.getSectionKind());
        int studentCount = intOf(row.getStudentCount());
        LocalDate termStart = dateOf(row.getTermStart());
        LocalDate termEnd = dateOf(row.getTermEnd());
        LocalDate deadline = termStart == null ? null : termStart.plusDays(dueDays);
        LocalDate lastUntaken = studentCount > 0
                ? TeacherSectionClassCalendarPolicy.lastUntakenClass(slots, today, time, termStart, holidays, resolvedDates)
                        .orElse(null)
                : null;
        TeacherSectionPendingPolicy.Outcome outcome = TeacherSectionPendingPolicy.resolve(
                new TeacherSectionPendingPolicy.Facts(program, row.getConfigStatus(), deadline,
                        dateOf(row.getConfigSubmittedAt()), dateOf(row.getConfigReviewedAt()), today,
                        grade == null ? null : intOf(grade.getTotal()),
                        grade == null ? null
                                : TeacherSectionAssessmentLabelPolicy.gradeLabel(grade.getGradeType(), grade.getSequenceNumber()),
                        lastUntaken));
        TeacherSectionNextClassResponse nextClass = TeacherSectionClassCalendarPolicy
                .nextOccurrence(slots, today, time, termStart, termEnd, holidays)
                .map(occurrence -> new TeacherSectionNextClassResponse(occurrence.date(), occurrence.startTime().toString(),
                        assessmentDates(row).get(occurrence.date())))
                .orElse(null);
        return new TeacherCurrentSectionRowResponse(SectionKind.valueOf(row.getSectionKind()), row.getSectionId(),
                row.getSubjectName(), row.getSectionName(), row.getCode(), InstructorRole.valueOf(row.getRole()),
                row.getCareerName(), slots.stream().map(TeacherSectionsReader::slotOf).toList(), nextClass, studentCount,
                intOf(row.getRepeatingCount()),
                new TeacherSectionPendingResponse(outcome.kind(), outcome.date(), outcome.count(), outcome.assessmentName()));
    }

    private static Map<LocalDate, String> assessmentDates(TeacherSectionLinkRow row) {
        Map<LocalDate, String> dates = new LinkedHashMap<>();
        if (!"APPROVED".equals(row.getConfigStatus())) {
            return dates;
        }
        putIfDated(dates, row.getTp1Date(), TeacherSectionAssessmentLabelPolicy.practicalWorkLabel(1));
        putIfDated(dates, row.getTp2Date(), TeacherSectionAssessmentLabelPolicy.practicalWorkLabel(2));
        putIfDated(dates, row.getTp3Date(), TeacherSectionAssessmentLabelPolicy.practicalWorkLabel(3));
        putIfDated(dates, row.getExam1Date(), TeacherSectionAssessmentLabelPolicy.examLabel(1));
        putIfDated(dates, row.getExam2Date(), TeacherSectionAssessmentLabelPolicy.examLabel(2));
        putIfDated(dates, row.getExam3Date(), TeacherSectionAssessmentLabelPolicy.examLabel(3));
        putIfDated(dates, row.getExam4Date(), TeacherSectionAssessmentLabelPolicy.examLabel(4));
        putIfDated(dates, row.getFinal1Date(), TeacherSectionAssessmentLabelPolicy.finalLabel());
        putIfDated(dates, row.getFinal2Date(), TeacherSectionAssessmentLabelPolicy.finalLabel());
        return dates;
    }

    private static void putIfDated(Map<LocalDate, String> dates, LocalDate date, String label) {
        if (date != null) {
            dates.putIfAbsent(date, label);
        }
    }

    private static TeacherHistorySectionRowResponse historyRowOf(TeacherSectionLinkRow row) {
        boolean hasResult = intOf(row.getSnapshotCount()) > 0;
        return new TeacherHistorySectionRowResponse(SectionKind.valueOf(row.getSectionKind()), row.getSectionId(),
                row.getSubjectName(), row.getSectionName(), row.getCode(), row.getTermLabel(), intOf(row.getStudentCount()),
                hasResult ? new TeacherHistoryResultResponse(intOf(row.getApprovedCount()), intOf(row.getToFinalCount()),
                        intOf(row.getFreeCount())) : null,
                closureStatusOf(row.getClosureStatus()));
    }

    private static TeacherHistoryClosureStatus closureStatusOf(String closureStatus) {
        if ("CLOSED".equals(closureStatus)) {
            return TeacherHistoryClosureStatus.CLOSED;
        }
        return "TEACHER_CONFIRMED".equals(closureStatus) ? TeacherHistoryClosureStatus.PENDING_APPROVAL
                : TeacherHistoryClosureStatus.OPEN;
    }

    private Map<String, TeacherUnpublishedGradesRow> firstUnpublishedGrades(List<Long> programIds, List<Long> courseIds) {
        Map<String, TeacherUnpublishedGradesRow> first = new HashMap<>();
        Comparator<TeacherUnpublishedGradesRow> order = Comparator
                .comparing((TeacherUnpublishedGradesRow row) -> "EXAM".equals(row.getGradeType()) ? 0 : 1)
                .thenComparing(TeacherUnpublishedGradesRow::getSequenceNumber, Comparator.nullsLast(Comparator.naturalOrder()));
        if (!programIds.isEmpty()) {
            overviewRepository.findUnpublishedProgramGrades(programIds, CURRENT_STATUSES).forEach(
                    row -> first.merge(SectionKind.PROGRAM + ":" + row.getSectionId(), row,
                            (left, right) -> order.compare(left, right) <= 0 ? left : right));
        }
        if (!courseIds.isEmpty()) {
            overviewRepository.findUnpublishedCourseGrades(courseIds, CURRENT_STATUSES).forEach(
                    row -> first.merge(SectionKind.COURSE + ":" + row.getSectionId(), row,
                            (left, right) -> order.compare(left, right) <= 0 ? left : right));
        }
        return first;
    }

    private Map<String, Set<LocalDate>> resolvedSessions(List<Long> programIds, List<Long> courseIds, LocalDate today) {
        LocalDate from = today.minusDays(TeacherSectionClassCalendarPolicy.UNTAKEN_CLASS_LOOKBACK_DAYS);
        Map<String, Set<LocalDate>> sessions = new HashMap<>();
        if (!programIds.isEmpty()) {
            collectSessions(sessions, SectionKind.PROGRAM, overviewRepository.findProgramSessions(programIds, from, today));
        }
        if (!courseIds.isEmpty()) {
            collectSessions(sessions, SectionKind.COURSE, overviewRepository.findCourseSessions(courseIds, from, today));
        }
        return sessions;
    }

    private static void collectSessions(Map<String, Set<LocalDate>> sessions, SectionKind kind, List<TeacherHeldSessionRow> rows) {
        rows.forEach(row -> sessions.computeIfAbsent(kind + ":" + row.getSectionId(), key -> new java.util.HashSet<>())
                .add(row.getClassDate()));
    }

    private static List<TeacherSectionLinkRow> bestLinks(List<TeacherSectionLinkRow> links) {
        Map<String, TeacherSectionLinkRow> best = new LinkedHashMap<>();
        links.forEach(link -> best.merge(keyOf(link), link, (left, right) ->
                InstructorRole.valueOf(left.getRole()).compareTo(InstructorRole.valueOf(right.getRole())) <= 0 ? left : right));
        return List.copyOf(best.values());
    }

    private static List<Long> idsOf(List<TeacherSectionLinkRow> rows, SectionKind kind) {
        return rows.stream().filter(row -> kind.name().equals(row.getSectionKind()))
                .map(TeacherSectionLinkRow::getSectionId).toList();
    }

    private static List<SectionSlotView> slotsOf(TeacherSectionLinkRow row, Map<Long, List<SectionSlotView>> programSlots,
            Map<Long, List<SectionSlotView>> courseSlots) {
        Map<Long, List<SectionSlotView>> source = SectionKind.PROGRAM.name().equals(row.getSectionKind()) ? programSlots : courseSlots;
        return source.getOrDefault(row.getSectionId(), List.of());
    }

    private static TeacherSectionSlotResponse slotOf(SectionSlotView slot) {
        return new TeacherSectionSlotResponse(slot.dayOfWeek(), slot.startTime().toString(), slot.endTime().toString(),
                slot.classroomName());
    }

    private static String keyOf(TeacherSectionLinkRow row) {
        return row.getSectionKind() + ":" + row.getSectionId();
    }

    private static TeacherSectionsSummaryResponse summaryOf(List<TeacherCurrentSectionRowResponse> current, long historyCount) {
        List<String> careers = current.stream().map(TeacherCurrentSectionRowResponse::careerName).filter(Objects::nonNull)
                .distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();
        long attention = current.stream().filter(row -> row.pending().kind().requiresAttention()).count();
        return new TeacherSectionsSummaryResponse(current.size(), historyCount, attention, careers);
    }

    private static Comparator<TeacherCurrentSectionRowResponse> comparatorOf(TeacherSectionSort sort) {
        Comparator<TeacherCurrentSectionRowResponse> byName = Comparator
                .comparing(TeacherCurrentSectionRowResponse::subjectName, NAME_ORDER)
                .thenComparing(TeacherCurrentSectionRowResponse::sectionName, NAME_ORDER)
                .thenComparing(TeacherCurrentSectionRowResponse::sectionId);
        TeacherSectionSort effective = sort == null ? TeacherSectionSort.PENDING : sort;
        return switch (effective) {
            case STUDENTS_DESC -> Comparator.comparingInt(TeacherCurrentSectionRowResponse::studentCount).reversed()
                    .thenComparing(byName);
            case STUDENTS_ASC -> Comparator.comparingInt(TeacherCurrentSectionRowResponse::studentCount).thenComparing(byName);
            case PENDING -> Comparator.comparingInt((TeacherCurrentSectionRowResponse row) -> row.pending().kind().ordinal())
                    .thenComparing(byName);
        };
    }

    private static boolean matchesQuery(String query, String... fields) {
        if (query == null || query.isBlank()) {
            return true;
        }
        String needle = fold(query.trim());
        for (String field : fields) {
            if (field != null && fold(field).contains(needle)) {
                return true;
            }
        }
        return false;
    }

    private static String fold(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }

    private static LocalDate dateOf(LocalDateTime value) {
        return value == null ? null : value.toLocalDate();
    }

    private static int intOf(Long value) {
        return value == null ? 0 : Math.toIntExact(value);
    }

    private static List<String> names(Collection<EnrollmentStatus> statuses) {
        return statuses.stream().map(Enum::name).toList();
    }
}

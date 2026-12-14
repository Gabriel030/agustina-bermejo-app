package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.academicstructure.api.ProgramCurriculumFinder;
import com.red_escuela.backend.academicstructure.api.ProgramSubjectView;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectEquivalenceStatus;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository.StatusMatrixStudentRow;
import com.red_escuela.backend.enrollment.repository.SubjectEquivalenceRepository;
import com.red_escuela.backend.enrollment.repository.SubjectEquivalenceRepository.StatusMatrixEquivalenceRow;
import com.red_escuela.backend.enrollment.repository.SubjectSectionEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.SubjectSectionEnrollmentRepository.StatusMatrixCourseworkRow;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Component
@Transactional(readOnly = true)
public class StatusMatrixReader {

    private static final List<ProgramEnrollmentStatus> STUDENT_STATUSES =
            List.of(ProgramEnrollmentStatus.ENROLLED, ProgramEnrollmentStatus.PAUSED);
    private static final List<EnrollmentStatus> ATTEMPT_STATUSES = List.of(EnrollmentStatus.ENROLLED,
            EnrollmentStatus.IN_PROGRESS, EnrollmentStatus.REGULAR, EnrollmentStatus.APPROVAL_PENDING,
            EnrollmentStatus.APPROVED, EnrollmentStatus.FAILED);

    private final ProgramEnrollmentRepository programEnrollmentRepository;
    private final SubjectSectionEnrollmentRepository subjectSectionEnrollmentRepository;
    private final SubjectEquivalenceRepository subjectEquivalenceRepository;
    private final ProgramCurriculumFinder programCurriculumFinder;
    private final MatrixCellStatePolicy cellStatePolicy = new MatrixCellStatePolicy();

    public StatusMatrixReader(ProgramEnrollmentRepository programEnrollmentRepository,
            SubjectSectionEnrollmentRepository subjectSectionEnrollmentRepository,
            SubjectEquivalenceRepository subjectEquivalenceRepository, ProgramCurriculumFinder programCurriculumFinder) {
        this.programEnrollmentRepository = programEnrollmentRepository;
        this.subjectSectionEnrollmentRepository = subjectSectionEnrollmentRepository;
        this.subjectEquivalenceRepository = subjectEquivalenceRepository;
        this.programCurriculumFinder = programCurriculumFinder;
    }

    public StatusMatrixView read(StatusMatrixQuery query) {
        List<ProgramSubjectView> entries = programCurriculumFinder.findActiveProgramSubjectsOfPlan(query.planId());
        List<StatusMatrixSubjectView> subjects = entries.stream()
                .map(entry -> new StatusMatrixSubjectView(entry.subjectId(), entry.subjectName(), entry.curricularYear(),
                        entry.isElective()))
                .toList();
        if (subjects.isEmpty()) {
            return new StatusMatrixView(subjects, List.of());
        }
        Map<Long, Map<Long, List<CourseworkEntry>>> coursework = courseworkOf(query.planId());
        Map<Long, Set<Long>> equivalences = equivalencesOf(query.planId());
        List<StatusMatrixRowView> rows = new ArrayList<>();
        for (StatusMatrixStudentRow student : programEnrollmentRepository.findStatusMatrixStudents(query.planId(), STUDENT_STATUSES)) {
            if (!matchesStudent(student, query)) {
                continue;
            }
            StatusMatrixRowView row = rowOf(student, subjects, coursework.getOrDefault(student.getEnrollmentId(), Map.of()),
                    equivalences.getOrDefault(student.getEnrollmentId(), Set.of()));
            if (matchesCells(row, subjects, query)) {
                rows.add(row);
            }
        }
        rows.sort(comparatorOf(query.sort()));
        return new StatusMatrixView(subjects, rows);
    }

    private Map<Long, Map<Long, List<CourseworkEntry>>> courseworkOf(Long planId) {
        Map<Long, Map<Long, List<CourseworkEntry>>> coursework = new HashMap<>();
        for (StatusMatrixCourseworkRow row : subjectSectionEnrollmentRepository.findStatusMatrixCourseworkRows(planId, ATTEMPT_STATUSES)) {
            coursework.computeIfAbsent(row.getProgramEnrollmentId(), id -> new HashMap<>())
                    .computeIfAbsent(row.getSubjectId(), id -> new ArrayList<>())
                    .add(new CourseworkEntry(row.getStatus(), row.getFinalScore(), row.getEnrollmentId(), row.getFinalScoreDate()));
        }
        return coursework;
    }

    private Map<Long, Set<Long>> equivalencesOf(Long planId) {
        Map<Long, Set<Long>> equivalences = new HashMap<>();
        for (StatusMatrixEquivalenceRow row : subjectEquivalenceRepository.findStatusMatrixEquivalences(planId, SubjectEquivalenceStatus.ACTIVE)) {
            equivalences.computeIfAbsent(row.getProgramEnrollmentId(), id -> new HashSet<>()).add(row.getSubjectId());
        }
        return equivalences;
    }

    private StatusMatrixRowView rowOf(StatusMatrixStudentRow student, List<StatusMatrixSubjectView> subjects,
            Map<Long, List<CourseworkEntry>> courseworkBySubject, Set<Long> equivalentSubjects) {
        List<MatrixCellState> cells = new ArrayList<>(subjects.size());
        int approved = 0;
        for (StatusMatrixSubjectView subject : subjects) {
            RecognizedEquivalence equivalence = equivalentSubjects.contains(subject.subjectId())
                    ? new RecognizedEquivalence(null, subject.subjectId(), null, null, null, null, null)
                    : null;
            MatrixCellState state = cellStatePolicy.stateOf(new SubjectStanding(
                    courseworkBySubject.getOrDefault(subject.subjectId(), List.of()), equivalence));
            approved += state == MatrixCellState.APPROVED ? 1 : 0;
            cells.add(state);
        }
        return new StatusMatrixRowView(student.getEnrollmentId(), student.getStudentId(), student.getLastname(),
                student.getName(), student.getDocumentNumber(), student.getCohortCode(), student.getEntryYear(), cells, approved);
    }

    private boolean matchesStudent(StatusMatrixStudentRow student, StatusMatrixQuery query) {
        if (query.cohortId() != null && !query.cohortId().equals(student.getCohortId())) {
            return false;
        }
        if (query.entryYear() != null && !query.entryYear().equals(student.getEntryYear())) {
            return false;
        }
        if (query.search() == null || query.search().isBlank()) {
            return true;
        }
        String needle = normalized(query.search());
        return normalized(student.getLastname() + " " + student.getName()).contains(needle)
                || (student.getDocumentNumber() != null && student.getDocumentNumber().contains(query.search().trim()));
    }

    private boolean matchesCells(StatusMatrixRowView row, List<StatusMatrixSubjectView> subjects, StatusMatrixQuery query) {
        if (query.remainingSubjects() && row.approvedCount() == subjects.size()) {
            return false;
        }
        if (query.pendingFinals() && !row.cells().contains(MatrixCellState.REQUIRES_FINAL)) {
            return false;
        }
        if (query.retakes() && !row.cells().contains(MatrixCellState.RETAKE)) {
            return false;
        }
        if (query.cellSubjectId() != null && query.cellState() != null) {
            for (int index = 0; index < subjects.size(); index++) {
                if (subjects.get(index).subjectId().equals(query.cellSubjectId())) {
                    return row.cells().get(index) == query.cellState();
                }
            }
            return false;
        }
        return true;
    }

    private Comparator<StatusMatrixRowView> comparatorOf(StatusMatrixSort sort) {
        Comparator<StatusMatrixRowView> byName = Comparator
                .comparing((StatusMatrixRowView row) -> normalized(row.lastname()))
                .thenComparing(row -> normalized(row.name()))
                .thenComparing(StatusMatrixRowView::enrollmentId);
        return sort == StatusMatrixSort.PROGRESS
                ? Comparator.comparingInt(StatusMatrixRowView::approvedCount).reversed().thenComparing(byName)
                : byName;
    }

    private static String normalized(String value) {
        return value == null ? "" : Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).trim();
    }
}

package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.AcademicReferenceFinder;
import com.red_escuela.backend.evaluation.domain.ExamBoardGradeChangeDraft;
import com.red_escuela.backend.evaluation.dto.ExamBoardFinalGradeEntryRequest;
import com.red_escuela.backend.evaluation.dto.ExamBoardFinalGradesResponse;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardGradeChangeStatus;
import com.red_escuela.backend.evaluation.entity.ExamBoardGradeField;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistrationStatus;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.evaluation.exception.ExamBoardCanceledException;
import com.red_escuela.backend.evaluation.exception.ExamBoardClosedException;
import com.red_escuela.backend.evaluation.exception.ExamBoardFinalGradeRowRejectedException;
import com.red_escuela.backend.evaluation.exception.ExamBoardGradeChangePendingException;
import com.red_escuela.backend.evaluation.exception.ExamBoardNotFoundException;
import com.red_escuela.backend.evaluation.exception.ExamBoardRegistrationNotFoundException;
import com.red_escuela.backend.evaluation.exception.ExamBoardRegistrationWithdrawnException;
import com.red_escuela.backend.evaluation.exception.InvalidExamBoardFinalGradeEntryException;
import com.red_escuela.backend.evaluation.exception.NotExamBoardTribunalMemberException;
import com.red_escuela.backend.evaluation.repository.ExamBoardGradeChangeRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardInstructorRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRegistrationRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRepository;
import com.red_escuela.backend.evaluation.repository.GradeItemRepository;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.exception.BadRequestException;
import com.red_escuela.backend.shared.exception.ConflictException;
import com.red_escuela.backend.shared.exception.ErrorCodeResponse;
import com.red_escuela.backend.shared.exception.ForbiddenException;
import com.red_escuela.backend.shared.exception.NotFoundException;
import com.red_escuela.backend.shared.exception.ReportsErrorDetails;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ExamBoardFinalGradesRecorder {

    private final ExamBoardRepository examBoardRepository;
    private final ExamBoardInstructorRepository examBoardInstructorRepository;
    private final ExamBoardRegistrationRepository examBoardRegistrationRepository;
    private final GradeItemRepository gradeItemRepository;
    private final GradeItemRecorder gradeItemRecorder;
    private final ExamBoardRegistrationSummaryBuilder summaryBuilder;
    private final ExamBoardTakenChecker takenChecker;
    private final ExamBoardFinalScoreApplier finalScoreApplier;
    private final ExamBoardGradeChangeRecorder changeRecorder;
    private final ExamBoardGradeChangeRepository changeRepository;
    private final ExamBoardGradeCircuitResolver circuitResolver;
    private final AcademicReferenceFinder academicReferenceFinder;
    private final GradeRoundingResolver gradeRoundingResolver;

    public ExamBoardFinalGradesRecorder(
            ExamBoardRepository examBoardRepository,
            ExamBoardInstructorRepository examBoardInstructorRepository,
            ExamBoardRegistrationRepository examBoardRegistrationRepository,
            GradeItemRepository gradeItemRepository,
            GradeItemRecorder gradeItemRecorder,
            ExamBoardRegistrationSummaryBuilder summaryBuilder,
            ExamBoardTakenChecker takenChecker,
            ExamBoardFinalScoreApplier finalScoreApplier,
            ExamBoardGradeChangeRecorder changeRecorder,
            ExamBoardGradeChangeRepository changeRepository,
            ExamBoardGradeCircuitResolver circuitResolver,
            AcademicReferenceFinder academicReferenceFinder,
            GradeRoundingResolver gradeRoundingResolver) {
        this.examBoardRepository = examBoardRepository;
        this.examBoardInstructorRepository = examBoardInstructorRepository;
        this.examBoardRegistrationRepository = examBoardRegistrationRepository;
        this.gradeItemRepository = gradeItemRepository;
        this.gradeItemRecorder = gradeItemRecorder;
        this.summaryBuilder = summaryBuilder;
        this.takenChecker = takenChecker;
        this.finalScoreApplier = finalScoreApplier;
        this.changeRecorder = changeRecorder;
        this.changeRepository = changeRepository;
        this.circuitResolver = circuitResolver;
        this.academicReferenceFinder = academicReferenceFinder;
        this.gradeRoundingResolver = gradeRoundingResolver;
    }

    @Transactional
    public ExamBoardFinalGradesResponse record(
            Long examBoardId, Long instructorId, List<ExamBoardFinalGradeEntryRequest> entries) {
        ExamBoard board = examBoardRepository.findByIdForUpdate(examBoardId)
                .orElseThrow(() -> new ExamBoardNotFoundException(examBoardId));
        requireOpenBoardOfTribunalMember(board, instructorId);
        requireDistinctRegistrations(entries);
        Long actorPersonId = academicReferenceFinder.findInstructor(instructorId).getPerson().getId();

        Map<Long, ExamBoardRegistration> registrations = lockRegistrations(examBoardId, entries);
        List<GradeItem> boardGrades = gradeItemRepository.findByExamBoardId(examBoardId);
        entries.stream()
                .sorted(Comparator.comparing((ExamBoardFinalGradeEntryRequest entry) -> isCourse(registrations.get(entry.registrationId())))
                        .thenComparing(entry -> enrollmentIdOf(registrations.get(entry.registrationId()))))
                .forEach(entry -> recordRow(board, instructorId, actorPersonId, entry, registrations, boardGrades));

        List<ExamBoardRegistration> touched = entries.stream()
                .map(entry -> registrations.get(entry.registrationId()))
                .toList();
        return new ExamBoardFinalGradesResponse(summaryBuilder.build(examBoardId, touched));
    }

    private void requireOpenBoardOfTribunalMember(ExamBoard board, Long instructorId) {
        if (!examBoardInstructorRepository.existsByExamBoardIdAndInstructorId(board.getId(), instructorId)) {
            throw new NotExamBoardTribunalMemberException(instructorId, board.getId());
        }
        if (board.getStatus() == ExamBoardStatus.CANCELED) {
            throw new ExamBoardCanceledException(board.getId());
        }
        if (board.getStatus() != ExamBoardStatus.SCHEDULED) {
            throw new ExamBoardClosedException(board.getId());
        }
        takenChecker.requireTaken(board);
    }

    private void requireDistinctRegistrations(List<ExamBoardFinalGradeEntryRequest> entries) {
        Set<Long> seen = new HashSet<>();
        for (ExamBoardFinalGradeEntryRequest entry : entries) {
            if (!seen.add(entry.registrationId())) {
                throw new InvalidExamBoardFinalGradeEntryException(
                        "La inscripción " + entry.registrationId() + " aparece más de una vez en el lote");
            }
        }
    }

    private Map<Long, ExamBoardRegistration> lockRegistrations(
            Long examBoardId, List<ExamBoardFinalGradeEntryRequest> entries) {
        List<Long> ids = entries.stream().map(ExamBoardFinalGradeEntryRequest::registrationId).toList();
        Map<Long, ExamBoardRegistration> found = examBoardRegistrationRepository
                .findByExamBoardIdAndIdInForUpdate(examBoardId, ids).stream()
                .collect(Collectors.toMap(ExamBoardRegistration::getId, Function.identity()));
        for (Long id : ids) {
            if (!found.containsKey(id)) {
                throw rejected(id, new ExamBoardRegistrationNotFoundException(id));
            }
        }
        return found;
    }

    private void recordRow(
            ExamBoard board, Long instructorId, Long actorPersonId, ExamBoardFinalGradeEntryRequest entry,
            Map<Long, ExamBoardRegistration> registrations, List<GradeItem> boardGrades) {
        ExamBoardRegistration registration = registrations.get(entry.registrationId());
        RowContext context = new RowContext(board, instructorId, actorPersonId, registration, entry.reason());
        try {
            if (registration.getStatus() == ExamBoardRegistrationStatus.WITHDRAWN) {
                throw new ExamBoardRegistrationWithdrawnException(registration.getId());
            }
            GradeItem existing = boardGrades.stream()
                    .filter(grade -> sameEnrollment(grade, registration))
                    .findFirst()
                    .orElse(null);
            if (entry.markedAbsent()) {
                markAbsent(context, existing);
            } else {
                loadScores(context, entry, existing);
            }
        } catch (BadRequestException | ConflictException | ForbiddenException | NotFoundException failure) {
            throw rejected(entry.registrationId(), failure);
        }
    }

    private void markAbsent(RowContext context, GradeItem existing) {
        ExamBoardRegistration registration = context.registration();
        if (existing != null && existing.getScore() != null) {
            Grade previousFinal = existing.getScore();
            if (isCourse(registration)) {
                gradeItemRecorder.clearCourseEnrollmentFinal(
                        enrollmentIdOf(registration), context.instructorId(), context.board().getId(), context.reason());
            } else {
                gradeItemRecorder.clearProgramEnrollmentFinal(
                        enrollmentIdOf(registration), context.instructorId(), context.board().getId(), context.reason());
            }
            recordApplied(context, ExamBoardGradeField.FINAL, previousFinal, null);
        }
        recordApplied(context, ExamBoardGradeField.WRITTEN, registration.getWrittenScore(), null);
        recordApplied(context, ExamBoardGradeField.ORAL, registration.getOralScore(), null);
        registration.clearPartialScores();
        registration.setStatus(ExamBoardRegistrationStatus.ABSENT);
    }

    private void loadScores(RowContext context, ExamBoardFinalGradeEntryRequest entry, GradeItem existing) {
        ExamBoardRegistration registration = context.registration();
        if (entry.writtenScore() != null) {
            recordApplied(context, ExamBoardGradeField.WRITTEN, registration.getWrittenScore(), entry.writtenScore());
            registration.setWrittenScore(entry.writtenScore());
        }
        if (entry.oralScore() != null) {
            recordApplied(context, ExamBoardGradeField.ORAL, registration.getOralScore(), entry.oralScore());
            registration.setOralScore(entry.oralScore());
        }
        if (entry.score() != null) {
            loadFinal(context, entry.score(), existing);
        }
        registration.setStatus(ExamBoardRegistrationStatus.REGISTERED);
    }

    private void loadFinal(RowContext context, Grade enteredScore, GradeItem existing) {
        Grade score = gradeRoundingResolver.ofExamBoard(context.board()).finalGrade(enteredScore);
        Grade previousFinal = existing == null ? null : existing.getScore();
        boolean changes = !score.equals(previousFinal);
        if (changes && circuitResolver.requiresAuthorization(context.board())) {
            proposeFinal(context, previousFinal, score);
            return;
        }
        finalScoreApplier.apply(context.board(), context.registration(), existing, score, context.reason(), context.instructorId());
        recordApplied(context, ExamBoardGradeField.FINAL, previousFinal, score);
    }

    private void proposeFinal(RowContext context, Grade previousFinal, Grade score) {
        Long registrationId = context.registration().getId();
        if (changeRepository.existsByRegistrationIdAndFieldAndStatus(
                registrationId, ExamBoardGradeField.FINAL, ExamBoardGradeChangeStatus.PENDING_AUTHORIZATION)) {
            throw new ExamBoardGradeChangePendingException(registrationId);
        }
        if (previousFinal != null) {
            PublishedGradeCorrector.requireValidReason(context.reason());
        }
        changeRecorder.recordPending(draftOf(context, ExamBoardGradeField.FINAL, previousFinal, score));
    }

    private void recordApplied(RowContext context, ExamBoardGradeField field, Grade previousScore, Grade newScore) {
        if (Objects.equals(previousScore, newScore)) {
            return;
        }
        changeRecorder.recordApplied(draftOf(context, field, previousScore, newScore));
    }

    private ExamBoardGradeChangeDraft draftOf(RowContext context, ExamBoardGradeField field, Grade previousScore, Grade newScore) {
        return new ExamBoardGradeChangeDraft(context.board().getId(), context.registration().getId(), field, previousScore,
                newScore, context.reason(), context.actorPersonId(), context.instructorId());
    }

    private record RowContext(ExamBoard board, Long instructorId, Long actorPersonId, ExamBoardRegistration registration,
                              String reason) {
    }

    private ExamBoardFinalGradeRowRejectedException rejected(Long registrationId, RuntimeException failure) {
        Map<String, Object> causeDetails = failure instanceof ReportsErrorDetails reporting && reporting.details() != null
                ? reporting.details()
                : Map.of();
        return new ExamBoardFinalGradeRowRejectedException(
                registrationId, ErrorCodeResponse.codeOf(failure.getClass()), causeDetails, failure);
    }

    private boolean isCourse(ExamBoardRegistration registration) {
        return registration.getProgramSubjectSectionEnrollment() == null;
    }

    private Long enrollmentIdOf(ExamBoardRegistration registration) {
        return isCourse(registration)
                ? registration.getCourseSubjectSectionEnrollment().getId()
                : registration.getProgramSubjectSectionEnrollment().getId();
    }

    private boolean sameEnrollment(GradeItem grade, ExamBoardRegistration registration) {
        if (isCourse(registration)) {
            return grade.getCourseSubjectSectionEnrollment() != null
                    && grade.getCourseSubjectSectionEnrollment().getId().equals(enrollmentIdOf(registration));
        }
        return grade.getProgramSubjectSectionEnrollment() != null
                && grade.getProgramSubjectSectionEnrollment().getId().equals(enrollmentIdOf(registration));
    }
}

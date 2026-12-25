package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.AcademicReferenceFinder;
import com.red_escuela.backend.evaluation.domain.ExamBoardGradeChangeDraft;
import com.red_escuela.backend.evaluation.dto.ExamBoardGradeChangeResponse;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardGradeChange;
import com.red_escuela.backend.evaluation.entity.ExamBoardGradeChangeStatus;
import com.red_escuela.backend.evaluation.entity.ExamBoardGradeField;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.evaluation.exception.ExamBoardGradeChangePendingException;
import com.red_escuela.backend.evaluation.exception.ExamBoardNotClosedException;
import com.red_escuela.backend.evaluation.exception.ExamBoardNotFoundException;
import com.red_escuela.backend.evaluation.exception.ExamBoardRegistrationNotFoundException;
import com.red_escuela.backend.evaluation.exception.ExamBoardRegistrationWithoutFinalGradeException;
import com.red_escuela.backend.evaluation.exception.GradeCorrectionNoChangeException;
import com.red_escuela.backend.evaluation.exception.NotExamBoardTribunalMemberException;
import com.red_escuela.backend.evaluation.repository.ExamBoardGradeChangeRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardInstructorRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRegistrationRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRepository;
import com.red_escuela.backend.shared.domain.Grade;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ExamBoardClosedFinalCorrector {

    private final ExamBoardRepository examBoardRepository;
    private final ExamBoardInstructorRepository examBoardInstructorRepository;
    private final ExamBoardRegistrationRepository registrationRepository;
    private final ExamBoardGradeChangeRepository changeRepository;
    private final ExamBoardGradeChangeRecorder changeRecorder;
    private final ExamBoardGradeCircuitResolver circuitResolver;
    private final ExamBoardFinalScoreApplier finalScoreApplier;
    private final AcademicReferenceFinder academicReferenceFinder;
    private final ExamBoardGradeChangeReader changeReader;
    private final GradeRoundingResolver gradeRoundingResolver;

    public ExamBoardClosedFinalCorrector(ExamBoardRepository examBoardRepository,
                                         ExamBoardInstructorRepository examBoardInstructorRepository,
                                         ExamBoardRegistrationRepository registrationRepository,
                                         ExamBoardGradeChangeRepository changeRepository,
                                         ExamBoardGradeChangeRecorder changeRecorder,
                                         ExamBoardGradeCircuitResolver circuitResolver,
                                         ExamBoardFinalScoreApplier finalScoreApplier,
                                         AcademicReferenceFinder academicReferenceFinder,
                                         ExamBoardGradeChangeReader changeReader,
                                         GradeRoundingResolver gradeRoundingResolver) {
        this.changeReader = changeReader;
        this.gradeRoundingResolver = gradeRoundingResolver;
        this.examBoardRepository = examBoardRepository;
        this.examBoardInstructorRepository = examBoardInstructorRepository;
        this.registrationRepository = registrationRepository;
        this.changeRepository = changeRepository;
        this.changeRecorder = changeRecorder;
        this.circuitResolver = circuitResolver;
        this.finalScoreApplier = finalScoreApplier;
        this.academicReferenceFinder = academicReferenceFinder;
    }

    @Transactional
    public ExamBoardGradeChangeResponse correct(Long examBoardId, Long registrationId, Long instructorId, Grade enteredScore, String reason) {
        ExamBoard examBoard = examBoardRepository.findByIdForUpdate(examBoardId)
                .orElseThrow(() -> new ExamBoardNotFoundException(examBoardId));
        requireTribunalMember(examBoardId, instructorId);
        if (examBoard.getStatus() != ExamBoardStatus.CLOSED) {
            throw new ExamBoardNotClosedException(examBoardId);
        }
        Grade newScore = gradeRoundingResolver.ofExamBoard(examBoard).finalGrade(enteredScore);
        ExamBoardRegistration registration = lockRegistration(examBoardId, registrationId);
        GradeItem existing = finalScoreApplier.existingFinalOf(examBoard, registration)
                .orElseThrow(() -> new ExamBoardRegistrationWithoutFinalGradeException(registrationId));
        if (newScore.equals(existing.getScore())) {
            throw new GradeCorrectionNoChangeException(existing.getId());
        }
        requireNoPendingFinal(registrationId);
        String trimmedReason = PublishedGradeCorrector.requireValidReason(reason);
        Long actorPersonId = academicReferenceFinder.findInstructor(instructorId).getPerson().getId();
        ExamBoardGradeChangeDraft draft = new ExamBoardGradeChangeDraft(examBoardId, registrationId,
                ExamBoardGradeField.FINAL, existing.getScore(), newScore, trimmedReason, actorPersonId, instructorId);
        if (circuitResolver.requiresAuthorization(examBoard)) {
            return responseOf(changeRecorder.recordPending(draft));
        }
        finalScoreApplier.correctOfClosedBoard(examBoard, registration, newScore, trimmedReason, actorPersonId);
        return responseOf(changeRecorder.recordApplied(draft));
    }

    private ExamBoardGradeChangeResponse responseOf(ExamBoardGradeChange change) {
        return changeReader.readOne(change.getExamBoardId(), change.getId());
    }

    private void requireTribunalMember(Long examBoardId, Long instructorId) {
        if (!examBoardInstructorRepository.existsByExamBoardIdAndInstructorId(examBoardId, instructorId)) {
            throw new NotExamBoardTribunalMemberException(instructorId, examBoardId);
        }
    }

    private ExamBoardRegistration lockRegistration(Long examBoardId, Long registrationId) {
        return registrationRepository.findByExamBoardIdAndIdInForUpdate(examBoardId, List.of(registrationId)).stream()
                .findFirst()
                .orElseThrow(() -> new ExamBoardRegistrationNotFoundException(registrationId));
    }

    private void requireNoPendingFinal(Long registrationId) {
        boolean pending = changeRepository.existsByRegistrationIdAndFieldAndStatus(
                registrationId, ExamBoardGradeField.FINAL, ExamBoardGradeChangeStatus.PENDING_AUTHORIZATION);
        if (pending) {
            throw new ExamBoardGradeChangePendingException(registrationId);
        }
    }
}

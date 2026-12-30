package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.dto.ExamBoardGradeChangeResponse;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardGradeChange;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistrationStatus;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
import com.red_escuela.backend.evaluation.exception.ExamBoardGradeChangeNotFoundException;
import com.red_escuela.backend.evaluation.exception.ExamBoardGradeChangeNotPendingException;
import com.red_escuela.backend.evaluation.exception.ExamBoardNotFoundException;
import com.red_escuela.backend.evaluation.exception.ExamBoardRegistrationNotFoundException;
import com.red_escuela.backend.evaluation.repository.ExamBoardGradeChangeRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRegistrationRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ExamBoardGradeChangeResolver {

    private final ExamBoardRepository examBoardRepository;
    private final ExamBoardRegistrationRepository registrationRepository;
    private final ExamBoardGradeChangeRepository changeRepository;
    private final ExamBoardFinalScoreApplier finalScoreApplier;
    private final CurrentActorFinder currentActorFinder;
    private final ExamBoardGradeChangeReader changeReader;
    private final Clock clock;

    public ExamBoardGradeChangeResolver(ExamBoardRepository examBoardRepository,
                                        ExamBoardRegistrationRepository registrationRepository,
                                        ExamBoardGradeChangeRepository changeRepository,
                                        ExamBoardFinalScoreApplier finalScoreApplier,
                                        CurrentActorFinder currentActorFinder, ExamBoardGradeChangeReader changeReader,
                                        Clock clock) {
        this.changeReader = changeReader;
        this.examBoardRepository = examBoardRepository;
        this.registrationRepository = registrationRepository;
        this.changeRepository = changeRepository;
        this.finalScoreApplier = finalScoreApplier;
        this.currentActorFinder = currentActorFinder;
        this.clock = clock;
    }

    @Transactional
    public ExamBoardGradeChangeResponse authorize(Long examBoardId, Long changeId) {
        ExamBoard examBoard = lockBoard(examBoardId);
        ExamBoardGradeChange change = pendingChange(examBoardId, changeId);
        ExamBoardRegistration registration = lockRegistration(examBoardId, change.getRegistrationId());
        Long resolverPersonId = currentActorFinder.currentPersonId();
        finalScoreApplier.applyAuthorized(examBoard, registration, change.getNewScore(), change.getReason(),
                change.getInstructorId(), resolverPersonId);
        if (examBoard.getStatus() == ExamBoardStatus.SCHEDULED) {
            registration.setStatus(ExamBoardRegistrationStatus.REGISTERED);
        }
        change.authorize(resolverPersonId, LocalDateTime.now(clock));
        return responseOf(changeRepository.save(change));
    }

    @Transactional
    public ExamBoardGradeChangeResponse reject(Long examBoardId, Long changeId, String reason) {
        lockBoard(examBoardId);
        ExamBoardGradeChange change = pendingChange(examBoardId, changeId);
        change.reject(currentActorFinder.currentPersonId(), LocalDateTime.now(clock), reason.trim());
        return responseOf(changeRepository.save(change));
    }

    private ExamBoardGradeChangeResponse responseOf(ExamBoardGradeChange change) {
        return changeReader.readOne(change.getExamBoardId(), change.getId());
    }

    private ExamBoard lockBoard(Long examBoardId) {
        return examBoardRepository.findByIdForUpdate(examBoardId)
                .orElseThrow(() -> new ExamBoardNotFoundException(examBoardId));
    }

    private ExamBoardGradeChange pendingChange(Long examBoardId, Long changeId) {
        ExamBoardGradeChange change = changeRepository.findByIdAndExamBoardId(changeId, examBoardId)
                .orElseThrow(() -> new ExamBoardGradeChangeNotFoundException(changeId));
        if (!change.isPending()) {
            throw new ExamBoardGradeChangeNotPendingException(changeId);
        }
        return change;
    }

    private ExamBoardRegistration lockRegistration(Long examBoardId, Long registrationId) {
        return registrationRepository.findByExamBoardIdAndIdInForUpdate(examBoardId, List.of(registrationId)).stream()
                .findFirst()
                .orElseThrow(() -> new ExamBoardRegistrationNotFoundException(registrationId));
    }
}

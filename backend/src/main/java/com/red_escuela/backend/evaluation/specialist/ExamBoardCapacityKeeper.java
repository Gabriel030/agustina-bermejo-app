package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.dto.ExamBoardResponse;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardAudit;
import com.red_escuela.backend.evaluation.entity.ExamBoardAuditAction;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistrationStatus;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
import com.red_escuela.backend.evaluation.exception.ExamBoardCapacityBelowRegisteredException;
import com.red_escuela.backend.evaluation.exception.ExamBoardClosedException;
import com.red_escuela.backend.evaluation.exception.ExamBoardFullException;
import com.red_escuela.backend.evaluation.exception.ExamBoardNotFoundException;
import com.red_escuela.backend.evaluation.repository.ExamBoardAuditRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRegistrationRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class ExamBoardCapacityKeeper {

    private final ExamBoardRepository examBoardRepository;
    private final ExamBoardRegistrationRepository registrationRepository;
    private final ExamBoardAuditRepository auditRepository;
    private final CurrentActorFinder currentActorFinder;
    private final Clock clock;

    public ExamBoardCapacityKeeper(ExamBoardRepository examBoardRepository, ExamBoardRegistrationRepository registrationRepository,
                                   ExamBoardAuditRepository auditRepository, CurrentActorFinder currentActorFinder, Clock clock) {
        this.examBoardRepository = examBoardRepository;
        this.registrationRepository = registrationRepository;
        this.auditRepository = auditRepository;
        this.currentActorFinder = currentActorFinder;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void requireRoom(Long examBoardId) {
        ExamBoard examBoard = lockedBoard(examBoardId);
        if (examBoard.getCapacity() == null) {
            return;
        }
        if (registeredCountOf(examBoardId) >= examBoard.getCapacity()) {
            throw new ExamBoardFullException(examBoardId);
        }
    }

    @Transactional
    public ExamBoardResponse change(Long examBoardId, Integer capacity) {
        ExamBoard examBoard = lockedBoard(examBoardId);
        if (examBoard.getStatus() != ExamBoardStatus.SCHEDULED) {
            throw new ExamBoardClosedException(examBoardId);
        }
        long registered = registeredCountOf(examBoardId);
        if (capacity != null && capacity < registered) {
            throw new ExamBoardCapacityBelowRegisteredException(examBoardId, capacity, registered);
        }
        Integer previous = examBoard.getCapacity();
        examBoard.setCapacity(capacity);
        ExamBoard saved = examBoardRepository.save(examBoard);
        audit(examBoardId, previous + "->" + capacity);
        return ExamBoardResponse.from(saved).withRegisteredCount((int) registered);
    }

    private ExamBoard lockedBoard(Long examBoardId) {
        return examBoardRepository.findByIdForUpdate(examBoardId).orElseThrow(() -> new ExamBoardNotFoundException(examBoardId));
    }

    private long registeredCountOf(Long examBoardId) {
        return registrationRepository.countByExamBoardIdAndStatus(examBoardId, ExamBoardRegistrationStatus.REGISTERED);
    }

    private void audit(Long examBoardId, String detail) {
        auditRepository.save(ExamBoardAudit.builder()
                .examBoardId(examBoardId)
                .action(ExamBoardAuditAction.CAPACITY_CHANGED)
                .actorPersonId(currentActorFinder.currentPersonId())
                .detail(detail)
                .occurredAt(LocalDateTime.now(clock))
                .build());
    }
}

package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.entity.ExamBoardManualRegistrationCheck;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;
import com.red_escuela.backend.evaluation.exception.ExamBoardManualRegistrationReasonRequiredException;
import com.red_escuela.backend.evaluation.repository.ExamBoardRegistrationRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
public class ExamBoardManualRegistrar {

    private final ExamBoardRegistrationManager registrationManager;
    private final ExamBoardRegistrationRepository registrationRepository;
    private final CurrentActorFinder currentActorFinder;

    public ExamBoardManualRegistrar(ExamBoardRegistrationManager registrationManager,
            ExamBoardRegistrationRepository registrationRepository,
            CurrentActorFinder currentActorFinder) {
        this.registrationManager = registrationManager;
        this.registrationRepository = registrationRepository;
        this.currentActorFinder = currentActorFinder;
    }

    @Transactional
    public ExamBoardRegistration registerProgramEnrollment(Long examBoardId, Long enrollmentId, String reason,
                                                           Set<ExamBoardManualRegistrationCheck> skippedChecks) {
        String requiredReason = requireReason(reason);
        ExamBoardRegistration registration = registrationManager.registerProgramEnrollment(examBoardId, enrollmentId, skippedChecks);
        return markAsManual(registration, requiredReason, skippedChecks);
    }

    @Transactional
    public ExamBoardRegistration registerCourseEnrollment(Long examBoardId, Long enrollmentId, String reason,
                                                          Set<ExamBoardManualRegistrationCheck> skippedChecks) {
        String requiredReason = requireReason(reason);
        ExamBoardRegistration registration = registrationManager.registerCourseEnrollment(examBoardId, enrollmentId, skippedChecks);
        return markAsManual(registration, requiredReason, skippedChecks);
    }

    private ExamBoardRegistration markAsManual(ExamBoardRegistration registration, String reason,
                                               Set<ExamBoardManualRegistrationCheck> skippedChecks) {
        registration.recordManualRegistration(reason, currentActorFinder.currentPersonId(), skippedChecks);
        return registrationRepository.save(registration);
    }

    private String requireReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new ExamBoardManualRegistrationReasonRequiredException();
        }
        return reason.trim();
    }
}

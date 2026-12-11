package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplication;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.enrollment.events.ProgramApplicationRejectedEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ProgramEnrollmentApplicationRejection {

    private final ProgramEnrollmentApplicationFinder applicationFinder;

    private final ApplicationEventPublisher eventPublisher;

    public ProgramEnrollmentApplicationRejection(ProgramEnrollmentApplicationFinder applicationFinder, ApplicationEventPublisher eventPublisher) {
        this.applicationFinder = applicationFinder;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public ProgramEnrollmentApplication reject(Long applicationId, Person decidedBy, String reason) {
        return reject(applicationId, decidedBy, reason, null);
    }

    @Transactional
    public ProgramEnrollmentApplication reject(Long applicationId, Person decidedBy, String reason, String idempotencyKey) {
        String key = ApplicationDecisionIdempotencyKeys.normalize(idempotencyKey);
        ProgramEnrollmentApplication application = applicationFinder.findLockedOrThrow(applicationId);
        if (ApplicationDecisionIdempotencyKeys.isReplayOfRejection(application, key)) {
            return application;
        }
        application.reject(decidedBy, reason);
        application.recordDecisionKey(key);
        eventPublisher.publishEvent(ProgramApplicationRejectedEvent.rejectedFor(application.getId(), application.getStudent().getPerson().getId(),
                application.getProgram().getName(), reason));
        return application;
    }
}

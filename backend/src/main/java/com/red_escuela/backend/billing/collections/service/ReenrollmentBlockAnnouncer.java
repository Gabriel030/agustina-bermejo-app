package com.red_escuela.backend.billing.collections.service;

import com.red_escuela.backend.billing.events.ReenrollmentBlockedByPendingRequestEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Component
public class ReenrollmentBlockAnnouncer {
    private final ApplicationEventPublisher eventPublisher;

    public ReenrollmentBlockAnnouncer(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void announce(Long studentId, LocalDate blockedOn) {
        eventPublisher.publishEvent(ReenrollmentBlockedByPendingRequestEvent.blockedFor(studentId, blockedOn));
    }
}

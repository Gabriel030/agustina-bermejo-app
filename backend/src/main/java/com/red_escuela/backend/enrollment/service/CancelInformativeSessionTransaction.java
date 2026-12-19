package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.InformativeSessionResponse;
import com.red_escuela.backend.enrollment.entity.InformativeSession;
import com.red_escuela.backend.enrollment.repository.InformativeSessionRegistrationRepository;
import com.red_escuela.backend.enrollment.events.InformativeSessionCancelledEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CancelInformativeSessionTransaction {

    private final InformativeSessionFinder informativeSessionFinder;
    private final InformativeSessionRegistrationRepository registrationRepository;

    private final ApplicationEventPublisher eventPublisher;

    public CancelInformativeSessionTransaction(InformativeSessionFinder informativeSessionFinder,
                                               InformativeSessionRegistrationRepository registrationRepository,
                                               ApplicationEventPublisher eventPublisher) {
        this.informativeSessionFinder = informativeSessionFinder;
        this.registrationRepository = registrationRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public InformativeSessionResponse cancel(Long sessionId, String reason) {
        InformativeSession session = informativeSessionFinder.findForUpdateOrThrow(sessionId);
        informativeSessionFinder.requireScheduled(session);
        session.markAsCancelled(reason);
        eventPublisher.publishEvent(InformativeSessionCancelledEvent.cancelled(session.getId(), session.getTitle(), session.getScheduledAt(),
                session.getCancellationReason(), registrationRepository.findPersonIdsBySessionId(sessionId)));
        return InformativeSessionResponse.from(session, registrationRepository.countBySessionId(sessionId), false);
    }
}

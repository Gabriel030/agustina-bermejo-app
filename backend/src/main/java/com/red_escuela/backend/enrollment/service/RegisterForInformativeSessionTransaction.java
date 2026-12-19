package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.InformativeSessionResponse;
import com.red_escuela.backend.enrollment.entity.InformativeSession;
import com.red_escuela.backend.enrollment.entity.InformativeSessionRegistration;
import com.red_escuela.backend.enrollment.exception.AlreadyRegisteredForInformativeSessionException;
import com.red_escuela.backend.enrollment.exception.SessionFullException;
import com.red_escuela.backend.enrollment.repository.InformativeSessionRegistrationRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.api.VerifiedEmailRequirement;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class RegisterForInformativeSessionTransaction {

    private final InformativeSessionFinder informativeSessionFinder;
    private final InformativeSessionRegistrationRepository registrationRepository;
    private final CurrentActorFinder currentActorFinder;
    private final VerifiedEmailRequirement verifiedEmailRequirement;
    private final Clock clock;

    public RegisterForInformativeSessionTransaction(InformativeSessionFinder informativeSessionFinder,
                                                    InformativeSessionRegistrationRepository registrationRepository,
                                                    CurrentActorFinder currentActorFinder,
                                                    VerifiedEmailRequirement verifiedEmailRequirement, Clock clock) {
        this.informativeSessionFinder = informativeSessionFinder;
        this.registrationRepository = registrationRepository;
        this.currentActorFinder = currentActorFinder;
        this.verifiedEmailRequirement = verifiedEmailRequirement;
        this.clock = clock;
    }

    @Transactional
    public InformativeSessionResponse register(Long sessionId) {
        verifiedEmailRequirement.requireForCurrentPerson();
        Long personId = currentActorFinder.currentPersonId();
        LocalDateTime now = LocalDateTime.now(clock);
        InformativeSession session = informativeSessionFinder.findForUpdateOrThrow(sessionId);
        informativeSessionFinder.requireScheduled(session);
        informativeSessionFinder.requireNotStarted(session, now);
        if (registrationRepository.existsBySessionIdAndPersonId(sessionId, personId)) {
            throw new AlreadyRegisteredForInformativeSessionException(sessionId, personId);
        }
        long registrations = registrationRepository.countBySessionId(sessionId);
        if (!session.hasRoomFor(registrations)) {
            throw new SessionFullException(sessionId);
        }
        registrationRepository.save(InformativeSessionRegistration.builder()
                .sessionId(sessionId)
                .personId(personId)
                .createdAt(now)
                .build());
        return InformativeSessionResponse.from(session, registrations + 1, true);
    }
}

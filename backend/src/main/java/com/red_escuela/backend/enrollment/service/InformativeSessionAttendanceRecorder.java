package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.entity.InformativeSession;
import com.red_escuela.backend.enrollment.entity.InformativeSessionRegistration;
import com.red_escuela.backend.enrollment.exception.InformativeSessionRegistrantNotFoundException;
import com.red_escuela.backend.enrollment.repository.InformativeSessionRegistrationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class InformativeSessionAttendanceRecorder {

    private final InformativeSessionFinder informativeSessionFinder;
    private final InformativeSessionRegistrationRepository registrationRepository;
    private final Clock clock;

    public InformativeSessionAttendanceRecorder(InformativeSessionFinder informativeSessionFinder,
                                                InformativeSessionRegistrationRepository registrationRepository, Clock clock) {
        this.informativeSessionFinder = informativeSessionFinder;
        this.registrationRepository = registrationRepository;
        this.clock = clock;
    }

    @Transactional
    public void record(Long sessionId, Long registrantId, boolean attended) {
        InformativeSession session = informativeSessionFinder.findOrThrow(sessionId);
        informativeSessionFinder.requireScheduled(session);
        LocalDateTime now = LocalDateTime.now(clock);
        informativeSessionFinder.requireStarted(session, now);
        InformativeSessionRegistration registration = registrationRepository.findByIdAndSessionId(registrantId, sessionId)
                .orElseThrow(() -> new InformativeSessionRegistrantNotFoundException(sessionId, registrantId));
        if (attended) {
            registration.markAttended(now);
        } else {
            registration.clearAttendance();
        }
    }
}

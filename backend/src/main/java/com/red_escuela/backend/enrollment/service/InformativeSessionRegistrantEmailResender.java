package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.entity.InformativeSession;
import com.red_escuela.backend.enrollment.entity.InformativeSessionRegistration;
import com.red_escuela.backend.enrollment.exception.InformativeSessionRegistrantNotFoundException;
import com.red_escuela.backend.enrollment.exception.RegistrantEmailAlreadyVerifiedException;
import com.red_escuela.backend.enrollment.exception.RegistrantWithoutStudentRecordException;
import com.red_escuela.backend.enrollment.repository.InformativeSessionRegistrationRepository;
import com.red_escuela.backend.identity.api.EmailVerificationSender;
import com.red_escuela.backend.identity.api.PersonContactFinder;
import com.red_escuela.backend.identity.api.PersonContactSummary;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class InformativeSessionRegistrantEmailResender {

    private final InformativeSessionFinder informativeSessionFinder;
    private final InformativeSessionRegistrationRepository registrationRepository;
    private final PersonContactFinder personContactFinder;
    private final StudentFinder studentFinder;
    private final EmailVerificationSender emailVerificationSender;
    private final RegistrantEmailResendCooldown resendCooldown;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public InformativeSessionRegistrantEmailResender(InformativeSessionFinder informativeSessionFinder,
                                                     InformativeSessionRegistrationRepository registrationRepository,
                                                     PersonContactFinder personContactFinder, StudentFinder studentFinder,
                                                     EmailVerificationSender emailVerificationSender,
                                                     RegistrantEmailResendCooldown resendCooldown, AuditTrail auditTrail,
                                                     Clock clock) {
        this.informativeSessionFinder = informativeSessionFinder;
        this.registrationRepository = registrationRepository;
        this.personContactFinder = personContactFinder;
        this.studentFinder = studentFinder;
        this.emailVerificationSender = emailVerificationSender;
        this.resendCooldown = resendCooldown;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public void resend(Long sessionId, Long registrantId) {
        InformativeSession session = informativeSessionFinder.findOrThrow(sessionId);
        informativeSessionFinder.requireScheduled(session);
        informativeSessionFinder.requireNotStarted(session, LocalDateTime.now(clock));
        InformativeSessionRegistration registration = registrationRepository.findByIdAndSessionId(registrantId, sessionId)
                .orElseThrow(() -> new InformativeSessionRegistrantNotFoundException(sessionId, registrantId));
        Long personId = registration.getPersonId();
        PersonContactSummary contact = personContactFinder.findContactSummariesByPersonIdIn(List.of(personId)).get(personId);
        if (contact == null || contact.emailVerified()) {
            throw new RegistrantEmailAlreadyVerifiedException(registrantId);
        }
        Long studentId = studentFinder.findIdByPersonId(personId)
                .orElseThrow(() -> new RegistrantWithoutStudentRecordException(registrantId));
        resendCooldown.requireElapsed(personId);
        emailVerificationSender.sendVerificationToStudent(studentId);
        auditTrail.record(new AuditRecord(AuditAction.EMAIL_VERIFICATION_RESENT_BY_STAFF, AuditEntityType.PERSON, personId,
                null, null, "Reenvío desde la charla informativa " + sessionId));
    }
}

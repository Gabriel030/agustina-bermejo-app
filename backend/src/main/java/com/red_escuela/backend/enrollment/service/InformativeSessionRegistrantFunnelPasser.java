package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.entity.InformativeSessionRegistration;
import com.red_escuela.backend.enrollment.entity.ProspectFollowUp;
import com.red_escuela.backend.enrollment.entity.ProspectSource;
import com.red_escuela.backend.enrollment.exception.InformativeSessionRegistrantNotFoundException;
import com.red_escuela.backend.enrollment.repository.InformativeSessionRegistrationRepository;
import com.red_escuela.backend.enrollment.repository.ProspectFollowUpRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.identity.api.PersonProspectProvisioner;
import com.red_escuela.backend.identity.api.StudentOnboardingSummary;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class InformativeSessionRegistrantFunnelPasser {

    private final InformativeSessionFinder informativeSessionFinder;
    private final InformativeSessionRegistrationRepository registrationRepository;
    private final PersonProspectProvisioner personProspectProvisioner;
    private final CurrentActorFinder currentActorFinder;
    private final ProspectFollowUpRepository followUpRepository;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public InformativeSessionRegistrantFunnelPasser(InformativeSessionFinder informativeSessionFinder,
                                                    InformativeSessionRegistrationRepository registrationRepository,
                                                    PersonProspectProvisioner personProspectProvisioner,
                                                    CurrentActorFinder currentActorFinder,
                                                    ProspectFollowUpRepository followUpRepository, AuditTrail auditTrail,
                                                    Clock clock) {
        this.informativeSessionFinder = informativeSessionFinder;
        this.registrationRepository = registrationRepository;
        this.personProspectProvisioner = personProspectProvisioner;
        this.currentActorFinder = currentActorFinder;
        this.followUpRepository = followUpRepository;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public void pass(Long sessionId, Long registrantId) {
        informativeSessionFinder.findOrThrow(sessionId);
        InformativeSessionRegistration registration = registrationRepository.findByIdAndSessionId(registrantId, sessionId)
                .orElseThrow(() -> new InformativeSessionRegistrantNotFoundException(sessionId, registrantId));
        StudentOnboardingSummary student = personProspectProvisioner.findOrCreate(registration.getPersonId(),
                currentActorFinder.currentPersonId());
        if (followUpRepository.existsById(student.studentId())) {
            return;
        }
        LocalDateTime now = LocalDateTime.now(clock);
        ProspectFollowUp newFollowUp = student.onboardingStatus() == StudentOnboardingStatus.PROSPECTO
                ? ProspectFollowUp.open(student.studentId(), ProspectSource.INFORMATIVE_SESSION, now)
                : ProspectFollowUp.openForConfirmedStudent(student.studentId(), ProspectSource.INFORMATIVE_SESSION, now);
        ProspectFollowUp followUp = followUpRepository.saveAndFlush(newFollowUp);
        auditTrail.record(new AuditRecord(AuditAction.PROSPECT_OPENED_FROM_INFORMATIVE_SESSION,
                AuditEntityType.PROSPECT_FOLLOW_UP, student.studentId(), null, followUp.auditSnapshot(),
                "Reunión informativa " + sessionId));
    }
}

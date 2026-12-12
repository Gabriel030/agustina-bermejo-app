package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.enrollment.entity.EnrollmentFeeExemption;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.events.EnrollmentFeeExemptionGrantedEvent;
import com.red_escuela.backend.enrollment.events.EnrollmentFeeExemptionRevokedEvent;
import com.red_escuela.backend.enrollment.exception.EnrollmentFeeExemptionAlreadyExistsException;
import com.red_escuela.backend.enrollment.exception.EnrollmentFeeExemptionAlreadyRevokedException;
import com.red_escuela.backend.enrollment.exception.EnrollmentFeeExemptionNotFoundException;
import com.red_escuela.backend.enrollment.exception.EnrollmentFeeExemptionNotNeededException;
import com.red_escuela.backend.enrollment.repository.EnrollmentFeeExemptionRepository;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import com.red_escuela.backend.identity.entity.Person;
import jakarta.persistence.EntityManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Component
public class EnrollmentFeeExemptionRegistrar {
    private static final Logger log = LoggerFactory.getLogger(EnrollmentFeeExemptionRegistrar.class);

    private final ProgramEnrollmentRepository programEnrollmentRepository;
    private final EnrollmentFeeExemptionTermsPort exemptionTermsPort;
    private final EnrollmentFeeExemptionRepository exemptionRepository;
    private final EntityManager entityManager;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public EnrollmentFeeExemptionRegistrar(ProgramEnrollmentRepository programEnrollmentRepository, EnrollmentFeeExemptionTermsPort exemptionTermsPort,
                                           EnrollmentFeeExemptionRepository exemptionRepository, EntityManager entityManager, ApplicationEventPublisher eventPublisher,
                                           Clock clock) {
        this.programEnrollmentRepository = programEnrollmentRepository;
        this.exemptionTermsPort = exemptionTermsPort;
        this.exemptionRepository = exemptionRepository;
        this.entityManager = entityManager;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public void requireGrantable(Long programEnrollmentId, Long templateId, int slot) {
        requireGrantableTerms(programEnrollmentId, templateId, slot);
    }

    @Transactional
    public Long registerGrant(Long programEnrollmentId, Long templateId, int slot, String reason, Long grantedByPersonId, Long authorizationRequestId) {
        EnrollmentFeeExemptionTermsView terms = requireGrantableTerms(programEnrollmentId, templateId, slot);
        ProgramEnrollment enrollment = programEnrollmentRepository.getReferenceById(programEnrollmentId);
        EnrollmentFeeExemption exemption = new EnrollmentFeeExemption();
        exemption.setProgramEnrollment(enrollment);
        exemption.setTemplateId(terms.templateId());
        exemption.setSlot(slot);
        exemption.setReason(reason.trim());
        exemption.setGrantedBy(entityManager.getReference(Person.class, grantedByPersonId));
        exemption.setGrantedAt(LocalDateTime.now(clock));
        exemption.setGrantedAuthorizationRequestId(authorizationRequestId);
        EnrollmentFeeExemption saved;
        try {
            saved = exemptionRepository.saveAndFlush(exemption);
        } catch (DataIntegrityViolationException e) {
            throw new EnrollmentFeeExemptionAlreadyExistsException(programEnrollmentId, terms.templateId(), slot);
        }
        log.info("Habilitación de matrícula otorgada: habilitacion={}, inscripcion={}, plantilla={}, matricula={}, por={}, solicitudDeAutorizacion={}",
                saved.getId(), programEnrollmentId, terms.templateId(), slot, grantedByPersonId, authorizationRequestId);
        eventPublisher.publishEvent(EnrollmentFeeExemptionGrantedEvent.grantedFor(programEnrollmentId, studentPersonIdOf(saved)));
        return saved.getId();
    }

    @Transactional(readOnly = true)
    public void requireRevocable(Long exemptionId) {
        EnrollmentFeeExemption exemption = exemptionRepository.findById(exemptionId).orElseThrow(() -> new EnrollmentFeeExemptionNotFoundException(exemptionId));
        if (!exemption.isActive()) {
            throw new EnrollmentFeeExemptionAlreadyRevokedException(exemptionId);
        }
    }

    @Transactional
    public void registerRevocation(Long exemptionId, String notes, Long revokedByPersonId, Long authorizationRequestId) {
        EnrollmentFeeExemption exemption = exemptionRepository.findById(exemptionId)
                .orElseThrow(() -> new EnrollmentFeeExemptionNotFoundException(exemptionId));
        exemption.revoke(entityManager.getReference(Person.class, revokedByPersonId), LocalDateTime.now(clock), notes);
        exemption.setRevokedAuthorizationRequestId(authorizationRequestId);
        try {
            exemptionRepository.saveAndFlush(exemption);
        } catch (ObjectOptimisticLockingFailureException e) {
            throw new EnrollmentFeeExemptionAlreadyRevokedException(exemptionId);
        }
        log.info("Habilitación de matrícula revocada: habilitacion={}, inscripcion={}, por={}, solicitudDeAutorizacion={}", exemptionId,
                exemption.getProgramEnrollment().getId(), revokedByPersonId, authorizationRequestId);
        eventPublisher.publishEvent(EnrollmentFeeExemptionRevokedEvent.revokedFor(exemption.getProgramEnrollment().getId(), studentPersonIdOf(exemption)));
    }

    private EnrollmentFeeExemptionTermsView requireGrantableTerms(Long programEnrollmentId, Long templateId, int slot) {
        ProgramEnrollment enrollment = programEnrollmentRepository.findById(programEnrollmentId)
                .orElseThrow(() -> new ProgramEnrollmentNotFoundException(programEnrollmentId));
        EnrollmentFeeExemptionTermsView terms = exemptionTermsPort.requireTermsForExemption(templateId, enrollment.getProgram().getId(), slot, LocalDate.now(clock));
        if (!terms.blocksAnyProcedure()) {
            throw new EnrollmentFeeExemptionNotNeededException("El año lectivo " + terms.templateId() + " no bloquea trámites por matrícula impaga");
        }
        if (exemptionRepository.findByProgramEnrollmentIdAndTemplateIdAndSlotAndRevokedAtIsNull(programEnrollmentId, terms.templateId(), slot).isPresent()) {
            throw new EnrollmentFeeExemptionAlreadyExistsException(programEnrollmentId, terms.templateId(), slot);
        }
        return terms;
    }

    private Long studentPersonIdOf(EnrollmentFeeExemption exemption) {
        return exemption.getProgramEnrollment().getStudent().getPerson().getId();
    }
}

package com.red_escuela.backend.billing.cohort.operation;

import com.red_escuela.backend.billing.cohort.exception.ProgramYearBillingTemplateNotNextYearException;
import com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate;
import com.red_escuela.backend.billing.operation.BillingOperation;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import com.red_escuela.backend.billing.repository.ProgramYearBillingTemplateRepository;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentBilling;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentBillingTemplateAssigner;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentFinder;
import com.red_escuela.backend.enrollment.api.ProgramYearBillingTemplateMismatchException;
import com.red_escuela.backend.enrollment.api.ProgramYearBillingTemplateNotFoundException;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.event.DomainEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ChangeEnrollmentBillingTemplateOperation implements BillingOperation<ChangeEnrollmentBillingTemplateCommand, Long> {
    private static final Logger log = LoggerFactory.getLogger(ChangeEnrollmentBillingTemplateOperation.class);

    private final ProgramEnrollmentFinder enrollmentFinder;
    private final ProgramEnrollmentBillingTemplateAssigner templateAssigner;
    private final ProgramYearBillingTemplateRepository templateRepository;
    private final AuditTrail auditTrail;

    public ChangeEnrollmentBillingTemplateOperation(ProgramEnrollmentFinder enrollmentFinder, ProgramEnrollmentBillingTemplateAssigner templateAssigner,
                                                    ProgramYearBillingTemplateRepository templateRepository, AuditTrail auditTrail) {
        this.enrollmentFinder = enrollmentFinder;
        this.templateAssigner = templateAssigner;
        this.templateRepository = templateRepository;
        this.auditTrail = auditTrail;
    }

    @Override
    public BillingOperationType type() {
        return BillingOperationType.CHANGE_ENROLLMENT_BILLING_TEMPLATE;
    }

    @Override
    public Class<ChangeEnrollmentBillingTemplateCommand> contextType() {
        return ChangeEnrollmentBillingTemplateCommand.class;
    }

    @Override
    public List<String> validationMoments() {
        return List.of();
    }

    @Override
    public List<Class<? extends DomainEvent>> publishedEventTypes() {
        return List.of();
    }

    @Override
    public void requireValidContext(ChangeEnrollmentBillingTemplateCommand command) {
        ProgramEnrollmentBilling enrollment = enrollmentFinder.requireBilling(command.programEnrollmentId());
        ProgramYearBillingTemplate target = templateOrThrow(command.newTemplateId());
        if (!target.programId().equals(enrollment.programId())) {
            throw new ProgramYearBillingTemplateMismatchException(command.newTemplateId());
        }
        Long currentTemplateId = effectiveTemplateIdOf(enrollment);
        if (currentTemplateId == null || target.termYear() != templateOrThrow(currentTemplateId).termYear() + 1) {
            throw new ProgramYearBillingTemplateNotNextYearException(command.newTemplateId());
        }
    }

    @Override
    public Long processOperation(ChangeEnrollmentBillingTemplateCommand command) {
        Long previousTemplateId = effectiveTemplateIdOf(enrollmentFinder.requireBilling(command.programEnrollmentId()));
        templateAssigner.replaceBillingTemplate(command.programEnrollmentId(), command.newTemplateId());
        auditTrail.record(new AuditRecord(AuditAction.ENROLLMENT_BILLING_TEMPLATE_CHANGED, AuditEntityType.PROGRAM_ENROLLMENT, command.programEnrollmentId(),
                String.valueOf(previousTemplateId), String.valueOf(command.newTemplateId()), "requestedByPersonId=" + command.requestedByPersonId()));
        log.info("Plantilla de cobro de la inscripción cambiada: inscripcion={}, anterior={}, nueva={}, solicitante={}", command.programEnrollmentId(),
                previousTemplateId, command.newTemplateId(), command.requestedByPersonId());
        return command.newTemplateId();
    }

    @Override
    public List<? extends DomainEvent> domainEventsOf(ChangeEnrollmentBillingTemplateCommand command, Long newTemplateId) {
        return List.of();
    }

    private ProgramYearBillingTemplate templateOrThrow(Long templateId) {
        return templateRepository.findById(templateId).orElseThrow(() -> new ProgramYearBillingTemplateNotFoundException(templateId));
    }

    private static Long effectiveTemplateIdOf(ProgramEnrollmentBilling enrollment) {
        return enrollment.currentBillingTemplateId() != null ? enrollment.currentBillingTemplateId() : enrollment.cohortTemplateId();
    }
}

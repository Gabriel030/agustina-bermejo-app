package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingIssue;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingStatus;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingValidation;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingValidator;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanMapping;
import com.red_escuela.backend.academicstructure.exception.CurriculumPlanMappingInvalidException;
import com.red_escuela.backend.academicstructure.exception.CurriculumPlanMappingNotEditableException;
import com.red_escuela.backend.academicstructure.exception.CurriculumPlanMappingNotFoundException;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanMappingRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlanMappingPublisher {

    private final CurriculumPlanMappingRepository mappingRepository;
    private final PlanMappingFactsReader factsReader;
    private final CurrentActorFinder currentActorFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public PlanMappingPublisher(CurriculumPlanMappingRepository mappingRepository, PlanMappingFactsReader factsReader,
                                CurrentActorFinder currentActorFinder, AuditTrail auditTrail, Clock clock) {
        this.mappingRepository = mappingRepository;
        this.factsReader = factsReader;
        this.currentActorFinder = currentActorFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public void publish(Long mappingId) {
        CurriculumPlanMapping mapping = mappingRepository.findByIdForUpdate(mappingId)
                .orElseThrow(() -> new CurriculumPlanMappingNotFoundException(mappingId));
        if (!mapping.isDraft()) {
            throw new CurriculumPlanMappingNotEditableException(mappingId);
        }
        PlanMappingValidation validation = PlanMappingValidator.validate(
                factsReader.factsOf(mapping.getFromPlanId(), mapping.getToPlanId(), mapping.rows()));
        if (!validation.publishable()) {
            throw new CurriculumPlanMappingInvalidException(mappingId, validation.errors().size());
        }
        Optional<CurriculumPlanMapping> previous = mappingRepository.findByFromPlanIdAndToPlanIdAndStatus(
                mapping.getFromPlanId(), mapping.getToPlanId(), PlanMappingStatus.PUBLISHED);
        previous.ifPresent(this::supersede);
        mapping.publish(currentActorFinder.currentPersonId(), LocalDateTime.now(clock), summaryOf(validation));
        mappingRepository.saveAndFlush(mapping);
        String before = previous.map(CurriculumPlanMapping::snapshot).orElse(null);
        auditTrail.record(new AuditRecord(AuditAction.PLAN_MAPPING_PUBLISHED, AuditEntityType.CURRICULUM_PLAN_MAPPING,
                mapping.getId(), before, mapping.snapshot(), null));
    }

    private void supersede(CurriculumPlanMapping previous) {
        previous.supersede();
        mappingRepository.saveAndFlush(previous);
    }

    private static String summaryOf(PlanMappingValidation validation) {
        String warnings = validation.warnings().stream().map(PlanMappingIssue::message)
                .collect(Collectors.joining("\n"));
        return "Sin errores. Advertencias: " + validation.warnings().size() + (warnings.isEmpty() ? "" : "\n" + warnings);
    }
}

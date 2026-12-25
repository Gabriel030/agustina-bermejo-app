package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingValidation;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingValidator;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanMapping;
import com.red_escuela.backend.academicstructure.exception.CurriculumPlanMappingInvalidException;
import com.red_escuela.backend.academicstructure.exception.CurriculumPlanMappingNotFoundException;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanMappingRepository;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import java.time.Clock;
import java.time.LocalDateTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlanMappingSubmitter {

    private final CurriculumPlanMappingRepository mappingRepository;
    private final PlanMappingFactsReader factsReader;
    private final CurrentActorFinder currentActorFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public PlanMappingSubmitter(CurriculumPlanMappingRepository mappingRepository, PlanMappingFactsReader factsReader,
                                CurrentActorFinder currentActorFinder, AuditTrail auditTrail, Clock clock) {
        this.mappingRepository = mappingRepository;
        this.factsReader = factsReader;
        this.currentActorFinder = currentActorFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public void submit(Long mappingId) {
        CurriculumPlanMapping mapping = lock(mappingId);
        mapping.requireDraft();
        PlanMappingValidation validation = PlanMappingValidator.validate(
                factsReader.factsOf(mapping.getFromPlanId(), mapping.getToPlanId(), mapping.rows()));
        if (!validation.publishable()) {
            throw new CurriculumPlanMappingInvalidException(mappingId, validation.errors().size());
        }
        String before = mapping.snapshot();
        mapping.submit(currentActorFinder.currentPersonId(), LocalDateTime.now(clock));
        mappingRepository.saveAndFlush(mapping);
        auditTrail.record(new AuditRecord(AuditAction.PLAN_MAPPING_SUBMITTED, AuditEntityType.CURRICULUM_PLAN_MAPPING,
                mapping.getId(), before, mapping.snapshot(), null));
    }

    @Transactional
    public void returnToDraft(Long mappingId, String notes) {
        CurriculumPlanMapping mapping = lock(mappingId);
        mapping.requireSubmitted();
        String before = mapping.snapshot();
        mapping.returnToDraft(currentActorFinder.currentPersonId(), LocalDateTime.now(clock), notes);
        mappingRepository.saveAndFlush(mapping);
        auditTrail.record(new AuditRecord(AuditAction.PLAN_MAPPING_RETURNED, AuditEntityType.CURRICULUM_PLAN_MAPPING,
                mapping.getId(), before, mapping.snapshot(), notes));
    }

    private CurriculumPlanMapping lock(Long mappingId) {
        return mappingRepository.findByIdForUpdate(mappingId)
                .orElseThrow(() -> new CurriculumPlanMappingNotFoundException(mappingId));
    }
}

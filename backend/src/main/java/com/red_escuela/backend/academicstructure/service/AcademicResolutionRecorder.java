package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.AcademicResolutionNotFoundException;
import com.red_escuela.backend.academicstructure.dto.AcademicResolutionRequest;
import com.red_escuela.backend.academicstructure.dto.AcademicResolutionResponse;
import com.red_escuela.backend.academicstructure.entity.AcademicResolution;
import com.red_escuela.backend.academicstructure.exception.AcademicResolutionEffectiveBeforeIssueException;
import com.red_escuela.backend.academicstructure.exception.AcademicResolutionNumberTakenException;
import com.red_escuela.backend.academicstructure.exception.AcademicResolutionReferenceNotFoundException;
import com.red_escuela.backend.academicstructure.exception.AcademicResolutionSelfReferenceException;
import com.red_escuela.backend.academicstructure.repository.AcademicResolutionRepository;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import java.util.Objects;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AcademicResolutionRecorder {

    private final AcademicResolutionRepository resolutionRepository;
    private final CurriculumPlanRepository planRepository;
    private final AuditTrail auditTrail;

    public AcademicResolutionRecorder(AcademicResolutionRepository resolutionRepository,
                                      CurriculumPlanRepository planRepository, AuditTrail auditTrail) {
        this.resolutionRepository = resolutionRepository;
        this.planRepository = planRepository;
        this.auditTrail = auditTrail;
    }

    @Transactional
    public AcademicResolutionResponse create(AcademicResolutionRequest request) {
        requireEffectiveNotBeforeIssue(request);
        requireNumberFree(request, null);
        requireExisting(request.supersedesResolutionId());
        requireExisting(request.rectifiesResolutionId());
        AcademicResolution resolution = resolutionRepository.saveAndFlush(AcademicResolution.register(request.number(),
                request.issuer(), request.issuedOn(), request.effectiveFrom(), request.notes(), request.transitionClause(),
                request.supersedesResolutionId(), request.rectifiesResolutionId()));
        auditTrail.record(new AuditRecord(AuditAction.RESOLUTION_CREATED, AuditEntityType.ACADEMIC_RESOLUTION,
                resolution.getId(), null, resolution.snapshot(), null));
        return AcademicResolutionResponse.from(resolution, java.util.List.of());
    }

    @Transactional
    public AcademicResolutionResponse update(Long id, AcademicResolutionRequest request) {
        AcademicResolution resolution = resolutionRepository.findById(id)
                .orElseThrow(() -> new AcademicResolutionNotFoundException(id));
        requireEffectiveNotBeforeIssue(request);
        requireNumberFree(request, id);
        requireNotSelf(id, request.supersedesResolutionId());
        requireNotSelf(id, request.rectifiesResolutionId());
        requireExisting(request.supersedesResolutionId());
        requireExisting(request.rectifiesResolutionId());
        String before = resolution.snapshot();
        resolution.revise(request.number(), request.issuer(), request.issuedOn(), request.effectiveFrom(), request.notes(),
                request.transitionClause(), request.supersedesResolutionId(), request.rectifiesResolutionId());
        resolutionRepository.saveAndFlush(resolution);
        auditTrail.record(new AuditRecord(AuditAction.RESOLUTION_UPDATED, AuditEntityType.ACADEMIC_RESOLUTION, id,
                before, resolution.snapshot(), null));
        return AcademicResolutionResponse.from(resolution, planRepository.findByResolutionIdOrderByProgramIdAscVersionNumberAsc(id));
    }

    private void requireEffectiveNotBeforeIssue(AcademicResolutionRequest request) {
        if (request.effectiveFrom().isBefore(request.issuedOn())) {
            throw new AcademicResolutionEffectiveBeforeIssueException(request.issuedOn(), request.effectiveFrom());
        }
    }

    private void requireNumberFree(AcademicResolutionRequest request, Long currentId) {
        resolutionRepository.findByIssuerAndNumber(request.issuer(), request.number())
                .filter(existing -> !Objects.equals(existing.getId(), currentId))
                .ifPresent(existing -> {
                    throw new AcademicResolutionNumberTakenException(request.issuer(), request.number());
                });
    }

    private void requireNotSelf(Long id, Long referencedId) {
        if (Objects.equals(id, referencedId)) {
            throw new AcademicResolutionSelfReferenceException(id);
        }
    }

    private void requireExisting(Long referencedId) {
        if (referencedId != null && !resolutionRepository.existsById(referencedId)) {
            throw new AcademicResolutionReferenceNotFoundException(referencedId);
        }
    }
}

package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.exception.AcademicResolutionReferenceNotFoundException;
import com.red_escuela.backend.academicstructure.entity.AcademicResolution;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.repository.AcademicResolutionRepository;
import java.time.LocalDate;
import org.springframework.stereotype.Service;

@Service
public class PlanResolutionAssigner {

    private final AcademicResolutionRepository resolutionRepository;

    public PlanResolutionAssigner(AcademicResolutionRepository resolutionRepository) {
        this.resolutionRepository = resolutionRepository;
    }

    public CurriculumPlan assign(CurriculumPlan plan, Long resolutionId, Long programId, int versionNumber, LocalDate validFrom) {
        return plan.assignResolution(resolutionFor(resolutionId, programId, versionNumber, validFrom));
    }

    private AcademicResolution resolutionFor(Long resolutionId, Long programId, int versionNumber, LocalDate validFrom) {
        if (resolutionId != null) {
            return resolutionRepository.findById(resolutionId)
                    .orElseThrow(() -> new AcademicResolutionReferenceNotFoundException(resolutionId));
        }
        AcademicResolution pending = AcademicResolution.pendingFor(programId, versionNumber, validFrom);
        return resolutionRepository.findByIssuerAndNumber(pending.getIssuer(), pending.getNumber())
                .orElseGet(() -> resolutionRepository.save(pending));
    }
}

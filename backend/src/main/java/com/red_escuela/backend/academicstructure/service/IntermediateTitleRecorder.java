package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.CreditsUsage;
import com.red_escuela.backend.academicstructure.dto.SaveIntermediateTitleRequest;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanIntermediateTitle;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.exception.IntermediateTitleNotFoundException;
import com.red_escuela.backend.academicstructure.exception.IntermediateTitleSubjectOutsidePlanException;
import com.red_escuela.backend.academicstructure.exception.IntermediateTitleWithoutRequirementsException;
import com.red_escuela.backend.academicstructure.exception.InvalidIntermediateTitleValidityException;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanIntermediateTitleRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class IntermediateTitleRecorder {

    private final CurriculumPlanEditPolicy editPolicy;
    private final CurriculumPlanIntermediateTitleRepository titleRepository;
    private final ProgramSubjectRepository programSubjectRepository;
    private final Clock clock;

    public IntermediateTitleRecorder(CurriculumPlanEditPolicy editPolicy,
                                     CurriculumPlanIntermediateTitleRepository titleRepository,
                                     ProgramSubjectRepository programSubjectRepository, Clock clock) {
        this.editPolicy = editPolicy;
        this.titleRepository = titleRepository;
        this.programSubjectRepository = programSubjectRepository;
        this.clock = clock;
    }

    @Transactional
    public Long create(Long planId, SaveIntermediateTitleRequest request) {
        CurriculumPlan plan = editPolicy.lockEditableStructureOf(planId);
        Set<Long> subjectIds = validatedSubjectIds(plan, request);
        return titleRepository.save(CurriculumPlanIntermediateTitle.define(plan, request.name(), request.validFrom(),
                request.validTo(), request.minCredits(), request.resolution(), subjectIds, LocalDateTime.now(clock))).getId();
    }

    @Transactional
    public void update(Long planId, Long titleId, SaveIntermediateTitleRequest request) {
        CurriculumPlan plan = editPolicy.lockEditableStructureOf(planId);
        CurriculumPlanIntermediateTitle title = requireTitle(planId, titleId);
        Set<Long> subjectIds = validatedSubjectIds(plan, request);
        title.redefine(request.name(), request.validFrom(), request.validTo(), request.minCredits(), request.resolution(),
                subjectIds, LocalDateTime.now(clock));
    }

    @Transactional
    public void deactivate(Long planId, Long titleId) {
        editPolicy.lockEditableStructureOf(planId);
        requireTitle(planId, titleId).deactivate(LocalDateTime.now(clock));
    }

    private CurriculumPlanIntermediateTitle requireTitle(Long planId, Long titleId) {
        return titleRepository.findByIdAndPlanIdAndActiveTrue(titleId, planId)
                .orElseThrow(() -> new IntermediateTitleNotFoundException(titleId));
    }

    private Set<Long> validatedSubjectIds(CurriculumPlan plan, SaveIntermediateTitleRequest request) {
        if (request.validTo() != null && request.validTo().isBefore(request.validFrom())) {
            throw new InvalidIntermediateTitleValidityException();
        }
        CreditsUsage.creditsOf(plan.isUsesCredits(), request.minCredits(), "minCredits");
        Set<Long> requested = new LinkedHashSet<>(request.programSubjectIds());
        if (requested.isEmpty() && request.minCredits() == null) {
            throw new IntermediateTitleWithoutRequirementsException();
        }
        Set<Long> planEntryIds = programSubjectRepository.findActiveByPlanId(plan.getId()).stream()
                .map(ProgramSubject::getId)
                .collect(Collectors.toSet());
        Set<Long> outside = requested.stream().filter(id -> !planEntryIds.contains(id))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        if (!outside.isEmpty()) {
            throw new IntermediateTitleSubjectOutsidePlanException(plan.getId(), outside);
        }
        return requested;
    }
}

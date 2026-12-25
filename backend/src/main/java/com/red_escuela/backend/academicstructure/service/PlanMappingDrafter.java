package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingProposals;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingRow;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingStatus;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanSubjectEntry;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanMapping;
import com.red_escuela.backend.academicstructure.exception.CurriculumPlanMappingDraftExistsException;
import com.red_escuela.backend.academicstructure.exception.CurriculumPlanMappingNotFoundException;
import com.red_escuela.backend.academicstructure.exception.CurriculumPlanMappingPlansMismatchException;
import com.red_escuela.backend.academicstructure.exception.CurriculumPlanMappingSubjectOutsidePlanException;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanMappingRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PlanMappingDrafter {

    private final CurriculumPlanMappingRepository mappingRepository;
    private final PlanMappingFactsReader factsReader;
    private final Clock clock;

    public PlanMappingDrafter(CurriculumPlanMappingRepository mappingRepository, PlanMappingFactsReader factsReader,
                              Clock clock) {
        this.mappingRepository = mappingRepository;
        this.factsReader = factsReader;
        this.clock = clock;
    }

    @Transactional
    public Long draft(Long fromPlanId, Long toPlanId) {
        requireImmediatePreviousVersion(factsReader.planOf(fromPlanId), factsReader.planOf(toPlanId));
        mappingRepository.findByFromPlanIdAndToPlanIdAndStatusIn(fromPlanId, toPlanId, PlanMappingStatus.openDraftStatuses())
                .ifPresent(existing -> {
                    throw new CurriculumPlanMappingDraftExistsException(fromPlanId, toPlanId);
                });
        List<PlanMappingRow> baseRows = mappingRepository
                .findByFromPlanIdAndToPlanIdAndStatus(fromPlanId, toPlanId, PlanMappingStatus.PUBLISHED)
                .map(CurriculumPlanMapping::rows)
                .orElse(List.of());
        int version = mappingRepository.findLastVersion(fromPlanId, toPlanId) + 1;
        List<PlanMappingRow> rows = proposalsFor(baseRows, fromPlanId, toPlanId);
        CurriculumPlanMapping mapping = CurriculumPlanMapping.draft(fromPlanId, toPlanId, version, rows,
                LocalDateTime.now(clock));
        return saveDraft(mapping).getId();
    }

    private CurriculumPlanMapping saveDraft(CurriculumPlanMapping mapping) {
        try {
            return mappingRepository.saveAndFlush(mapping);
        } catch (DataIntegrityViolationException exception) {
            throw new CurriculumPlanMappingDraftExistsException(mapping.getFromPlanId(), mapping.getToPlanId());
        }
    }

    @Transactional
    public void replaceRows(Long mappingId, List<PlanMappingRow> rows) {
        CurriculumPlanMapping mapping = lock(mappingId);
        mapping.requireDraft();
        requireSubjectsInTheirPlans(rows, mapping);
        mapping.replaceRows(rows);
        mappingRepository.saveAndFlush(mapping);
    }

    @Transactional
    public void refreshProposals(Long mappingId) {
        CurriculumPlanMapping mapping = lock(mappingId);
        mapping.replaceRows(proposalsFor(mapping.rows(), mapping.getFromPlanId(), mapping.getToPlanId()));
        mappingRepository.saveAndFlush(mapping);
    }

    private List<PlanMappingRow> proposalsFor(List<PlanMappingRow> baseRows, Long fromPlanId, Long toPlanId) {
        List<Long> fromSubjectIds = subjectIdsOf(fromPlanId);
        List<Long> toSubjectIds = subjectIdsOf(toPlanId);
        return PlanMappingProposals.reconcile(baseRows, fromSubjectIds, toSubjectIds);
    }

    private void requireSubjectsInTheirPlans(List<PlanMappingRow> rows, CurriculumPlanMapping mapping) {
        Set<Long> fromSubjects = Set.copyOf(subjectIdsOf(mapping.getFromPlanId()));
        Set<Long> toSubjects = Set.copyOf(subjectIdsOf(mapping.getToPlanId()));
        for (PlanMappingRow row : rows) {
            if (row.hasOrigin() && !fromSubjects.contains(row.fromSubjectId())) {
                throw new CurriculumPlanMappingSubjectOutsidePlanException(row.fromSubjectId(), mapping.getFromPlanId());
            }
            if (row.hasDestination() && !toSubjects.contains(row.toSubjectId())) {
                throw new CurriculumPlanMappingSubjectOutsidePlanException(row.toSubjectId(), mapping.getToPlanId());
            }
        }
    }

    private List<Long> subjectIdsOf(Long planId) {
        return factsReader.entriesOf(planId).stream().map(PlanSubjectEntry::subjectId).toList();
    }

    private CurriculumPlanMapping lock(Long mappingId) {
        return mappingRepository.findByIdForUpdate(mappingId)
                .orElseThrow(() -> new CurriculumPlanMappingNotFoundException(mappingId));
    }

    private void requireImmediatePreviousVersion(CurriculumPlan fromPlan, CurriculumPlan toPlan) {
        boolean immediatelyPrevious = factsReader.previousVersionOf(toPlan)
                .map(CurriculumPlan::getId)
                .filter(fromPlan.getId()::equals)
                .isPresent();
        if (!immediatelyPrevious) {
            throw new CurriculumPlanMappingPlansMismatchException(fromPlan.getId(), toPlan.getId());
        }
    }
}

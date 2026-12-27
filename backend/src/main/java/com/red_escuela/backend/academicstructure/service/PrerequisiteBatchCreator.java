package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.RequirementType;
import com.red_escuela.backend.academicstructure.domain.prerequisite.CurricularSlot;
import com.red_escuela.backend.academicstructure.domain.prerequisite.PrerequisiteGraph;
import com.red_escuela.backend.academicstructure.domain.prerequisite.PrerequisiteRejectionReason;
import com.red_escuela.backend.academicstructure.dto.AddPrerequisitesInBulkRequest;
import com.red_escuela.backend.academicstructure.dto.BulkPrerequisiteResponse;
import com.red_escuela.backend.academicstructure.dto.BulkPrerequisiteResponse.RejectedPrerequisite;
import com.red_escuela.backend.academicstructure.dto.BulkPrerequisiteResponse.SkippedPrerequisite;
import com.red_escuela.backend.academicstructure.dto.PrerequisiteResponse;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectPrerequisite;
import com.red_escuela.backend.academicstructure.exception.InvalidPrerequisiteException;
import com.red_escuela.backend.academicstructure.exception.PrerequisiteAlreadyExistsException;
import com.red_escuela.backend.academicstructure.exception.ProgramSubjectNotFoundException;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectPrerequisiteRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PrerequisiteBatchCreator {

    private final ProgramSubjectRepository programSubjectRepository;
    private final ProgramSubjectPrerequisiteRepository prerequisiteRepository;
    private final CurriculumPlanEditPolicy editPolicy;
    private final PrerequisiteHistoryRecorder historyRecorder;

    public PrerequisiteBatchCreator(ProgramSubjectRepository programSubjectRepository,
                                    ProgramSubjectPrerequisiteRepository prerequisiteRepository,
                                    CurriculumPlanEditPolicy editPolicy,
                                    PrerequisiteHistoryRecorder historyRecorder) {
        this.programSubjectRepository = programSubjectRepository;
        this.prerequisiteRepository = prerequisiteRepository;
        this.editPolicy = editPolicy;
        this.historyRecorder = historyRecorder;
    }

    @Transactional
    public BulkPrerequisiteResponse create(Long programSubjectId, AddPrerequisitesInBulkRequest request) {
        ProgramSubject target = findOrThrow(programSubjectId);
        PrerequisiteRequirementsResolver.resolve(request.requirementType(), request.examRequirementType(), request.promotionRequirementType());
        editPolicy.lockEditableStructureOf(target.getPlan().getId());
        List<ProgramSubject> candidates = candidatesOf(target, request);

        Set<Long> alreadyRequired = alreadyRequiredBy(target, request.requirementType());
        PrerequisiteGraph graph = graphOf(target.getPlan().getId());
        List<ProgramSubject> accepted = new ArrayList<>();
        List<SkippedPrerequisite> skipped = new ArrayList<>();
        List<RejectedPrerequisite> rejected = new ArrayList<>();
        for (ProgramSubject candidate : candidates) {
            if (alreadyRequired.contains(candidate.getId())) {
                skipped.add(new SkippedPrerequisite(candidate.getId(), candidate.getSubject().getName()));
                continue;
            }
            PrerequisiteRejectionReason reason = rejectionOf(target, candidate, graph);
            if (reason != null) {
                rejected.add(new RejectedPrerequisite(candidate.getId(), candidate.getSubject().getName(), reason));
                continue;
            }
            graph.addEdge(target.getId(), candidate.getId());
            accepted.add(candidate);
        }
        if (!rejected.isEmpty()) {
            return new BulkPrerequisiteResponse(List.of(), skipped, rejected);
        }
        List<PrerequisiteResponse> created = accepted.stream()
                .map(candidate -> persist(target, candidate, request))
                .map(PrerequisiteResponse::from)
                .toList();
        return new BulkPrerequisiteResponse(created, skipped, rejected);
    }

    private List<ProgramSubject> candidatesOf(ProgramSubject target, AddPrerequisitesInBulkRequest request) {
        boolean hasIds = request.prerequisiteProgramSubjectIds() != null && !request.prerequisiteProgramSubjectIds().isEmpty();
        boolean hasYear = request.curricularYear() != null;
        if (hasIds == hasYear) {
            throw new InvalidPrerequisiteException(
                    "Indicá materias previas o un año del plan, pero no ambas ni ninguna");
        }
        if (hasYear) {
            return programSubjectRepository.findActiveByPlanId(target.getPlan().getId()).stream()
                    .filter(candidate -> Objects.equals(candidate.getCurricularYear(), request.curricularYear()))
                    .filter(candidate -> !candidate.getId().equals(target.getId()))
                    .toList();
        }
        Set<Long> distinctIds = new LinkedHashSet<>(request.prerequisiteProgramSubjectIds());
        return distinctIds.stream().map(this::findOrThrow).toList();
    }

    private ProgramSubject findOrThrow(Long id) {
        return programSubjectRepository.findById(id).orElseThrow(() -> new ProgramSubjectNotFoundException(id));
    }

    private Set<Long> alreadyRequiredBy(ProgramSubject target, RequirementType requirementType) {
        return prerequisiteRepository.findByProgramSubjectId(target.getId()).stream()
                .filter(existing -> existing.getRequirementType() == requirementType)
                .map(existing -> existing.getPrerequisiteProgramSubject().getId())
                .collect(Collectors.toCollection(HashSet::new));
    }

    private PrerequisiteGraph graphOf(Long planId) {
        PrerequisiteGraph graph = new PrerequisiteGraph();
        prerequisiteRepository.findAllOfPlan(planId).forEach(existing ->
                graph.addEdge(existing.getProgramSubject().getId(), existing.getPrerequisiteProgramSubject().getId()));
        return graph;
    }

    private PrerequisiteRejectionReason rejectionOf(ProgramSubject target, ProgramSubject candidate, PrerequisiteGraph graph) {
        if (target.getId().equals(candidate.getId())) {
            return PrerequisiteRejectionReason.SAME_SUBJECT;
        }
        if (!target.getPlan().getId().equals(candidate.getPlan().getId())) {
            return PrerequisiteRejectionReason.OTHER_PLAN;
        }
        if (breaksChronology(target, candidate)) {
            return PrerequisiteRejectionReason.CHRONOLOGY;
        }
        if (graph.wouldCreateCycle(target.getId(), candidate.getId())) {
            return PrerequisiteRejectionReason.CYCLE;
        }
        return null;
    }

    private boolean breaksChronology(ProgramSubject target, ProgramSubject candidate) {
        CurricularSlot targetSlot = new CurricularSlot(target.getCurricularYear(), target.getCurricularTerm());
        CurricularSlot candidateSlot = new CurricularSlot(candidate.getCurricularYear(), candidate.getCurricularTerm());
        return targetSlot.isPlaced() && candidateSlot.isPlaced() && !candidateSlot.endsBeforeStartOf(targetSlot);
    }

    private ProgramSubjectPrerequisite persist(ProgramSubject target, ProgramSubject candidate,
                                               AddPrerequisitesInBulkRequest request) {
        ProgramSubjectPrerequisite prerequisite = new ProgramSubjectPrerequisite();
        prerequisite.setProgramSubject(target);
        prerequisite.setPrerequisiteProgramSubject(candidate);
        prerequisite.applyRequirements(PrerequisiteRequirementsResolver.resolve(
                request.requirementType(), request.examRequirementType(), request.promotionRequirementType()));
        prerequisite.setMinGrade(request.minGrade());
        prerequisite.setNotes(request.notes());
        ProgramSubjectPrerequisite saved;
        try {
            saved = prerequisiteRepository.saveAndFlush(prerequisite);
        } catch (DataIntegrityViolationException e) {
            throw new PrerequisiteAlreadyExistsException(target.getId(), candidate.getId());
        }
        historyRecorder.recordPrerequisiteCreated(saved);
        return saved;
    }
}

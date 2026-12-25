package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.PlanResolutionAssigner;
import com.red_escuela.backend.academicstructure.api.CurriculumPlanEnrollmentActivityPort;
import com.red_escuela.backend.academicstructure.domain.CurriculumPlanCreditsInsufficientException;
import com.red_escuela.backend.academicstructure.domain.CurriculumPlanNotFoundException;
import com.red_escuela.backend.academicstructure.domain.CurriculumPlanWithoutSubjectsException;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanCredits;
import com.red_escuela.backend.academicstructure.domain.InvalidCurriculumPlanDatesException;
import com.red_escuela.backend.academicstructure.domain.ProgramNotFoundException;
import com.red_escuela.backend.academicstructure.dto.ActivateCurriculumPlanRequest;
import com.red_escuela.backend.academicstructure.dto.CreateCurriculumPlanRequest;
import com.red_escuela.backend.academicstructure.dto.CreateProgramSubjectRequest;
import com.red_escuela.backend.academicstructure.dto.CurriculumPlanResponse;
import com.red_escuela.backend.academicstructure.dto.ExpireCurriculumPlanRequest;
import com.red_escuela.backend.academicstructure.dto.ProgramSubjectResponse;
import com.red_escuela.backend.academicstructure.dto.UpdateCurriculumPlanRequest;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanIntermediateTitle;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectCorequisite;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectPrerequisite;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanIntermediateTitleRepository;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectCorequisiteRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectPrerequisiteRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class CurriculumPlanService {

    private final ProgramRepository programRepository;
    private final CurriculumPlanRepository curriculumPlanRepository;
    private final ProgramSubjectRepository programSubjectRepository;
    private final ProgramSubjectPrerequisiteRepository prerequisiteRepository;
    private final ProgramSubjectCorequisiteRepository corequisiteRepository;
    private final CurriculumPlanEditPolicy editPolicy;
    private final ProgramSubjectService programSubjectService;
    private final CurriculumPlanEnrollmentActivityPort enrollmentActivityPort;
    private final CurriculumPlanIntermediateTitleRepository intermediateTitleRepository;
    private final PlanResolutionAssigner resolutionAssigner;
    private final PlanMappingDrafter planMappingDrafter;
    private final PlanMappingFactsReader planMappingFactsReader;
    private final Clock clock;

    public CurriculumPlanService(ProgramRepository programRepository,
                                 CurriculumPlanRepository curriculumPlanRepository,
                                 ProgramSubjectRepository programSubjectRepository,
                                 ProgramSubjectPrerequisiteRepository prerequisiteRepository,
                                 ProgramSubjectCorequisiteRepository corequisiteRepository,
                                 CurriculumPlanEditPolicy editPolicy,
                                 ProgramSubjectService programSubjectService,
                                 CurriculumPlanEnrollmentActivityPort enrollmentActivityPort,
                                 CurriculumPlanIntermediateTitleRepository intermediateTitleRepository,
                                 PlanResolutionAssigner resolutionAssigner,
                                 PlanMappingDrafter planMappingDrafter,
                                 PlanMappingFactsReader planMappingFactsReader,
                                 Clock clock) {
        this.programRepository = programRepository;
        this.curriculumPlanRepository = curriculumPlanRepository;
        this.programSubjectRepository = programSubjectRepository;
        this.prerequisiteRepository = prerequisiteRepository;
        this.corequisiteRepository = corequisiteRepository;
        this.editPolicy = editPolicy;
        this.programSubjectService = programSubjectService;
        this.enrollmentActivityPort = enrollmentActivityPort;
        this.intermediateTitleRepository = intermediateTitleRepository;
        this.resolutionAssigner = resolutionAssigner;
        this.planMappingDrafter = planMappingDrafter;
        this.planMappingFactsReader = planMappingFactsReader;
        this.clock = clock;
    }

    @Transactional
    public CurriculumPlanResponse createDraftVersion(Long programId, CreateCurriculumPlanRequest request) {
        Program program = programRepository.findByIdForUpdate(programId).orElseThrow(() -> new ProgramNotFoundException(programId));
        Optional<CurriculumPlan> source = Optional.ofNullable(request.copyFromPlanId())
                .map(id -> curriculumPlanRepository.findById(id).orElseThrow(() -> new CurriculumPlanNotFoundException(id)));
        source.ifPresent(plan -> requireSameProgram(plan, programId));
        boolean usesCredits = Optional.ofNullable(request.usesCredits()).or(() -> source.map(CurriculumPlan::isUsesCredits))
                .orElse(program.isUsesCredits());
        int versionNumber = curriculumPlanRepository.findLastVersionNumber(programId) + 1;
        CurriculumPlan draft = curriculumPlanRepository.save(resolutionAssigner.assign(CurriculumPlan.draftVersionOf(
                program,
                versionNumber,
                request.name(),
                request.validFrom(),
                Optional.ofNullable(request.totalYears()).or(() -> source.map(CurriculumPlan::getTotalYears)).orElse(null),
                creditsOfDraft(request, source, usesCredits),
                Optional.ofNullable(request.totalHoursRequired()).or(() -> source.map(CurriculumPlan::getTotalHoursRequired)).orElse(null),
                usesCredits),
                request.resolutionId(), programId, versionNumber, request.validFrom()));
        source.ifPresent(plan -> copyEntriesAndDraftMapping(plan, draft));
        return toResponse(draft);
    }

    private static Integer creditsOfDraft(CreateCurriculumPlanRequest request, Optional<CurriculumPlan> source,
                                          boolean usesCredits) {
        Optional<Integer> requested = Optional.ofNullable(request.totalCreditsRequired());
        if (!usesCredits) {
            return requested.orElse(null);
        }
        return requested.or(() -> source.map(CurriculumPlan::getTotalCreditsRequired)).orElse(null);
    }

    private void copyEntriesAndDraftMapping(CurriculumPlan source, CurriculumPlan draft) {
        copyEntries(source, draft);
        planMappingFactsReader.previousVersionOf(draft)
                .ifPresent(previous -> planMappingDrafter.draft(previous.getId(), draft.getId()));
    }

    private void requireSameProgram(CurriculumPlan source, Long programId) {
        if (!source.getProgram().getId().equals(programId)) {
            throw new CurriculumPlanNotFoundException(source.getId());
        }
    }

    private void copyEntries(CurriculumPlan source, CurriculumPlan draft) {
        Map<Long, ProgramSubject> copiesBySourceEntryId = new HashMap<>();
        List<ProgramSubject> sourceEntries = programSubjectRepository.findByPlanIdOrderById(source.getId());
        for (ProgramSubject entry : sourceEntries) {
            ProgramSubject copy = new ProgramSubject();
            copy.setProgram(draft.getProgram());
            copy.setPlan(draft);
            copy.setSubject(entry.getSubject());
            copy.setCredits(draft.isUsesCredits() ? entry.getCredits() : 0);
            copy.setElectiveGroup(entry.getElectiveGroup());
            copy.setCurricularYear(entry.getCurricularYear());
            copy.setCurricularTerm(entry.getCurricularTerm());
            copy.setSortOrder(entry.getSortOrder());
            copy.setStatus(entry.getStatus());
            copy.setSubjectRecurrence(entry.getSubjectRecurrence());
            copy.setCategory(entry.getCategory());
            copiesBySourceEntryId.put(entry.getId(), programSubjectRepository.save(copy));
        }
        for (ProgramSubject entry : sourceEntries) {
            for (ProgramSubjectPrerequisite prerequisite : prerequisiteRepository.findByProgramSubjectId(entry.getId())) {
                ProgramSubjectPrerequisite copy = new ProgramSubjectPrerequisite();
                copy.setProgramSubject(copiesBySourceEntryId.get(entry.getId()));
                copy.setPrerequisiteProgramSubject(copiesBySourceEntryId.get(prerequisite.getPrerequisiteProgramSubject().getId()));
                copy.setRequirementType(prerequisite.getRequirementType());
                copy.setMinGrade(prerequisite.getMinGrade());
                copy.setNotes(prerequisite.getNotes());
                prerequisiteRepository.save(copy);
            }
            for (ProgramSubjectCorequisite corequisite : corequisiteRepository.findByProgramSubjectId(entry.getId())) {
                ProgramSubjectCorequisite copy = new ProgramSubjectCorequisite();
                copy.setProgramSubject(copiesBySourceEntryId.get(entry.getId()));
                copy.setCorequisiteProgramSubject(copiesBySourceEntryId.get(corequisite.getCorequisiteProgramSubject().getId()));
                corequisiteRepository.save(copy);
            }
        }
        copyIntermediateTitles(source, draft, copiesBySourceEntryId);
    }

    private void copyIntermediateTitles(CurriculumPlan source, CurriculumPlan draft,
                                        Map<Long, ProgramSubject> copiesBySourceEntryId) {
        LocalDateTime now = LocalDateTime.now(clock);
        for (CurriculumPlanIntermediateTitle title : intermediateTitleRepository.findByPlanIdAndActiveTrueOrderById(source.getId())) {
            Set<Long> copiedEntryIds = new LinkedHashSet<>();
            for (Long sourceEntryId : title.getProgramSubjectIds()) {
                ProgramSubject copy = copiesBySourceEntryId.get(sourceEntryId);
                if (copy != null) {
                    copiedEntryIds.add(copy.getId());
                }
            }
            intermediateTitleRepository.save(CurriculumPlanIntermediateTitle.define(draft, title.getName(),
                    title.getValidFrom(), title.getValidTo(), title.getMinCredits(), title.getResolution(), copiedEntryIds, now));
        }
    }

    @Transactional
    public CurriculumPlanResponse update(Long planId, UpdateCurriculumPlanRequest request) {
        CurriculumPlan plan = curriculumPlanRepository.findByIdForUpdate(planId)
                .orElseThrow(() -> new CurriculumPlanNotFoundException(planId));
        if (request.changesTotals()) {
            editPolicy.lockEditableStructureOf(plan.getId());
            plan.changeTotals(request.totalYears(), request.totalCreditsRequired(), request.totalHoursRequired(),
                    request.usesCredits());
            adoptTotalsIfCurrent(plan);
        }
        Optional.ofNullable(request.name()).ifPresent(plan::setName);
        Optional.ofNullable(request.resolutionId()).ifPresent(resolutionId -> resolutionAssigner.assign(
                plan, resolutionId, plan.getProgram().getId(), plan.getVersionNumber(), plan.getValidFrom()));
        plan.reschedule(request.validFrom(), request.graduationDeadline());
        return toResponse(curriculumPlanRepository.save(plan));
    }

    @Transactional
    public CurriculumPlanResponse activate(Long planId, ActivateCurriculumPlanRequest request) {
        CurriculumPlan plan = curriculumPlanRepository.findByIdForUpdate(planId)
                .orElseThrow(() -> new CurriculumPlanNotFoundException(planId));
        programRepository.findByIdForUpdate(plan.getProgram().getId());
        plan.requireActivatable();
        if (programSubjectRepository.findByPlanIdOrderById(planId).isEmpty()) {
            throw new CurriculumPlanWithoutSubjectsException(planId);
        }
        requireEnoughCredits(plan);
        curriculumPlanRepository.findActiveByProgramId(plan.getProgram().getId()).ifPresent(previous -> {
            LocalDate expiresOn = Optional.ofNullable(request.previousExpiresOn())
                    .orElseGet(() -> plan.getValidFrom().minusDays(1));
            requireExpirationBeforeStartOf(plan, expiresOn);
            previous.expire(expiresOn, request.previousGraduationDeadline());
            curriculumPlanRepository.saveAndFlush(previous);
        });
        plan.activate();
        curriculumPlanRepository.saveAndFlush(plan);
        adoptTotalsIfCurrent(plan);
        return toResponse(plan);
    }

    private void requireEnoughCredits(CurriculumPlan plan) {
        if (!plan.isUsesCredits()) {
            return;
        }
        int availableCredits = programSubjectRepository.findActiveByPlanId(plan.getId()).stream().mapToInt(ProgramSubject::getCredits).sum();
        PlanCredits credits = new PlanCredits(plan.getTotalYears(), plan.getTotalCreditsRequired(), availableCredits);
        if (!credits.sufficient()) {
            throw new CurriculumPlanCreditsInsufficientException(plan.getId(), availableCredits, credits.requiredCredits());
        }
    }

    @Transactional
    public int adoptTotalsOfStartedPlans(LocalDate today) {
        Map<Long, CurriculumPlan> openPlanByProgramId = new LinkedHashMap<>();
        curriculumPlanRepository.findOpenCandidatesOn(today).stream()
                .filter(plan -> plan.isOpenForNewStudents(today))
                .forEach(plan -> openPlanByProgramId.putIfAbsent(plan.getProgram().getId(), plan));
        int adopted = 0;
        for (CurriculumPlan plan : openPlanByProgramId.values()) {
            Program program = programRepository.findByIdForUpdate(plan.getProgram().getId()).orElseThrow();
            if (!program.hasCurriculumTotalsOf(plan)) {
                program.adoptCurriculumTotals(plan);
                adopted++;
            }
        }
        return adopted;
    }

    @Transactional
    public CurriculumPlanResponse expire(Long planId, ExpireCurriculumPlanRequest request) {
        CurriculumPlan plan = curriculumPlanRepository.findByIdForUpdate(planId)
                .orElseThrow(() -> new CurriculumPlanNotFoundException(planId));
        plan.expire(request.expiresOn(), request.graduationDeadline());
        return toResponse(curriculumPlanRepository.save(plan));
    }

    @Transactional(readOnly = true)
    public CurriculumPlanResponse get(Long planId) {
        return toResponse(findOrThrow(planId));
    }

    @Transactional(readOnly = true)
    public List<CurriculumPlanResponse> listByProgram(Long programId) {
        List<CurriculumPlan> plans = curriculumPlanRepository.findByProgramIdOrderByVersionNumberAsc(programId);
        Map<Long, Integer> subjectCountsByPlanId = programSubjectRepository
                .countByPlanIds(plans.stream().map(CurriculumPlan::getId).toList()).stream()
                .collect(Collectors.toMap(ProgramSubjectRepository.PlanSubjectCount::getPlanId,
                        count -> (int) count.getSubjectCount()));
        return plans.stream()
                .map(plan -> toResponse(plan, subjectCountsByPlanId.getOrDefault(plan.getId(), 0)))
                .toList();
    }

    @Transactional
    public ProgramSubjectResponse addSubject(Long planId, CreateProgramSubjectRequest request) {
        return ProgramSubjectResponse.from(programSubjectService.addSubjectToPlan(planId, request));
    }

    @Transactional(readOnly = true)
    public List<ProgramSubjectResponse> listSubjects(Long planId) {
        return programSubjectService.listByPlan(planId).stream().map(ProgramSubjectResponse::from).toList();
    }

    private void requireExpirationBeforeStartOf(CurriculumPlan activating, LocalDate previousExpiresOn) {
        if (!previousExpiresOn.isBefore(activating.getValidFrom())) {
            throw new InvalidCurriculumPlanDatesException("el vencimiento de la versión anterior debe ser anterior al inicio de la nueva");
        }
    }

    private CurriculumPlanResponse toResponse(CurriculumPlan plan) {
        return toResponse(plan, programSubjectRepository.countByPlanId(plan.getId()));
    }

    private CurriculumPlanResponse toResponse(CurriculumPlan plan, int subjectCount) {
        int enrolledStudentCount = plan.isDraft() ? 0 : enrollmentActivityPort.countEnrolledStudentsInPlan(plan.getId());
        return CurriculumPlanResponse.from(plan, enrolledStudentCount, subjectCount);
    }

    private void adoptTotalsIfCurrent(CurriculumPlan plan) {
        curriculumPlanRepository.findCurrentByProgramId(plan.getProgram().getId(), LocalDate.now(clock))
                .filter(current -> current.getId().equals(plan.getId()))
                .ifPresent(current -> plan.getProgram().adoptCurriculumTotals(plan));
    }

    private CurriculumPlan findOrThrow(Long planId) {
        return curriculumPlanRepository.findById(planId).orElseThrow(() -> new CurriculumPlanNotFoundException(planId));
    }
}

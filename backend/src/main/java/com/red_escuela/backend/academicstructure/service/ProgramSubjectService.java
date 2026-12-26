package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.CurrentCurriculumPlanProvider;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.academicstructure.dto.AddCorequisiteRequest;
import com.red_escuela.backend.academicstructure.dto.AddPrerequisiteRequest;
import com.red_escuela.backend.academicstructure.domain.CreditsUsage;
import com.red_escuela.backend.shared.exception.RequestFieldRequiredException;
import com.red_escuela.backend.academicstructure.dto.CreateProgramSubjectRequest;
import com.red_escuela.backend.academicstructure.dto.UpdateProgramSubjectRequest;
import com.red_escuela.backend.academicstructure.domain.PlanEditMode;
import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import com.red_escuela.backend.academicstructure.domain.prerequisite.CurricularSlot;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.ElectiveGroup;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectCategory;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectCorequisite;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectPrerequisite;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.exception.CircularPrerequisiteException;
import com.red_escuela.backend.academicstructure.exception.CorequisiteAlreadyExistsException;
import com.red_escuela.backend.academicstructure.exception.CorequisiteNotFoundException;
import com.red_escuela.backend.academicstructure.domain.CurriculumPlanNotFoundException;
import com.red_escuela.backend.academicstructure.exception.ElectiveGroupNotAssignedException;
import com.red_escuela.backend.academicstructure.exception.ElectiveGroupNotFoundException;
import com.red_escuela.backend.academicstructure.exception.InvalidCorequisiteException;
import com.red_escuela.backend.academicstructure.exception.InvalidPrerequisiteException;
import com.red_escuela.backend.academicstructure.exception.InvalidProgramSubjectCategoryException;
import com.red_escuela.backend.academicstructure.exception.PrerequisiteAlreadyExistsException;
import com.red_escuela.backend.academicstructure.exception.SubjectIsPrerequisiteOfActiveSubjectException;
import com.red_escuela.backend.academicstructure.domain.ProgramNotFoundException;
import com.red_escuela.backend.academicstructure.exception.ProgramSubjectAlreadyExistsException;
import com.red_escuela.backend.academicstructure.exception.PrerequisiteNotFoundException;
import com.red_escuela.backend.academicstructure.exception.ProgramSubjectNotFoundException;
import com.red_escuela.backend.academicstructure.api.SubjectNotFoundException;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import com.red_escuela.backend.academicstructure.repository.ElectiveGroupRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramElectiveGroupRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectCorequisiteRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectPrerequisiteRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class ProgramSubjectService {
    private final ProgramSubjectRepository programSubjectRepository;
    private final ProgramRepository programRepository;
    private final SubjectRepository subjectRepository;
    private final ElectiveGroupRepository electiveGroupRepository;
    private final ProgramElectiveGroupRepository programElectiveGroupRepository;
    private final ProgramSubjectPrerequisiteRepository prerequisiteRepository;
    private final ProgramSubjectCorequisiteRepository corequisiteRepository;
    private final CurriculumPlanRepository curriculumPlanRepository;
    private final CurrentCurriculumPlanProvider currentPlanProvider;
    private final CurriculumPlanEditPolicy editPolicy;
    private final PrerequisiteHistoryRecorder historyRecorder;

    public ProgramSubjectService(
            ProgramSubjectRepository programSubjectRepository,
            ProgramRepository programRepository,
            SubjectRepository subjectRepository,
            ElectiveGroupRepository electiveGroupRepository,
            ProgramElectiveGroupRepository programElectiveGroupRepository,
            ProgramSubjectPrerequisiteRepository prerequisiteRepository,
            ProgramSubjectCorequisiteRepository corequisiteRepository,
            CurriculumPlanRepository curriculumPlanRepository,
            CurrentCurriculumPlanProvider currentPlanProvider,
            CurriculumPlanEditPolicy editPolicy,
            PrerequisiteHistoryRecorder historyRecorder) {
        this.programSubjectRepository = programSubjectRepository;
        this.programRepository = programRepository;
        this.subjectRepository = subjectRepository;
        this.electiveGroupRepository = electiveGroupRepository;
        this.programElectiveGroupRepository = programElectiveGroupRepository;
        this.prerequisiteRepository = prerequisiteRepository;
        this.corequisiteRepository = corequisiteRepository;
        this.curriculumPlanRepository = curriculumPlanRepository;
        this.currentPlanProvider = currentPlanProvider;
        this.editPolicy = editPolicy;
        this.historyRecorder = historyRecorder;
    }

    @Transactional
    public ProgramSubject addSubject(Long programId, CreateProgramSubjectRequest request) {
        Program program = programRepository.findById(programId)
                .orElseThrow(() -> new ProgramNotFoundException(programId));
        return addSubjectTo(currentPlanProvider.currentPlanOf(program), request, PlanEditMode.REGULAR);
    }

    @Transactional
    public ProgramSubject addSubjectToPlan(Long planId, CreateProgramSubjectRequest request) {
        return addSubjectToPlan(planId, request, PlanEditMode.REGULAR);
    }

    @Transactional
    public ProgramSubject addSubjectToPlan(Long planId, CreateProgramSubjectRequest request, PlanEditMode mode) {
        return addSubjectTo(findPlanOrThrow(planId), request, mode);
    }

    private ProgramSubject addSubjectTo(CurriculumPlan plan, CreateProgramSubjectRequest request, PlanEditMode mode) {
        plan = editPolicy.lockEditableStructureOf(plan.getId(), mode);
        Program program = plan.getProgram();
        Long programId = program.getId();
        Subject subject = subjectRepository.findById(request.subjectId())
                .orElseThrow(() -> new SubjectNotFoundException(request.subjectId()));
        subject.requireAssignableToPlan();

        if (programSubjectRepository.findByPlanIdAndSubjectId(plan.getId(), request.subjectId()).isPresent()) {
            throw new ProgramSubjectAlreadyExistsException(programId, request.subjectId());
        }

        ElectiveGroup electiveGroup = null;
        if (request.electiveGroupId() != null) {
            electiveGroup = electiveGroupRepository.findById(request.electiveGroupId())
                    .orElseThrow(() -> new ElectiveGroupNotFoundException(request.electiveGroupId()));
            programElectiveGroupRepository.findByProgramIdAndElectiveGroupId(programId, request.electiveGroupId())
                    .orElseThrow(() -> new ElectiveGroupNotAssignedException(programId, request.electiveGroupId()));
        }

        validateCategoryInvariants(request.category(), request.curricularYear(), request.curricularTerm(), request.electiveGroupId());
        program.requireCurricularYearWithinDuration(request.curricularYear());

        ProgramSubject programSubject = new ProgramSubject();
        programSubject.setProgram(program);
        programSubject.setPlan(plan);
        programSubject.setSubject(subject);
        programSubject.setCategory(request.category());
        programSubject.setCurricularYear(request.curricularYear());
        programSubject.setCurricularTerm(request.curricularTerm());
        programSubject.setCredits(creditsOfNewEntry(plan, request));
        programSubject.setSubjectRecurrence(request.subjectRecurrence());
        programSubject.setSortOrder(request.sortOrder());
        programSubject.setElectiveGroup(electiveGroup);
        programSubject.setStatus(StatusType.ACTIVE);

        try {
            return programSubjectRepository.saveAndFlush(programSubject);
        } catch (DataIntegrityViolationException e) {
            throw new ProgramSubjectAlreadyExistsException(programId, request.subjectId());
        }
    }

    private static int creditsOfNewEntry(CurriculumPlan plan, CreateProgramSubjectRequest request) {
        if (plan.isUsesCredits() && request.credits() == null) {
            throw new RequestFieldRequiredException("credits es obligatorio cuando la carrera usa créditos");
        }
        return CreditsUsage.creditsOf(plan.isUsesCredits(), request.credits(), "credits");
    }

    @Transactional
    public ProgramSubject update(Long id, UpdateProgramSubjectRequest request) {
        return update(id, request, PlanEditMode.REGULAR);
    }

    @Transactional
    public ProgramSubject update(Long id, UpdateProgramSubjectRequest request, PlanEditMode mode) {
        ProgramSubject programSubject = findOrThrow(id);
        editPolicy.lockEditableStructureOf(programSubject.getPlan().getId(), mode);

        if (request.curricularYear() != null) {
            programSubject.getProgram().requireCurricularYearWithinDuration(request.curricularYear());
            programSubject.setCurricularYear(request.curricularYear());
        }
        if (request.curricularTerm() != null) {
            programSubject.setCurricularTerm(request.curricularTerm());
        }
        if (request.credits() != null) {
            programSubject.setCredits(CreditsUsage.creditsOf(programSubject.getPlan().isUsesCredits(),
                    request.credits(), "credits"));
        }
        if (request.subjectRecurrence() != null) {
            programSubject.setSubjectRecurrence(request.subjectRecurrence());
        }
        if (request.sortOrder() != null) {
            programSubject.setSortOrder(request.sortOrder());
        }
        requireChronologyKeptWithPrerequisites(programSubject);
        if (request.electiveGroupId() != null) {
            Long programId = programSubject.getProgram().getId();
            ElectiveGroup electiveGroup = electiveGroupRepository.findById(request.electiveGroupId())
                    .orElseThrow(() -> new ElectiveGroupNotFoundException(request.electiveGroupId()));
            programElectiveGroupRepository.findByProgramIdAndElectiveGroupId(programId, request.electiveGroupId())
                    .orElseThrow(() -> new ElectiveGroupNotAssignedException(programId, request.electiveGroupId()));
            programSubject.setElectiveGroup(electiveGroup);
        }

        return programSubjectRepository.save(programSubject);
    }

    public List<ProgramSubject> listByProgram(Long programId, StatusType status) {
        return currentPlanProvider.findCurrentPlanOf(programId)
                .map(plan -> status == null
                        ? programSubjectRepository.findByPlanIdOrderById(plan.getId())
                        : programSubjectRepository.findByPlanIdAndStatusOrderById(plan.getId(), status))
                .orElseGet(List::of);
    }

    public List<ProgramSubject> listByPlan(Long planId) {
        findPlanOrThrow(planId);
        return programSubjectRepository.findByPlanIdOrderById(planId);
    }

    public ProgramSubject get(Long id) {
        return findOrThrow(id);
    }

    @Transactional
    public void deactivate(Long id) {
        deactivate(id, PlanEditMode.REGULAR);
    }

    @Transactional
    public void deactivate(Long id, PlanEditMode mode) {
        ProgramSubject programSubject = findOrThrow(id);
        editPolicy.lockEditableStructureOf(programSubject.getPlan().getId(), mode);
        requireNoActiveDependents(programSubject);
        programSubject.setStatus(StatusType.INACTIVE);
        programSubjectRepository.save(programSubject);
    }

    @Transactional
    public void reactivate(Long id) {
        ProgramSubject programSubject = findOrThrow(id);
        editPolicy.lockEditableStructureOf(programSubject.getPlan().getId());
        programSubject.setStatus(StatusType.ACTIVE);
        programSubjectRepository.save(programSubject);
    }

    @Transactional
    public ProgramSubjectPrerequisite addPrerequisite(Long programSubjectId, AddPrerequisiteRequest request) {
        return addPrerequisite(programSubjectId, request, PlanEditMode.REGULAR);
    }

    @Transactional
    public ProgramSubjectPrerequisite addPrerequisite(Long programSubjectId, AddPrerequisiteRequest request, PlanEditMode mode) {
        ProgramSubject objetivo = findOrThrow(programSubjectId);
        ProgramSubject prerequisitePropuesto = findOrThrow(request.prerequisiteProgramSubjectId());
        editPolicy.lockEditableStructureOf(objetivo.getPlan().getId(), mode);

        if (objetivo.getId().equals(prerequisitePropuesto.getId())) {
            throw new InvalidPrerequisiteException("Una materia no puede ser prerrequisito de sí misma");
        }
        if (!objetivo.getPlan().getId().equals(prerequisitePropuesto.getPlan().getId())) {
            throw new InvalidPrerequisiteException(
                    "Las correlatividades solo pueden darse entre materias del mismo plan de estudios");
        }
        validateChronologicalOrder(objetivo, prerequisitePropuesto);
        if (prerequisiteRepository.existsByProgramSubjectIdAndPrerequisiteProgramSubjectIdAndRequirementType(
                objetivo.getId(), prerequisitePropuesto.getId(), request.requirementType())) {
            throw new PrerequisiteAlreadyExistsException(objetivo.getId(), prerequisitePropuesto.getId());
        }
        if (seCreariaUnCiclo(objetivo.getId(), prerequisitePropuesto.getId())) {
            throw new CircularPrerequisiteException(objetivo.getId(), prerequisitePropuesto.getId());
        }

        ProgramSubjectPrerequisite prerequisite = new ProgramSubjectPrerequisite();
        prerequisite.setProgramSubject(objetivo);
        prerequisite.setPrerequisiteProgramSubject(prerequisitePropuesto);
        prerequisite.applyRequirements(PrerequisiteRequirementsResolver.resolve(
                request.requirementType(), request.examRequirementType(), request.promotionRequirementType()));
        prerequisite.setMinGrade(Grade.ofNullable(request.minGrade()));
        prerequisite.setNotes(request.notes());

        ProgramSubjectPrerequisite saved;
        try {
            saved = prerequisiteRepository.saveAndFlush(prerequisite);
        } catch (DataIntegrityViolationException e) {
            throw new PrerequisiteAlreadyExistsException(objetivo.getId(), prerequisitePropuesto.getId());
        }
        historyRecorder.recordPrerequisiteCreated(saved);
        return saved;
    }

    private void requireChronologyKeptWithPrerequisites(ProgramSubject subject) {
        for (ProgramSubjectPrerequisite own : prerequisiteRepository.findByProgramSubjectId(subject.getId())) {
            validateChronologicalOrder(subject, own.getPrerequisiteProgramSubject());
        }
        for (ProgramSubjectPrerequisite dependent : prerequisiteRepository.findByPrerequisiteProgramSubjectId(subject.getId())) {
            validateChronologicalOrder(dependent.getProgramSubject(), subject);
        }
    }

    private void requireNoActiveDependents(ProgramSubject subject) {
        for (ProgramSubjectPrerequisite dependent : prerequisiteRepository.findByPrerequisiteProgramSubjectId(subject.getId())) {
            if (dependent.getProgramSubject().getStatus() == StatusType.ACTIVE) {
                throw new SubjectIsPrerequisiteOfActiveSubjectException(subject.getId(),
                        dependent.getProgramSubject().getSubject().getName());
            }
        }
    }

    private void validateChronologicalOrder(ProgramSubject objetivo, ProgramSubject prerequisito) {
        CurricularSlot targetSlot = new CurricularSlot(objetivo.getCurricularYear(), objetivo.getCurricularTerm());
        CurricularSlot prerequisiteSlot = new CurricularSlot(prerequisito.getCurricularYear(), prerequisito.getCurricularTerm());
        if (!targetSlot.isPlaced() || !prerequisiteSlot.isPlaced()) {
            return;
        }
        if (!prerequisiteSlot.endsBeforeStartOf(targetSlot)) {
            throw new InvalidPrerequisiteException(
                    "\"" + prerequisito.getSubject().getName() + "\" no puede ser correlativa de \""
                            + objetivo.getSubject().getName()
                            + "\": tiene que cursarse y terminar antes de que empiece, no puede compartir "
                            + "cuatrimestre ni año de cursada con ella");
        }
    }

    private boolean seCreariaUnCiclo(Long programSubjectObjetivoId, Long prerequisitePropuestoId) {
        Set<Long> visitados = new HashSet<>();
        Deque<Long> pila = new ArrayDeque<>();
        pila.push(prerequisitePropuestoId);

        while (!pila.isEmpty()) {
            Long actual = pila.pop();
            if (actual.equals(programSubjectObjetivoId)) {
                return true;
            }
            if (!visitados.add(actual)) {
                continue;
            }
            for (ProgramSubjectPrerequisite req : prerequisiteRepository.findByProgramSubjectId(actual)) {
                pila.push(req.getPrerequisiteProgramSubject().getId());
            }
        }
        return false;
    }

    public List<ProgramSubjectPrerequisite> listPrerequisites(Long programSubjectId) {
        return prerequisiteRepository.findByProgramSubjectId(programSubjectId);
    }

    @Transactional
    public void removePrerequisite(Long prerequisiteId) {
        removePrerequisite(prerequisiteId, PlanEditMode.REGULAR);
    }

    @Transactional
    public void removePrerequisite(Long prerequisiteId, PlanEditMode mode) {
        ProgramSubjectPrerequisite prerequisite = prerequisiteRepository.findById(prerequisiteId)
                .orElseThrow(() -> new PrerequisiteNotFoundException(prerequisiteId));
        editPolicy.lockEditableStructureOf(prerequisite.getProgramSubject().getPlan().getId(), mode);
        historyRecorder.recordPrerequisiteRemoved(prerequisite);
        prerequisiteRepository.delete(prerequisite);
    }

    private void validateCategoryInvariants(ProgramSubjectCategory category,
            Integer curricularYear, CurricularTerm curricularTerm, Long electiveGroupId) {
        switch (category) {
            case MANDATORY -> {
                if (curricularYear == null || curricularTerm == null) {
                    throw new InvalidProgramSubjectCategoryException(
                            "MANDATORY requires curricularYear and curricularTerm");
                }
            }
            case ELECTIVE -> {
                if (electiveGroupId == null) {
                    throw new InvalidProgramSubjectCategoryException(
                            "ELECTIVE requires electiveGroupId");
                }
            }
            case ADDITIONAL_MANDATORY -> {
                if (curricularYear != null || curricularTerm != null) {
                    throw new InvalidProgramSubjectCategoryException(
                            "ADDITIONAL_MANDATORY must not have curricularYear or curricularTerm");
                }
            }
        }
    }

    @Transactional
    public ProgramSubjectCorequisite addCorequisite(Long programSubjectId, AddCorequisiteRequest request) {
        return addCorequisite(programSubjectId, request, PlanEditMode.REGULAR);
    }

    @Transactional
    public ProgramSubjectCorequisite addCorequisite(Long programSubjectId, AddCorequisiteRequest request, PlanEditMode mode) {
        ProgramSubject subject = findOrThrow(programSubjectId);
        ProgramSubject corequisite = findOrThrow(request.corequisiteProgramSubjectId());
        editPolicy.lockEditableStructureOf(subject.getPlan().getId(), mode);

        if (subject.getId().equals(corequisite.getId())) {
            throw new InvalidCorequisiteException("Una materia no puede ser co-requisito de sí misma");
        }
        if (!subject.getPlan().getId().equals(corequisite.getPlan().getId())) {
            throw new InvalidCorequisiteException(
                    "Los co-requisitos solo pueden darse entre materias del mismo plan de estudios");
        }
        if (corequisiteRepository.existsByProgramSubjectIdAndCorequisiteProgramSubjectId(
                subject.getId(), corequisite.getId())) {
            throw new CorequisiteAlreadyExistsException(subject.getId(), corequisite.getId());
        }

        ProgramSubjectCorequisite link = new ProgramSubjectCorequisite();
        link.setProgramSubject(subject);
        link.setCorequisiteProgramSubject(corequisite);

        ProgramSubjectCorequisite saved;
        try {
            saved = corequisiteRepository.saveAndFlush(link);
        } catch (DataIntegrityViolationException e) {
            throw new CorequisiteAlreadyExistsException(subject.getId(), corequisite.getId());
        }
        historyRecorder.recordCorequisiteCreated(saved);
        return saved;
    }

    public List<ProgramSubjectCorequisite> listCorequisites(Long programSubjectId) {
        return corequisiteRepository.findByProgramSubjectId(programSubjectId);
    }

    @Transactional
    public void removeCorequisite(Long corequisiteId) {
        removeCorequisite(corequisiteId, PlanEditMode.REGULAR);
    }

    @Transactional
    public void removeCorequisite(Long corequisiteId, PlanEditMode mode) {
        ProgramSubjectCorequisite link = corequisiteRepository.findById(corequisiteId)
                .orElseThrow(() -> new CorequisiteNotFoundException(corequisiteId));
        editPolicy.lockEditableStructureOf(link.getProgramSubject().getPlan().getId(), mode);
        historyRecorder.recordCorequisiteRemoved(link);
        corequisiteRepository.delete(link);
    }

    private CurriculumPlan findPlanOrThrow(Long planId) {
        return curriculumPlanRepository.findById(planId).orElseThrow(() -> new CurriculumPlanNotFoundException(planId));
    }

    private ProgramSubject findOrThrow(Long id) {
        return programSubjectRepository.findById(id)
                .orElseThrow(() -> new ProgramSubjectNotFoundException(id));
    }
}

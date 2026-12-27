package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.PlanEditMode;
import com.red_escuela.backend.academicstructure.dto.AddCorequisiteRequest;
import com.red_escuela.backend.academicstructure.dto.AddPrerequisiteRequest;
import com.red_escuela.backend.academicstructure.dto.AssignElectiveGroupRequest;
import com.red_escuela.backend.academicstructure.dto.PlanCorrectionRequest;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectCorequisite;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectPrerequisite;
import com.red_escuela.backend.academicstructure.exception.CorequisiteNotFoundException;
import com.red_escuela.backend.academicstructure.exception.ElectiveGroupNotFoundException;
import com.red_escuela.backend.academicstructure.domain.CurriculumPlanNotFoundException;
import com.red_escuela.backend.academicstructure.exception.PlanCorrectionInvalidException;
import com.red_escuela.backend.academicstructure.exception.PrerequisiteNotFoundException;
import com.red_escuela.backend.academicstructure.exception.ProgramSubjectNotFoundException;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramElectiveGroupRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectCorequisiteRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectPrerequisiteRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository;
import com.red_escuela.backend.shared.domain.Grade;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class PlanCorrectionApplier {

    private final ProgramSubjectService programSubjectService;
    private final ProgramSubjectRepository programSubjectRepository;
    private final ProgramSubjectPrerequisiteRepository prerequisiteRepository;
    private final ProgramSubjectCorequisiteRepository corequisiteRepository;
    private final ElectiveGroupService electiveGroupService;
    private final ProgramElectiveGroupRepository programElectiveGroupRepository;
    private final CurriculumPlanRepository curriculumPlanRepository;

    public PlanCorrectionApplier(ProgramSubjectService programSubjectService,
            ProgramSubjectRepository programSubjectRepository,
            ProgramSubjectPrerequisiteRepository prerequisiteRepository,
            ProgramSubjectCorequisiteRepository corequisiteRepository,
            ElectiveGroupService electiveGroupService,
            ProgramElectiveGroupRepository programElectiveGroupRepository,
            CurriculumPlanRepository curriculumPlanRepository) {
        this.programSubjectService = programSubjectService;
        this.programSubjectRepository = programSubjectRepository;
        this.prerequisiteRepository = prerequisiteRepository;
        this.corequisiteRepository = corequisiteRepository;
        this.electiveGroupService = electiveGroupService;
        this.programElectiveGroupRepository = programElectiveGroupRepository;
        this.curriculumPlanRepository = curriculumPlanRepository;
    }

    @Transactional
    public void apply(Long planId, PlanCorrectionRequest request) {
        switch (request.type()) {
            case REMOVE_PREREQUISITE -> removePrerequisite(planId, request);
            case ADD_PREREQUISITE -> addPrerequisite(planId, request);
            case REMOVE_COREQUISITE -> removeCorequisite(planId, request);
            case ADD_COREQUISITE -> addCorequisite(planId, request);
            case UPDATE_SUBJECT -> updateSubject(planId, request);
            case ADD_SUBJECT -> addSubject(planId, request);
            case DEACTIVATE_SUBJECT -> deactivateSubject(planId, request);
            case UPDATE_ELECTIVE_RANGE -> updateElectiveRange(planId, request);
        }
    }

    private void removePrerequisite(Long planId, PlanCorrectionRequest request) {
        Long prerequisiteId = required(request.targetId(), "targetId");
        ProgramSubjectPrerequisite prerequisite = prerequisiteRepository.findById(prerequisiteId)
                .orElseThrow(() -> new PrerequisiteNotFoundException(prerequisiteId));
        requireInPlan(planId, prerequisite.getProgramSubject());
        programSubjectService.removePrerequisite(prerequisiteId, PlanEditMode.CORRECTION);
    }

    private void addPrerequisite(Long planId, PlanCorrectionRequest request) {
        ProgramSubject subject = subjectInPlan(planId, request.targetId(), "targetId");
        ProgramSubject prerequisiteSubject = subjectInPlan(planId, request.relatedProgramSubjectId(),
                "relatedProgramSubjectId");
        AddPrerequisiteRequest addRequest = new AddPrerequisiteRequest(prerequisiteSubject.getId(),
                required(request.requirementType(), "requirementType"), null, null, Grade.valueOrNull(request.minGrade()),
                request.notes());
        programSubjectService.addPrerequisite(subject.getId(), addRequest, PlanEditMode.CORRECTION);
    }

    private void removeCorequisite(Long planId, PlanCorrectionRequest request) {
        Long corequisiteId = required(request.targetId(), "targetId");
        ProgramSubjectCorequisite corequisite = corequisiteRepository.findById(corequisiteId)
                .orElseThrow(() -> new CorequisiteNotFoundException(corequisiteId));
        requireInPlan(planId, corequisite.getProgramSubject());
        programSubjectService.removeCorequisite(corequisiteId, PlanEditMode.CORRECTION);
    }

    private void addCorequisite(Long planId, PlanCorrectionRequest request) {
        ProgramSubject subject = subjectInPlan(planId, request.targetId(), "targetId");
        ProgramSubject corequisiteSubject = subjectInPlan(planId, request.relatedProgramSubjectId(),
                "relatedProgramSubjectId");
        programSubjectService.addCorequisite(subject.getId(), new AddCorequisiteRequest(corequisiteSubject.getId()),
                PlanEditMode.CORRECTION);
    }

    private void updateSubject(Long planId, PlanCorrectionRequest request) {
        ProgramSubject subject = subjectInPlan(planId, request.targetId(), "targetId");
        programSubjectService.update(subject.getId(), required(request.subjectChange(), "subjectChange"),
                PlanEditMode.CORRECTION);
    }

    private void addSubject(Long planId, PlanCorrectionRequest request) {
        programSubjectService.addSubjectToPlan(planId, required(request.newSubject(), "newSubject"),
                PlanEditMode.CORRECTION);
    }

    private void deactivateSubject(Long planId, PlanCorrectionRequest request) {
        ProgramSubject subject = subjectInPlan(planId, request.targetId(), "targetId");
        programSubjectService.deactivate(subject.getId(), PlanEditMode.CORRECTION);
    }

    private void updateElectiveRange(Long planId, PlanCorrectionRequest request) {
        Long electiveGroupId = required(request.targetId(), "targetId");
        Integer minRequired = required(request.minRequired(), "minRequired");
        Integer maxAllowed = required(request.maxAllowed(), "maxAllowed");
        CurriculumPlan plan = curriculumPlanRepository.findById(planId)
                .orElseThrow(() -> new CurriculumPlanNotFoundException(planId));
        Long programId = plan.getProgram().getId();
        programElectiveGroupRepository.findByProgramIdAndElectiveGroupId(programId, electiveGroupId)
                .orElseThrow(() -> new ElectiveGroupNotFoundException(electiveGroupId));
        electiveGroupService.assignToProgram(programId,
                new AssignElectiveGroupRequest(electiveGroupId, minRequired, maxAllowed), PlanEditMode.CORRECTION);
    }

    private ProgramSubject subjectInPlan(Long planId, Long programSubjectId, String field) {
        Long requiredId = required(programSubjectId, field);
        ProgramSubject subject = programSubjectRepository.findById(requiredId)
                .orElseThrow(() -> new ProgramSubjectNotFoundException(requiredId));
        requireInPlan(planId, subject);
        return subject;
    }

    private void requireInPlan(Long planId, ProgramSubject subject) {
        if (!subject.getPlan().getId().equals(planId)) {
            throw PlanCorrectionInvalidException.targetOutsidePlan(subject.getId(), planId);
        }
    }

    private <T> T required(T value, String field) {
        if (value == null) {
            throw PlanCorrectionInvalidException.missingField(field);
        }
        return value;
    }
}

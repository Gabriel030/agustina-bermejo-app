package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.CurriculumPlanEnrollmentActivityPort;
import com.red_escuela.backend.academicstructure.api.SubjectStudentActivity;
import com.red_escuela.backend.academicstructure.domain.CurriculumPlanNotFoundException;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanCredits;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingFacts;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingRow;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanPrerequisite;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanSubjectEntry;
import com.red_escuela.backend.academicstructure.domain.planmapping.SubjectActivity;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectPrerequisite;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectCorequisiteRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectPrerequisiteRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PlanMappingFactsReader {

    private final CurriculumPlanRepository curriculumPlanRepository;
    private final ProgramSubjectRepository programSubjectRepository;
    private final ProgramSubjectPrerequisiteRepository prerequisiteRepository;
    private final ProgramSubjectCorequisiteRepository corequisiteRepository;
    private final CurriculumPlanEnrollmentActivityPort enrollmentActivityPort;

    public PlanMappingFactsReader(CurriculumPlanRepository curriculumPlanRepository,
                                  ProgramSubjectRepository programSubjectRepository,
                                  ProgramSubjectPrerequisiteRepository prerequisiteRepository,
                                  ProgramSubjectCorequisiteRepository corequisiteRepository,
                                  CurriculumPlanEnrollmentActivityPort enrollmentActivityPort) {
        this.curriculumPlanRepository = curriculumPlanRepository;
        this.programSubjectRepository = programSubjectRepository;
        this.prerequisiteRepository = prerequisiteRepository;
        this.corequisiteRepository = corequisiteRepository;
        this.enrollmentActivityPort = enrollmentActivityPort;
    }

    public CurriculumPlan planOf(Long planId) {
        return curriculumPlanRepository.findById(planId).orElseThrow(() -> new CurriculumPlanNotFoundException(planId));
    }

    public Optional<CurriculumPlan> previousVersionOf(CurriculumPlan plan) {
        return curriculumPlanRepository.findByProgramIdOrderByVersionNumberAsc(plan.getProgram().getId()).stream()
                .filter(candidate -> candidate.getVersionNumber() < plan.getVersionNumber())
                .reduce((earlier, later) -> later);
    }

    public List<PlanSubjectEntry> entriesOf(Long planId) {
        return programSubjectRepository.findActiveByPlanId(planId).stream().map(this::entryOf).toList();
    }

    public PlanCredits creditsOf(CurriculumPlan plan, List<PlanSubjectEntry> entries) {
        return PlanCredits.of(plan.getTotalYears(), plan.getTotalCreditsRequired(), plan.isUsesCredits(), entries);
    }

    public PlanMappingFacts factsOf(Long fromPlanId, Long toPlanId, List<PlanMappingRow> rows) {
        List<PlanSubjectEntry> fromEntries = entriesOf(fromPlanId);
        List<PlanSubjectEntry> toEntries = entriesOf(toPlanId);
        List<Long> fromSubjectIds = fromEntries.stream().map(PlanSubjectEntry::subjectId).toList();
        Map<Long, SubjectActivity> activity = activityOf(enrollmentActivityPort.countStudentsBySubject(fromPlanId, fromSubjectIds));
        PlanCredits toPlanCredits = creditsOf(planOf(toPlanId), toEntries);
        return PlanMappingFacts.of(fromEntries, toEntries, rows, activity, toPlanCredits);
    }

    private static Map<Long, SubjectActivity> activityOf(Map<Long, SubjectStudentActivity> studentActivity) {
        return studentActivity.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, PlanMappingFactsReader::toSubjectActivity));
    }

    private static SubjectActivity toSubjectActivity(Map.Entry<Long, SubjectStudentActivity> entry) {
        SubjectStudentActivity studentActivity = entry.getValue();
        return new SubjectActivity(studentActivity.approvedStudents(), studentActivity.regularOrAttendingStudents());
    }

    private PlanSubjectEntry entryOf(ProgramSubject programSubject) {
        Subject subject = programSubject.getSubject();
        List<PlanPrerequisite> prerequisites = prerequisiteRepository.findByProgramSubjectId(programSubject.getId()).stream()
                .map(PlanMappingFactsReader::prerequisiteOf)
                .toList();
        List<Long> corequisiteSubjectIds = corequisiteRepository.findByProgramSubjectId(programSubject.getId()).stream()
                .map(corequisite -> corequisite.getCorequisiteProgramSubject().getSubject().getId())
                .toList();
        return new PlanSubjectEntry(subject.getId(), subject.getName(), subject.getStatus(), programSubject.getCredits(),
                programSubject.getCurricularYear(), programSubject.getCurricularTerm(),
                programSubject.getSubjectRecurrence(), programSubject.getCategory(), prerequisites, corequisiteSubjectIds,
                subject.getPeriodType());
    }

    private static PlanPrerequisite prerequisiteOf(ProgramSubjectPrerequisite prerequisite) {
        Long subjectId = prerequisite.getPrerequisiteProgramSubject().getSubject().getId();
        return new PlanPrerequisite(subjectId, prerequisite.getRequirementType(), prerequisite.getMinGrade());
    }
}

package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.api.PlanStudentStandingsPort;
import com.red_escuela.backend.academicstructure.api.ProgramCurriculumFinder;
import com.red_escuela.backend.academicstructure.api.ProgramSubjectView;
import com.red_escuela.backend.academicstructure.api.StudentPlanStanding;
import com.red_escuela.backend.enrollment.api.PrerequisiteAssessment;
import com.red_escuela.backend.enrollment.api.ProgramPrerequisiteEvaluator;
import com.red_escuela.backend.enrollment.api.ProgramProgressReader;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class PlanStudentStandingsPortAdapter implements PlanStudentStandingsPort {

    private static final List<ProgramEnrollmentStatus> STATUSES_REEVALUATED = List.of(
            ProgramEnrollmentStatus.ENROLLED, ProgramEnrollmentStatus.PAUSED);

    private final ProgramEnrollmentRepository programEnrollmentRepository;
    private final ProgramCurriculumFinder programCurriculumFinder;
    private final ProgramPrerequisiteEvaluator prerequisiteEvaluator;
    private final ProgramProgressReader progressReader;

    public PlanStudentStandingsPortAdapter(ProgramEnrollmentRepository programEnrollmentRepository,
            ProgramCurriculumFinder programCurriculumFinder, ProgramPrerequisiteEvaluator prerequisiteEvaluator,
            ProgramProgressReader progressReader) {
        this.programEnrollmentRepository = programEnrollmentRepository;
        this.programCurriculumFinder = programCurriculumFinder;
        this.prerequisiteEvaluator = prerequisiteEvaluator;
        this.progressReader = progressReader;
    }

    @Override
    public List<StudentPlanStanding> standingsOfStudentsOfPlan(Long planId) {
        List<ProgramSubjectView> activeSubjects = programCurriculumFinder.findActiveProgramSubjectsOfPlan(planId);
        List<ProgramEnrollment> programEnrollments = programEnrollmentRepository
                .findByPlanIdAndStatusInWithCohort(planId, STATUSES_REEVALUATED);
        return programEnrollments.stream()
                .map(programEnrollment -> standingOf(programEnrollment, activeSubjects))
                .toList();
    }

    private StudentPlanStanding standingOf(ProgramEnrollment programEnrollment, List<ProgramSubjectView> activeSubjects) {
        Long programEnrollmentId = programEnrollment.getId();
        Set<Long> approvedSubjectIds = progressReader.listApprovedSubjects(programEnrollmentId).stream()
                .map(ProgramSubjectView::subjectId)
                .collect(Collectors.toSet());
        Set<Long> evaluatedSubjectIds = new HashSet<>();
        Map<Long, List<String>> unmetNamesBySubjectId = new HashMap<>();
        activeSubjects.stream()
                .map(ProgramSubjectView::subjectId)
                .filter(subjectId -> !approvedSubjectIds.contains(subjectId))
                .forEach(subjectId -> {
                    evaluatedSubjectIds.add(subjectId);
                    List<String> unmetNames = unmetPrerequisiteNames(programEnrollmentId, subjectId);
                    if (!unmetNames.isEmpty()) {
                        unmetNamesBySubjectId.put(subjectId, unmetNames);
                    }
                });
        boolean graduationEligible = progressReader.calculateProgress(programEnrollmentId).eligibleToComplete();
        Long programCohortId = programEnrollment.getProgramCohort() == null ? null : programEnrollment.getProgramCohort().getId();
        return new StudentPlanStanding(programEnrollmentId, programCohortId, evaluatedSubjectIds, unmetNamesBySubjectId,
                graduationEligible);
    }

    private List<String> unmetPrerequisiteNames(Long programEnrollmentId, Long subjectId) {
        return prerequisiteEvaluator.assess(programEnrollmentId, subjectId).stream()
                .filter(assessment -> !assessment.met())
                .map(PrerequisiteAssessment::subjectName)
                .toList();
    }
}

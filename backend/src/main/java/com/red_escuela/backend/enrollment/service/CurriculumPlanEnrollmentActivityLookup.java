package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.api.CurriculumPlanEnrollmentActivityPort;
import com.red_escuela.backend.academicstructure.api.SubjectStudentActivity;
import com.red_escuela.backend.enrollment.api.SubjectApprovalLookup;
import com.red_escuela.backend.enrollment.api.SubjectStanding;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class CurriculumPlanEnrollmentActivityLookup implements CurriculumPlanEnrollmentActivityPort {

    private static final List<ProgramEnrollmentStatus> STATUSES_BOUND_TO_PLAN = List.of(
            ProgramEnrollmentStatus.ENROLLED, ProgramEnrollmentStatus.PAUSED, ProgramEnrollmentStatus.COMPLETED);

    private static final List<ProgramEnrollmentStatus> STATUSES_ATTENDING = List.of(
            ProgramEnrollmentStatus.ENROLLED, ProgramEnrollmentStatus.PAUSED);

    private static final List<EnrollmentStatus> REGULAR_OR_ATTENDING = List.of(EnrollmentStatus.REGULAR,
            EnrollmentStatus.APPROVAL_PENDING, EnrollmentStatus.ENROLLED, EnrollmentStatus.IN_PROGRESS);

    private static final List<EnrollmentStatus> COURSEWORK_STATUSES_OF_INTEREST = List.of(EnrollmentStatus.APPROVED,
            EnrollmentStatus.REGULAR, EnrollmentStatus.APPROVAL_PENDING, EnrollmentStatus.ENROLLED,
            EnrollmentStatus.IN_PROGRESS);

    private final ProgramEnrollmentRepository programEnrollmentRepository;
    private final SubjectApprovalLookup subjectApprovalLookup;

    public CurriculumPlanEnrollmentActivityLookup(ProgramEnrollmentRepository programEnrollmentRepository,
            SubjectApprovalLookup subjectApprovalLookup) {
        this.programEnrollmentRepository = programEnrollmentRepository;
        this.subjectApprovalLookup = subjectApprovalLookup;
    }

    @Override
    public boolean hasEnrolledStudentsInPlan(Long planId) {
        return programEnrollmentRepository.existsByPlanIdAndStatusIn(planId, STATUSES_BOUND_TO_PLAN);
    }

    @Override
    public int countEnrolledStudentsInPlan(Long planId) {
        return Math.toIntExact(programEnrollmentRepository.countByPlanIdAndStatusIn(planId, STATUSES_BOUND_TO_PLAN));
    }

    @Override
    public int countEnrolledStudentsInProgram(Long programId) {
        return Math.toIntExact(programEnrollmentRepository.countByProgramIdAndStatusIn(programId, STATUSES_ATTENDING));
    }

    @Override
    public boolean hasEnrollmentsInCohort(Long cohortId) {
        return programEnrollmentRepository.existsByProgramCohortId(cohortId);
    }

    @Override
    public Map<Long, SubjectStudentActivity> countStudentsBySubject(Long planId, Collection<Long> subjectIds) {
        List<Long> enrollmentIds = programEnrollmentRepository.findIdsByPlanIdAndStatusIn(planId, STATUSES_BOUND_TO_PLAN);
        Map<Long, Map<Long, SubjectStanding>> standings = subjectApprovalLookup.findStandings(enrollmentIds, subjectIds,
                COURSEWORK_STATUSES_OF_INTEREST);
        Map<Long, int[]> countsBySubject = new HashMap<>();
        standings.values().forEach(bySubject -> countStudents(bySubject, countsBySubject));
        Map<Long, SubjectStudentActivity> activityBySubject = new HashMap<>();
        countsBySubject.forEach((subjectId, counts) ->
                activityBySubject.put(subjectId, new SubjectStudentActivity(counts[0], counts[1])));
        return activityBySubject;
    }

    private static void countStudents(Map<Long, SubjectStanding> standingBySubject, Map<Long, int[]> countsBySubject) {
        standingBySubject.forEach((subjectId, standing) -> {
            int[] counts = countsBySubject.computeIfAbsent(subjectId, id -> new int[2]);
            if (standing.isApproved()) {
                counts[0]++;
            } else if (isRegularOrAttending(standing)) {
                counts[1]++;
            }
        });
    }

    private static boolean isRegularOrAttending(SubjectStanding standing) {
        return standing.courseworkStatuses().stream().anyMatch(REGULAR_OR_ATTENDING::contains);
    }
}

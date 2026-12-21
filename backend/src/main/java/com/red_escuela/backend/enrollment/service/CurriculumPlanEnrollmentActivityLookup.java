package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.api.CurriculumPlanEnrollmentActivityPort;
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
    public Map<Long, Integer> countStudentsWithApprovalBySubject(Long planId, Collection<Long> subjectIds) {
        List<Long> enrollmentIds = programEnrollmentRepository.findIdsByPlanIdAndStatusIn(planId, STATUSES_BOUND_TO_PLAN);
        Map<Long, Map<Long, SubjectStanding>> standings = subjectApprovalLookup.findStandings(enrollmentIds, subjectIds,
                List.of(EnrollmentStatus.APPROVED));
        Map<Long, Integer> approvalsBySubject = new HashMap<>();
        standings.values().forEach(bySubject -> countApprovals(bySubject, approvalsBySubject));
        return approvalsBySubject;
    }

    private static void countApprovals(Map<Long, SubjectStanding> standingBySubject, Map<Long, Integer> approvalsBySubject) {
        standingBySubject.entrySet().stream()
                .filter(standing -> standing.getValue().isApproved())
                .forEach(standing -> approvalsBySubject.merge(standing.getKey(), 1, Integer::sum));
    }
}

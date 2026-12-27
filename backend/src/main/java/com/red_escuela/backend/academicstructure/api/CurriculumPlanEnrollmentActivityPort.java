package com.red_escuela.backend.academicstructure.api;

import java.util.Collection;
import java.util.Map;

public interface CurriculumPlanEnrollmentActivityPort {
    boolean hasEnrolledStudentsInPlan(Long planId);

    int countEnrolledStudentsInPlan(Long planId);

    int countEnrolledStudentsInProgram(Long programId);

    boolean hasEnrollmentsInCohort(Long cohortId);

    Map<Long, SubjectStudentActivity> countStudentsBySubject(Long planId, Collection<Long> subjectIds);
}

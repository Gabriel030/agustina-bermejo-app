package com.red_escuela.backend.academicstructure.api;

public interface CurriculumPlanEnrollmentActivityPort {
    boolean hasEnrolledStudentsInPlan(Long planId);

    int countEnrolledStudentsInPlan(Long planId);
}

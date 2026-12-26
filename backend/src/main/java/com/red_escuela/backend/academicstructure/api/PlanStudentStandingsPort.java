package com.red_escuela.backend.academicstructure.api;

import java.util.List;

public interface PlanStudentStandingsPort {
    List<StudentPlanStanding> standingsOfStudentsOfPlan(Long planId);
}

package com.red_escuela.backend.enrollment.policy;

import com.red_escuela.backend.academicstructure.api.PrerequisiteView;

import java.util.List;

public record PendingPlanSubject(Long subjectId, String subjectName, boolean elective,
                                 List<PrerequisiteView> prerequisites) {
}

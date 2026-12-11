package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.shared.validation.RequestLimits;
import com.red_escuela.backend.shared.validation.SelfValidatingRequest;
import com.red_escuela.backend.academicstructure.entity.SubjectPeriodType;
import com.red_escuela.backend.academicstructure.entity.SubjectRecurrence;

public record UpdateCourseSubjectRequest(
        String name, Integer sortOrder, Integer weeklyWorkload,
        SubjectRecurrence subjectRecurrence, String qualificationType,
        Long evaluationSchemeId, SubjectPeriodType periodType) implements SelfValidatingRequest {
    public UpdateCourseSubjectRequest(String name, Integer sortOrder, Integer weeklyWorkload,
            SubjectRecurrence subjectRecurrence, String qualificationType) {
        this(name, sortOrder, weeklyWorkload, subjectRecurrence, qualificationType, null, null);
    }

    public UpdateCourseSubjectRequest {
        RequestLimits.requireMaxLength("name", name, 255);
        RequestLimits.requireMaxLength("qualificationType", qualificationType, 255);
        RequestLimits.requireAtMost("sortOrder", sortOrder, 10000);
        RequestLimits.requireAtMost("weeklyWorkload", weeklyWorkload, 200);
    }
}

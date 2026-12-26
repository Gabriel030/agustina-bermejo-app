package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.entity.CourseSubject;
import com.red_escuela.backend.academicstructure.entity.Syllabus;
import java.util.Optional;

public record CourseSubjectResponse(
        Long id, Long courseId, String name, Integer sortOrder, Integer weeklyWorkload, String status,
        @io.swagger.v3.oas.annotations.media.Schema(nullable = true) Long evaluationSchemeId,
        @io.swagger.v3.oas.annotations.media.Schema(nullable = true) String periodType,
        String gradePublicationCircuit,
        @io.swagger.v3.oas.annotations.media.Schema(nullable = true) Long gradingRuleSetId,
        @io.swagger.v3.oas.annotations.media.Schema(nullable = true, requiredMode = io.swagger.v3.oas.annotations.media.Schema.RequiredMode.NOT_REQUIRED) SyllabusVersionResponse syllabus) {

    public static CourseSubjectResponse from(CourseSubject courseSubject) {
        return new CourseSubjectResponse(
                courseSubject.getId(), courseSubject.getCourse().getId(), courseSubject.getName(),
                courseSubject.getSortOrder(), courseSubject.getWeeklyWorkload(),
                courseSubject.getStatus() == null ? null : courseSubject.getStatus().name(),
                courseSubject.getEvaluationSchemeId(),
                courseSubject.getPeriodType() == null ? null : courseSubject.getPeriodType().name(),
                courseSubject.getGradePublicationCircuit().name(), courseSubject.getGradingRuleSetId(), null);
    }

    public static CourseSubjectResponse fromDetail(CourseSubject courseSubject) {
        SyllabusVersionResponse current = Optional.ofNullable(courseSubject.getSyllabus()).flatMap(Syllabus::currentVersion)
                .map(SyllabusVersionResponse::from).orElse(null);
        return from(courseSubject).withSyllabus(current);
    }

    public CourseSubjectResponse withSyllabus(SyllabusVersionResponse syllabus) {
        return new CourseSubjectResponse(id, courseId, name, sortOrder, weeklyWorkload, status, evaluationSchemeId, periodType,
                gradePublicationCircuit, gradingRuleSetId, syllabus);
    }
}

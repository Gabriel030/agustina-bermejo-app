package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.entity.CourseSubject;

public record CourseSubjectResponse(
        Long id, Long courseId, String name, Integer sortOrder, Integer weeklyWorkload, String status,
        @io.swagger.v3.oas.annotations.media.Schema(nullable = true) Long evaluationSchemeId,
        @io.swagger.v3.oas.annotations.media.Schema(nullable = true) String periodType,
        String gradePublicationCircuit,
        @io.swagger.v3.oas.annotations.media.Schema(nullable = true, requiredMode = io.swagger.v3.oas.annotations.media.Schema.RequiredMode.NOT_REQUIRED) SyllabusVersionResponse syllabus) {

    public static CourseSubjectResponse from(CourseSubject courseSubject) {
        return new CourseSubjectResponse(
                courseSubject.getId(), courseSubject.getCourse().getId(), courseSubject.getName(),
                courseSubject.getSortOrder(), courseSubject.getWeeklyWorkload(),
                courseSubject.getStatus() == null ? null : courseSubject.getStatus().name(),
                courseSubject.getEvaluationSchemeId(),
                courseSubject.getPeriodType() == null ? null : courseSubject.getPeriodType().name(),
                courseSubject.getGradePublicationCircuit().name(), null);
    }

    public CourseSubjectResponse withSyllabus(SyllabusVersionResponse syllabus) {
        return new CourseSubjectResponse(id, courseId, name, sortOrder, weeklyWorkload, status, evaluationSchemeId, periodType,
                gradePublicationCircuit, syllabus);
    }
}

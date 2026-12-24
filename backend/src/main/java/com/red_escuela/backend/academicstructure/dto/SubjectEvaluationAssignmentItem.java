package com.red_escuela.backend.academicstructure.dto;

import com.red_escuela.backend.academicstructure.domain.LoadedGradesProfile;
import com.red_escuela.backend.academicstructure.domain.SubjectEvaluationAssignmentBlockReason;
import com.red_escuela.backend.academicstructure.entity.Subject;
import io.swagger.v3.oas.annotations.media.Schema;

public record SubjectEvaluationAssignmentItem(
        Long subjectId,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) String subjectCode,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) String subjectName,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) Long previousEvaluationSchemeId,
        SubjectEvaluationAssignmentStatus status,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED, nullable = true) SubjectEvaluationAssignmentBlockReason reason,
        boolean hasLoadedGrades,
        int loadedExamCount,
        int loadedCourseworkCount,
        boolean finalGradeLoaded) {

    public static SubjectEvaluationAssignmentItem notFound(Long subjectId) {
        return new SubjectEvaluationAssignmentItem(subjectId, null, null, null, SubjectEvaluationAssignmentStatus.BLOCKED,
                SubjectEvaluationAssignmentBlockReason.SUBJECT_NOT_FOUND, false, 0, 0, false);
    }

    public static SubjectEvaluationAssignmentItem blocked(Subject subject, SubjectEvaluationAssignmentBlockReason reason,
                                                         LoadedGradesProfile profile) {
        return of(subject, SubjectEvaluationAssignmentStatus.BLOCKED, reason, profile);
    }

    public static SubjectEvaluationAssignmentItem assignable(Subject subject, LoadedGradesProfile profile) {
        return of(subject, SubjectEvaluationAssignmentStatus.ASSIGNABLE, null, profile);
    }

    public SubjectEvaluationAssignmentItem assigned() {
        return new SubjectEvaluationAssignmentItem(subjectId, subjectCode, subjectName, previousEvaluationSchemeId,
                SubjectEvaluationAssignmentStatus.ASSIGNED, null, hasLoadedGrades, loadedExamCount, loadedCourseworkCount,
                finalGradeLoaded);
    }

    public boolean isAssignable() {
        return status == SubjectEvaluationAssignmentStatus.ASSIGNABLE;
    }

    private static SubjectEvaluationAssignmentItem of(Subject subject, SubjectEvaluationAssignmentStatus status,
                                                      SubjectEvaluationAssignmentBlockReason reason, LoadedGradesProfile profile) {
        return new SubjectEvaluationAssignmentItem(subject.getId(), subject.getCode(), subject.getName(),
                subject.getEvaluationSchemeId(), status, reason, profile.hasLoadedGrades(), profile.highestExamNumber(),
                profile.highestCourseworkNumber(), profile.finalGradeLoaded());
    }
}

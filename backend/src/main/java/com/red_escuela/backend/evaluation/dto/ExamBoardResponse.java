package com.red_escuela.backend.evaluation.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardInstructor;

import java.time.LocalDateTime;
import java.util.List;
import com.red_escuela.backend.academicstructure.dto.InstructorSummaryResponse;

public record ExamBoardResponse(
        Long id, Long subjectId, String subjectName, Long courseSubjectId, String courseSubjectName, Long termId,
        LocalDateTime examDate, @Schema(nullable = true) LocalDateTime registrationStart, @Schema(nullable = true) LocalDateTime registrationEnd,
        @Schema(nullable = true) String classroom, String status, List<Long> tribunalInstructorIds, List<InstructorSummaryResponse> tribunal,
        @Schema(nullable = true) LocalDateTime canceledAt, @Schema(nullable = true) String cancelReason, @Schema(nullable = true) LocalDateTime rescheduledFrom,
        @Schema(nullable = true) Integer registeredCount, @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Integer capacity,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) String bookNumber,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) String folioNumber,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) Long presidentInstructorId,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) List<ExamBoardTribunalMemberResponse> tribunalMembers) {

    public static ExamBoardResponse from(ExamBoard examBoard) {
        List<ExamBoardInstructor> asignaciones = examBoard.getTribunal() == null ? List.of() : examBoard.getTribunal();
        List<ExamBoardTribunalMemberResponse> tribunalMembers = asignaciones.stream()
                .map(ExamBoardTribunalMemberResponse::from).toList();
        Long presidentInstructorId = asignaciones.stream().filter(ExamBoardInstructor::isPresident)
                .map(a -> a.getInstructor().getId()).findFirst().orElse(null);
        List<Long> tribunalIds = asignaciones.stream().map(a -> a.getInstructor().getId()).toList();
        List<InstructorSummaryResponse> tribunal = asignaciones.stream()
                .map(a -> InstructorSummaryResponse.from(a.getInstructor())).toList();
        return new ExamBoardResponse(
                examBoard.getId(),
                examBoard.getSubject() == null ? null : examBoard.getSubject().getId(),
                examBoard.getSubject() == null ? null : examBoard.getSubject().getName(),
                examBoard.getCourseSubject() == null ? null : examBoard.getCourseSubject().getId(),
                examBoard.getCourseSubject() == null ? null : examBoard.getCourseSubject().getName(),
                examBoard.getTerm().getId(),
                examBoard.getExamDate(),
                examBoard.getRegistrationStart(),
                examBoard.getRegistrationEnd(),
                examBoard.getClassroom(),
                examBoard.getStatus().name(),
                tribunalIds,
                tribunal,
                examBoard.getCanceledAt(),
                examBoard.getCancelReason(),
                examBoard.getRescheduledFrom(),
                null,
                examBoard.getCapacity(),
                examBoard.getBookNumber(),
                examBoard.getFolioNumber(),
                presidentInstructorId,
                tribunalMembers);
    }

    public ExamBoardResponse withRegisteredCount(int count) {
        return new ExamBoardResponse(id, subjectId, subjectName, courseSubjectId, courseSubjectName, termId, examDate, registrationStart,
                registrationEnd, classroom, status, tribunalInstructorIds, tribunal, canceledAt, cancelReason, rescheduledFrom, count, capacity,
                bookNumber, folioNumber, presidentInstructorId, tribunalMembers);
    }
}

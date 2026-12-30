package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.academicstructure.dto.InstructorSummaryResponse;
import com.red_escuela.backend.evaluation.entity.ExamBoardInstructor;
import com.red_escuela.backend.evaluation.entity.ExamBoardTribunalRole;

public record ExamBoardTribunalMemberResponse(Long instructorId, String name, ExamBoardTribunalRole role) {

    public static ExamBoardTribunalMemberResponse from(ExamBoardInstructor assignment) {
        InstructorSummaryResponse instructor = InstructorSummaryResponse.from(assignment.getInstructor());
        return new ExamBoardTribunalMemberResponse(instructor.id(), instructor.name(), assignment.getRole());
    }
}

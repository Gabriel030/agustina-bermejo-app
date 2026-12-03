package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.InstructorFinder;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.exception.ExamBoardTribunalInstructorInactiveException;
import com.red_escuela.backend.evaluation.exception.ExamBoardTribunalInstructorNotQualifiedException;
import org.springframework.stereotype.Component;

@Component
public class ExamBoardTribunalMemberValidator {

    private final InstructorFinder instructorFinder;

    public ExamBoardTribunalMemberValidator(InstructorFinder instructorFinder) {
        this.instructorFinder = instructorFinder;
    }

    public void require(ExamBoard examBoard, Long instructorId) {
        if (!instructorFinder.isActive(instructorId)) {
            throw new ExamBoardTribunalInstructorInactiveException(instructorId);
        }
        if (!teachesBoardSubject(examBoard, instructorId)) {
            throw new ExamBoardTribunalInstructorNotQualifiedException(instructorId, examBoard.getId());
        }
    }

    private boolean teachesBoardSubject(ExamBoard examBoard, Long instructorId) {
        if (examBoard.getSubject() != null) {
            return instructorFinder.teachesSubject(instructorId, examBoard.getSubject().getId());
        }
        return instructorFinder.teachesCourseSubject(instructorId, examBoard.getCourseSubject().getId());
    }
}

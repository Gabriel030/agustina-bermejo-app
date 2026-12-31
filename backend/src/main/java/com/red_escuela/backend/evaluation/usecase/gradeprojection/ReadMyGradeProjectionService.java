package com.red_escuela.backend.evaluation.usecase.gradeprojection;

import com.red_escuela.backend.evaluation.dto.StudentGradeProjectionResponse;
import com.red_escuela.backend.evaluation.specialist.GradeProjectionCalculator;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReadMyGradeProjectionService implements ReadMyGradeProjectionUseCase {

    private final GradeProjectionCalculator calculator;

    public ReadMyGradeProjectionService(GradeProjectionCalculator calculator) {
        this.calculator = calculator;
    }

    @Override
    public StudentGradeProjectionResponse readMyGradeProjection(ReadMyGradeProjectionCommand command) {
        return StudentGradeProjectionResponse.from(
                calculator.calculateProgramEnrollment(command.studentId(), command.enrollmentId()));
    }
}

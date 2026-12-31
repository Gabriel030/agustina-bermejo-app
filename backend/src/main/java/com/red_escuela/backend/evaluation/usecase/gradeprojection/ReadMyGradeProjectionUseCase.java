package com.red_escuela.backend.evaluation.usecase.gradeprojection;

import com.red_escuela.backend.evaluation.dto.StudentGradeProjectionResponse;

public interface ReadMyGradeProjectionUseCase {

    StudentGradeProjectionResponse readMyGradeProjection(ReadMyGradeProjectionCommand command);
}

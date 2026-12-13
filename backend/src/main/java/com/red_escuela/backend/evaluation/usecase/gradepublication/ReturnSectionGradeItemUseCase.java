package com.red_escuela.backend.evaluation.usecase.gradepublication;

public interface ReturnSectionGradeItemUseCase {
    void returnProgram(ReturnSectionGradeItemCommand command);

    void returnCourse(ReturnSectionGradeItemCommand command);
}

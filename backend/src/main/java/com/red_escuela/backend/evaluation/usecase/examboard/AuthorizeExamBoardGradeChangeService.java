package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardGradeChangeResponse;
import com.red_escuela.backend.evaluation.specialist.ExamBoardGradeChangeResolver;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class AuthorizeExamBoardGradeChangeService implements AuthorizeExamBoardGradeChangeUseCase {

    private final ExamBoardGradeChangeResolver resolver;

    public AuthorizeExamBoardGradeChangeService(ExamBoardGradeChangeResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    public ExamBoardGradeChangeResponse authorize(AuthorizeExamBoardGradeChangeCommand command) {
        return resolver.authorize(command.examBoardId(), command.changeId());
    }
}

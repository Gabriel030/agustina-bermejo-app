package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardGradeChangeResponse;
import com.red_escuela.backend.evaluation.specialist.ExamBoardGradeChangeResolver;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RejectExamBoardGradeChangeService implements RejectExamBoardGradeChangeUseCase {

    private final ExamBoardGradeChangeResolver resolver;

    public RejectExamBoardGradeChangeService(ExamBoardGradeChangeResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    public ExamBoardGradeChangeResponse reject(RejectExamBoardGradeChangeCommand command) {
        return resolver.reject(command.examBoardId(), command.changeId(), command.reason());
    }
}

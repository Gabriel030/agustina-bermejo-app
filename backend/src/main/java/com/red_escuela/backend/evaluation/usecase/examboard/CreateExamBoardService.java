package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.CreateExamBoardRequest;
import com.red_escuela.backend.evaluation.dto.ExamBoardResponse;
import com.red_escuela.backend.evaluation.specialist.ExamBoardManager;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CreateExamBoardService implements CreateExamBoardUseCase {

    private final ExamBoardManager examBoardManager;

    public CreateExamBoardService(ExamBoardManager examBoardManager) {
        this.examBoardManager = examBoardManager;
    }

    @Override
    public ExamBoardResponse create(CreateExamBoardRequest request) {
        return ExamBoardResponse.from(examBoardManager.createWithTribunal(request));
    }
}

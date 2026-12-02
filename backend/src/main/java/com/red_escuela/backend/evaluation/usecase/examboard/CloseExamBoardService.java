package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.specialist.ExamBoardManager;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CloseExamBoardService implements CloseExamBoardUseCase {

    private final ExamBoardManager examBoardManager;

    public CloseExamBoardService(ExamBoardManager examBoardManager) {
        this.examBoardManager = examBoardManager;
    }

    @Override
    public void close(Long examBoardId) {
        examBoardManager.close(examBoardId);
    }
}

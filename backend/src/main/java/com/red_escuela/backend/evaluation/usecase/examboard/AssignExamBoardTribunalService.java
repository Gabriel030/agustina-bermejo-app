package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.specialist.ExamBoardManager;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class AssignExamBoardTribunalService implements AssignExamBoardTribunalUseCase {

    private final ExamBoardManager examBoardManager;

    public AssignExamBoardTribunalService(ExamBoardManager examBoardManager) {
        this.examBoardManager = examBoardManager;
    }

    @Override
    public void assign(AssignExamBoardTribunalCommand command) {
        examBoardManager.assignTribunal(command.examBoardId(), command.instructorId());
    }
}

package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardResponse;
import com.red_escuela.backend.evaluation.specialist.ExamBoardTribunalEditor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RemoveExamBoardTribunalMemberService implements RemoveExamBoardTribunalMemberUseCase {

    private final ExamBoardTribunalEditor tribunalEditor;

    public RemoveExamBoardTribunalMemberService(ExamBoardTribunalEditor tribunalEditor) {
        this.tribunalEditor = tribunalEditor;
    }

    @Override
    public ExamBoardResponse remove(RemoveExamBoardTribunalMemberCommand command) {
        return tribunalEditor.remove(command.examBoardId(), command.instructorId());
    }
}

package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardResponse;
import com.red_escuela.backend.evaluation.specialist.ExamBoardTribunalEditor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReplaceExamBoardTribunalMemberService implements ReplaceExamBoardTribunalMemberUseCase {

    private final ExamBoardTribunalEditor tribunalEditor;

    public ReplaceExamBoardTribunalMemberService(ExamBoardTribunalEditor tribunalEditor) {
        this.tribunalEditor = tribunalEditor;
    }

    @Override
    public ExamBoardResponse replace(ReplaceExamBoardTribunalMemberCommand command) {
        return tribunalEditor.replace(command.examBoardId(), command.instructorId(), command.replacementId());
    }
}

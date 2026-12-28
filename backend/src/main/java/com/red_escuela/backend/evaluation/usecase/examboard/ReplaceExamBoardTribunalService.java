package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.domain.ExamBoardTribunalComposition;
import com.red_escuela.backend.evaluation.dto.ExamBoardResponse;
import com.red_escuela.backend.evaluation.dto.ReplaceExamBoardTribunalRequest;
import com.red_escuela.backend.evaluation.specialist.ExamBoardTribunalAssigner;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReplaceExamBoardTribunalService implements ReplaceExamBoardTribunalUseCase {

    private final ExamBoardTribunalAssigner tribunalAssigner;

    public ReplaceExamBoardTribunalService(ExamBoardTribunalAssigner tribunalAssigner) {
        this.tribunalAssigner = tribunalAssigner;
    }

    @Override
    public ExamBoardResponse replace(ReplaceExamBoardTribunalCommand command) {
        ReplaceExamBoardTribunalRequest request = command.request();
        ExamBoardTribunalComposition composition = ExamBoardTribunalComposition.of(
                request.presidentInstructorId(), request.memberInstructorIds());
        return ExamBoardResponse.from(tribunalAssigner.replaceTribunal(command.examBoardId(), composition));
    }
}

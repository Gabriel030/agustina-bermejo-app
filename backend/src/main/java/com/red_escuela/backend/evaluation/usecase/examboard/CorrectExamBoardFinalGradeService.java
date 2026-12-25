package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardGradeChangeResponse;
import com.red_escuela.backend.evaluation.specialist.ExamBoardClosedFinalCorrector;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CorrectExamBoardFinalGradeService implements CorrectExamBoardFinalGradeUseCase {

    private final ExamBoardClosedFinalCorrector corrector;

    public CorrectExamBoardFinalGradeService(ExamBoardClosedFinalCorrector corrector) {
        this.corrector = corrector;
    }

    @Override
    public ExamBoardGradeChangeResponse correct(CorrectExamBoardFinalGradeCommand command) {
        return corrector.correct(command.examBoardId(), command.registrationId(),
                command.instructorId(), command.newScore(), command.reason());
    }
}

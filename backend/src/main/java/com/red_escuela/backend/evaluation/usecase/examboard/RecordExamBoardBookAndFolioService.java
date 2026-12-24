package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardResponse;
import com.red_escuela.backend.evaluation.specialist.ExamBoardBookAndFolioRecorder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RecordExamBoardBookAndFolioService implements RecordExamBoardBookAndFolioUseCase {

    private final ExamBoardBookAndFolioRecorder recorder;

    public RecordExamBoardBookAndFolioService(ExamBoardBookAndFolioRecorder recorder) {
        this.recorder = recorder;
    }

    @Override
    public ExamBoardResponse record(RecordExamBoardBookAndFolioCommand command) {
        return ExamBoardResponse.from(recorder.record(
                command.examBoardId(), command.request().bookNumber(), command.request().folioNumber()));
    }
}

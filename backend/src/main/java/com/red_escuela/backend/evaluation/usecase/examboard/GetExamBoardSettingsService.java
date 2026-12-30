package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardSettingsResponse;
import com.red_escuela.backend.evaluation.specialist.ExamBoardSettingsEditor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetExamBoardSettingsService implements GetExamBoardSettingsUseCase {

    private final ExamBoardSettingsEditor editor;

    public GetExamBoardSettingsService(ExamBoardSettingsEditor editor) {
        this.editor = editor;
    }

    @Override
    public ExamBoardSettingsResponse get() {
        return editor.read();
    }
}

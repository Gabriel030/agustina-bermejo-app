package com.red_escuela.backend.evaluation.usecase.examboard;

import com.red_escuela.backend.evaluation.dto.ExamBoardSettingsResponse;
import com.red_escuela.backend.evaluation.dto.UpdateExamBoardSettingsRequest;
import com.red_escuela.backend.evaluation.specialist.ExamBoardSettingsEditor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class UpdateExamBoardSettingsService implements UpdateExamBoardSettingsUseCase {

    private final ExamBoardSettingsEditor editor;

    public UpdateExamBoardSettingsService(ExamBoardSettingsEditor editor) {
        this.editor = editor;
    }

    @Override
    public ExamBoardSettingsResponse update(UpdateExamBoardSettingsRequest request) {
        return editor.change(request);
    }
}

package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.evaluation.dto.ExamBoardSettingsResponse;
import com.red_escuela.backend.evaluation.dto.UpdateExamBoardSettingsRequest;
import com.red_escuela.backend.evaluation.usecase.examboard.GetExamBoardSettingsUseCase;
import com.red_escuela.backend.evaluation.usecase.examboard.UpdateExamBoardSettingsUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ExamBoardSettingsController {

    private final GetExamBoardSettingsUseCase getExamBoardSettings;
    private final UpdateExamBoardSettingsUseCase updateExamBoardSettings;

    public ExamBoardSettingsController(GetExamBoardSettingsUseCase getExamBoardSettings,
                                       UpdateExamBoardSettingsUseCase updateExamBoardSettings) {
        this.getExamBoardSettings = getExamBoardSettings;
        this.updateExamBoardSettings = updateExamBoardSettings;
    }

    @GetMapping("/exam-board-settings")
    @RequiresPermission(code = "evaluation.configure_exam_board_settings")
    public ExamBoardSettingsResponse get() {
        return getExamBoardSettings.get();
    }

    @PutMapping("/exam-board-settings")
    @RequiresPermission(code = "evaluation.configure_exam_board_settings")
    public ExamBoardSettingsResponse update(@Valid @RequestBody UpdateExamBoardSettingsRequest request) {
        return updateExamBoardSettings.update(request);
    }
}

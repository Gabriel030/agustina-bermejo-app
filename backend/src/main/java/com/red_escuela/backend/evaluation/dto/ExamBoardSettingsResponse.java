package com.red_escuela.backend.evaluation.dto;

import com.red_escuela.backend.evaluation.entity.ExamBoardDefaultPresidentMode;

public record ExamBoardSettingsResponse(int registrationClosesDaysBefore, ExamBoardDefaultPresidentMode defaultPresidentMode) {
}

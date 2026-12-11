package com.red_escuela.backend.billing.examdebtcap.usecase;

import com.red_escuela.backend.billing.examdebtcap.dto.ExamDebtCapView;
import com.red_escuela.backend.billing.examdebtcap.service.ExamDebtCapReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class GetExamDebtCapService implements GetExamDebtCapUseCase {

    private final ExamDebtCapReader reader;

    public GetExamDebtCapService(ExamDebtCapReader reader) {
        this.reader = reader;
    }

    @Override
    public ExamDebtCapView getExamDebtCap() {
        return reader.read();
    }
}

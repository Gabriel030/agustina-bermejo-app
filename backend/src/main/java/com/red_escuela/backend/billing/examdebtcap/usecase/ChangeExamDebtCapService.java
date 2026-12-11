package com.red_escuela.backend.billing.examdebtcap.usecase;

import com.red_escuela.backend.billing.examdebtcap.dto.ChangeExamDebtCapRequest;
import com.red_escuela.backend.billing.examdebtcap.dto.ExamDebtCapView;
import com.red_escuela.backend.billing.examdebtcap.service.ExamDebtCapChanger;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ChangeExamDebtCapService implements ChangeExamDebtCapUseCase {

    private final ExamDebtCapChanger changer;

    public ChangeExamDebtCapService(ExamDebtCapChanger changer) {
        this.changer = changer;
    }

    @Override
    public ExamDebtCapView changeExamDebtCap(ChangeExamDebtCapRequest request) {
        return changer.change(request);
    }
}

package com.red_escuela.backend.billing.examdebtcap.usecase;

import com.red_escuela.backend.billing.examdebtcap.dto.ChangeExamDebtCapRequest;
import com.red_escuela.backend.billing.examdebtcap.dto.ExamDebtCapView;

public interface ChangeExamDebtCapUseCase {
    ExamDebtCapView changeExamDebtCap(ChangeExamDebtCapRequest request);
}

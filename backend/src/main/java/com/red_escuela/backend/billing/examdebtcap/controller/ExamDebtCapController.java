package com.red_escuela.backend.billing.examdebtcap.controller;

import com.red_escuela.backend.billing.examdebtcap.dto.ChangeExamDebtCapRequest;
import com.red_escuela.backend.billing.examdebtcap.dto.ExamDebtCapResponse;
import com.red_escuela.backend.billing.examdebtcap.usecase.ChangeExamDebtCapUseCase;
import com.red_escuela.backend.billing.examdebtcap.usecase.GetExamDebtCapUseCase;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiresModule(RequiresModule.BILLING)
public class ExamDebtCapController {

    private final GetExamDebtCapUseCase getUseCase;
    private final ChangeExamDebtCapUseCase changeUseCase;

    public ExamDebtCapController(GetExamDebtCapUseCase getUseCase, ChangeExamDebtCapUseCase changeUseCase) {
        this.getUseCase = getUseCase;
        this.changeUseCase = changeUseCase;
    }

    @GetMapping("/exam-debt-cap")
    @RequiresPermission(code = "billing.read_exam_debt_cap")
    public ExamDebtCapResponse get() {
        return ExamDebtCapResponse.from(getUseCase.getExamDebtCap());
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @PutMapping("/exam-debt-cap")
    @RequiresPermission(code = "billing.change_exam_debt_cap")
    public ExamDebtCapResponse change(@Valid @RequestBody ChangeExamDebtCapRequest request) {
        return ExamDebtCapResponse.from(changeUseCase.changeExamDebtCap(request));
    }
}

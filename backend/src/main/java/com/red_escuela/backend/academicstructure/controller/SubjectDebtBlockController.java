package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.dto.ChangeSubjectDebtBlockRequest;
import com.red_escuela.backend.academicstructure.dto.SubjectResponse;
import com.red_escuela.backend.academicstructure.usecase.ChangeSubjectDebtBlockUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SubjectDebtBlockController {

    private final ChangeSubjectDebtBlockUseCase changeSubjectDebtBlock;

    public SubjectDebtBlockController(ChangeSubjectDebtBlockUseCase changeSubjectDebtBlock) {
        this.changeSubjectDebtBlock = changeSubjectDebtBlock;
    }

    @PutMapping("/subjects/{id}/debt-block")
    @RequiresPermission(code = "billing.change_debt_block_rules")
    public SubjectResponse changeSubjectDebtBlock(@PathVariable Long id, @Valid @RequestBody ChangeSubjectDebtBlockRequest request) {
        return changeSubjectDebtBlock.execute(id, request);
    }
}

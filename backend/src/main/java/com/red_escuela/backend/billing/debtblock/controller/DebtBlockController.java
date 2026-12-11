package com.red_escuela.backend.billing.debtblock.controller;

import com.red_escuela.backend.billing.debtblock.dto.ChangeDebtBlockRuleRequest;
import com.red_escuela.backend.billing.debtblock.dto.DebtBlockExceptionResponse;
import com.red_escuela.backend.billing.debtblock.dto.DebtBlockRuleResponse;
import com.red_escuela.backend.billing.debtblock.dto.GrantDebtBlockExceptionRequest;
import com.red_escuela.backend.billing.debtblock.dto.RevokeDebtBlockExceptionRequest;
import com.red_escuela.backend.billing.debtblock.usecase.ChangeDebtBlockRuleUseCase;
import com.red_escuela.backend.billing.debtblock.usecase.GrantDebtBlockExceptionUseCase;
import com.red_escuela.backend.billing.debtblock.usecase.ListDebtBlockExceptionsUseCase;
import com.red_escuela.backend.billing.debtblock.usecase.ListDebtBlockRulesUseCase;
import com.red_escuela.backend.billing.debtblock.usecase.RevokeDebtBlockExceptionUseCase;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiresModule(RequiresModule.BILLING)
public class DebtBlockController {

    private final ListDebtBlockRulesUseCase listRules;
    private final ChangeDebtBlockRuleUseCase changeRule;
    private final GrantDebtBlockExceptionUseCase grantException;
    private final RevokeDebtBlockExceptionUseCase revokeException;
    private final ListDebtBlockExceptionsUseCase listExceptions;

    public DebtBlockController(ListDebtBlockRulesUseCase listRules, ChangeDebtBlockRuleUseCase changeRule, GrantDebtBlockExceptionUseCase grantException,
                               RevokeDebtBlockExceptionUseCase revokeException, ListDebtBlockExceptionsUseCase listExceptions) {
        this.listRules = listRules;
        this.changeRule = changeRule;
        this.grantException = grantException;
        this.revokeException = revokeException;
        this.listExceptions = listExceptions;
    }

    @GetMapping("/debt-block-rules")
    @RequiresPermission(code = "billing.read_debt_block_rules")
    public List<DebtBlockRuleResponse> listRules() {
        return listRules.listDebtBlockRules();
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @PutMapping("/debt-block-rules/{context}")
    @RequiresPermission(code = "billing.change_debt_block_rules")
    public DebtBlockRuleResponse changeRule(@PathVariable DebtBlockContext context, @Valid @RequestBody ChangeDebtBlockRuleRequest request) {
        return changeRule.changeDebtBlockRule(context, request);
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @PostMapping("/students/{studentId}/debt-block-exceptions")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "billing.grant_debt_block_exception")
    public DebtBlockExceptionResponse grantException(@PathVariable Long studentId, @Valid @RequestBody GrantDebtBlockExceptionRequest request) {
        return grantException.grantDebtBlockException(studentId, request);
    }

    @GetMapping("/students/{studentId}/debt-block-exceptions")
    @RequiresPermission(code = "billing.read_debt_block_exceptions")
    public List<DebtBlockExceptionResponse> listExceptions(@PathVariable Long studentId) {
        return listExceptions.listDebtBlockExceptions(studentId);
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @PostMapping("/debt-block-exceptions/{id}/revoke")
    @RequiresPermission(code = "billing.revoke_debt_block_exception")
    public DebtBlockExceptionResponse revokeException(@PathVariable Long id, @Valid @RequestBody RevokeDebtBlockExceptionRequest request) {
        return revokeException.revokeDebtBlockException(id, request);
    }
}

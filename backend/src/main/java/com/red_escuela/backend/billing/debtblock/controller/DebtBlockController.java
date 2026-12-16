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
import com.red_escuela.backend.billing.debtblock.dto.DebtBlockExceptionPendingAuthorizationResponse;
import com.red_escuela.backend.billing.operation.BillingOperationOutcome;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
    @RequiresPermission(code = "billing.grant_debt_block_exception")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "La habilitación quedó otorgada", content = @Content(schema = @Schema(implementation = DebtBlockExceptionResponse.class))),
            @ApiResponse(responseCode = "202", description = "Un delegado dejó un pedido pendiente de aprobación del Director", content = @Content(schema = @Schema(implementation = DebtBlockExceptionPendingAuthorizationResponse.class)))})
    public ResponseEntity<?> grantException(@PathVariable Long studentId, @Valid @RequestBody GrantDebtBlockExceptionRequest request) {
        return switch (grantException.grantOrRequestDebtBlockException(studentId, request)) {
            case BillingOperationOutcome.Processed<DebtBlockExceptionResponse> processed -> ResponseEntity.status(HttpStatus.CREATED).body(processed.result());
            case BillingOperationOutcome.AwaitingAuthorization<DebtBlockExceptionResponse> awaiting ->
                    ResponseEntity.status(HttpStatus.ACCEPTED).body(new DebtBlockExceptionPendingAuthorizationResponse(awaiting.authorizationRequestId()));
        };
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

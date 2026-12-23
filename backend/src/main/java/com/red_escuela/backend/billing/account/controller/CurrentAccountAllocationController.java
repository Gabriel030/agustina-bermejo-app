package com.red_escuela.backend.billing.account.controller;

import com.red_escuela.backend.shared.permission.RequiresPermission;
import com.red_escuela.backend.billing.account.dto.AccountCreditAllocationResponse;
import com.red_escuela.backend.billing.account.dto.UndoAccountCreditAllocationRequest;
import com.red_escuela.backend.billing.account.dto.UndoneAccountCreditAllocationResponse;
import com.red_escuela.backend.billing.account.usecase.AllocateAccountCreditUseCase;
import com.red_escuela.backend.billing.account.usecase.UndoAccountCreditAllocationUseCase;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiresModule(RequiresModule.BILLING)
public class CurrentAccountAllocationController {
    private final AllocateAccountCreditUseCase allocateAccountCreditUseCase;
    private final UndoAccountCreditAllocationUseCase undoAccountCreditAllocationUseCase;

    public CurrentAccountAllocationController(AllocateAccountCreditUseCase allocateAccountCreditUseCase, UndoAccountCreditAllocationUseCase undoAccountCreditAllocationUseCase) {
        this.allocateAccountCreditUseCase = allocateAccountCreditUseCase;
        this.undoAccountCreditAllocationUseCase = undoAccountCreditAllocationUseCase;
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @PostMapping("/students/{studentId}/current-account/allocations")
    @RequiresPermission(code = "billing.allocate_account_credit")
    public AccountCreditAllocationResponse allocateCredit(@PathVariable Long studentId) {
        return AccountCreditAllocationResponse.from(allocateAccountCreditUseCase.allocateCreditOfStudentAccounts(studentId));
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @PostMapping("/students/{studentId}/current-account/allocations/{allocationId}/undo")
    @RequiresPermission(code = "billing.undo_account_credit_allocation")
    @ApiResponses({
            @ApiResponse(responseCode = "400", description = "PAYMENT_REJECTION_REASON_REQUIRED, PAYMENT_REJECTION_REASON_TOO_LONG"),
            @ApiResponse(responseCode = "404", description = "PAYMENT_ALLOCATION_NOT_FOUND"),
            @ApiResponse(responseCode = "409", description = "PAYMENT_ALLOCATION_REJECTED (la imputación ya fue deshecha o es una reversa)")})
    public UndoneAccountCreditAllocationResponse undoAllocation(@PathVariable Long studentId, @PathVariable Long allocationId,
                                                               @Valid @RequestBody UndoAccountCreditAllocationRequest request) {
        return UndoneAccountCreditAllocationResponse.from(undoAccountCreditAllocationUseCase.undoAllocation(studentId, allocationId, request.reason()));
    }
}

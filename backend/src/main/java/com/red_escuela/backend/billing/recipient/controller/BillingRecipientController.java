package com.red_escuela.backend.billing.recipient.controller;

import com.red_escuela.backend.billing.recipient.dto.BillingRecipientChangeResponse;
import com.red_escuela.backend.billing.recipient.dto.BillingRecipientResponse;
import com.red_escuela.backend.billing.recipient.dto.ChangeBillingRecipientRequest;
import com.red_escuela.backend.billing.recipient.usecase.ChangeOwnBillingRecipientUseCase;
import com.red_escuela.backend.billing.recipient.usecase.ChangeStudentBillingRecipientUseCase;
import com.red_escuela.backend.billing.recipient.usecase.GetOwnBillingRecipientUseCase;
import com.red_escuela.backend.billing.recipient.usecase.GetStudentBillingRecipientUseCase;
import com.red_escuela.backend.billing.recipient.usecase.ListStudentBillingRecipientChangesUseCase;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiresModule(RequiresModule.BILLING)
public class BillingRecipientController {

    private final GetOwnBillingRecipientUseCase getOwnUseCase;
    private final ChangeOwnBillingRecipientUseCase changeOwnUseCase;
    private final GetStudentBillingRecipientUseCase getStudentUseCase;
    private final ChangeStudentBillingRecipientUseCase changeStudentUseCase;
    private final ListStudentBillingRecipientChangesUseCase listChangesUseCase;

    public BillingRecipientController(GetOwnBillingRecipientUseCase getOwnUseCase, ChangeOwnBillingRecipientUseCase changeOwnUseCase,
            GetStudentBillingRecipientUseCase getStudentUseCase, ChangeStudentBillingRecipientUseCase changeStudentUseCase,
            ListStudentBillingRecipientChangesUseCase listChangesUseCase) {
        this.getOwnUseCase = getOwnUseCase;
        this.changeOwnUseCase = changeOwnUseCase;
        this.getStudentUseCase = getStudentUseCase;
        this.changeStudentUseCase = changeStudentUseCase;
        this.listChangesUseCase = listChangesUseCase;
    }

    @GetMapping("/me/billing-recipient")
    @RequiresPermission(code = "billing.read_own_billing_recipient")
    public BillingRecipientResponse getOwn() {
        return getOwnUseCase.getOwnBillingRecipient();
    }

    @PutMapping("/me/billing-recipient")
    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @PreAuthorize("hasRole('ALUMNO')")
    public BillingRecipientResponse changeOwn(@Valid @RequestBody ChangeBillingRecipientRequest request) {
        return changeOwnUseCase.changeOwnBillingRecipient(request);
    }

    @GetMapping("/students/{studentId}/billing-recipient")
    @RequiresPermission(code = "billing.manage_any_billing_recipient")
    public BillingRecipientResponse getStudent(@PathVariable Long studentId) {
        return getStudentUseCase.getStudentBillingRecipient(studentId);
    }

    @PutMapping("/students/{studentId}/billing-recipient")
    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @RequiresPermission(code = "billing.manage_any_billing_recipient")
    public BillingRecipientResponse changeStudent(@PathVariable Long studentId, @Valid @RequestBody ChangeBillingRecipientRequest request) {
        return changeStudentUseCase.changeStudentBillingRecipient(studentId, request);
    }

    @GetMapping("/students/{studentId}/billing-recipient/history")
    @RequiresPermission(code = "billing.manage_any_billing_recipient")
    public List<BillingRecipientChangeResponse> listChanges(@PathVariable Long studentId) {
        return listChangesUseCase.listStudentBillingRecipientChanges(studentId);
    }
}

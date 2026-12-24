package com.red_escuela.backend.billing.debtblock.controller;

import com.red_escuela.backend.billing.debtblock.dto.DebtBlockExceptionPendingAuthorizationResponse;
import com.red_escuela.backend.billing.debtblock.dto.DebtBlockExceptionRequestStateResponse;
import com.red_escuela.backend.billing.debtblock.dto.RequestDebtBlockExceptionRequest;
import com.red_escuela.backend.billing.debtblock.usecase.GetDebtBlockExceptionRequestStateUseCase;
import com.red_escuela.backend.billing.debtblock.usecase.RequestDebtBlockExceptionUseCase;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import com.red_escuela.backend.shared.module.RequiresModule;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiresModule(RequiresModule.BILLING)
public class MeDebtBlockExceptionRequestController {

    private final RequestDebtBlockExceptionUseCase requestException;
    private final GetDebtBlockExceptionRequestStateUseCase getRequestState;

    public MeDebtBlockExceptionRequestController(RequestDebtBlockExceptionUseCase requestException, GetDebtBlockExceptionRequestStateUseCase getRequestState) {
        this.requestException = requestException;
        this.getRequestState = getRequestState;
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @PostMapping("/me/debt-block-exception-requests")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public DebtBlockExceptionPendingAuthorizationResponse requestException(@Valid @RequestBody RequestDebtBlockExceptionRequest request) {
        return requestException.requestDebtBlockException(request);
    }

    @GetMapping("/me/debt-block-exception-requests")
    public DebtBlockExceptionRequestStateResponse requestState(@RequestParam DebtBlockContext context, @RequestParam Long termId) {
        return getRequestState.getDebtBlockExceptionRequestState(context, termId);
    }
}

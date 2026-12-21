package com.red_escuela.backend.billing.reporting.controller;

import com.red_escuela.backend.billing.reporting.domain.AccountStatementSortDirection;
import com.red_escuela.backend.billing.reporting.domain.AccountStatementSortField;
import com.red_escuela.backend.billing.reporting.domain.AccountStatementStanding;
import com.red_escuela.backend.billing.reporting.dto.AccountStatementPageResponse;
import com.red_escuela.backend.billing.reporting.dto.AccountStatementSummaryResponse;
import com.red_escuela.backend.billing.reporting.usecase.GetAccountStatementSummaryUseCase;
import com.red_escuela.backend.billing.reporting.usecase.ListAccountStatementsCommand;
import com.red_escuela.backend.billing.reporting.usecase.ListAccountStatementsUseCase;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiresModule(RequiresModule.BILLING)
@RequestMapping("/billing/account-statements")
public class AccountStatementController {

    private final ListAccountStatementsUseCase listAccountStatements;
    private final GetAccountStatementSummaryUseCase getAccountStatementSummary;

    public AccountStatementController(ListAccountStatementsUseCase listAccountStatements, GetAccountStatementSummaryUseCase getAccountStatementSummary) {
        this.listAccountStatements = listAccountStatements;
        this.getAccountStatementSummary = getAccountStatementSummary;
    }

    @GetMapping
    @RequiresPermission(code = "billing.read_student_billing_overview")
    public AccountStatementPageResponse listAccountStatements(
            @RequestParam(required = false) AccountStatementStanding status,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String career,
            @RequestParam(defaultValue = "STANDING") AccountStatementSortField sortBy,
            @RequestParam(defaultValue = "DESC") AccountStatementSortDirection sortDir,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return listAccountStatements.list(new ListAccountStatementsCommand(status, search, career, sortBy, sortDir, page, size));
    }

    @GetMapping("/summary")
    @RequiresPermission(code = "billing.read_financial_dashboard")
    public AccountStatementSummaryResponse getSummary() {
        return getAccountStatementSummary.get();
    }
}

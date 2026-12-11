package com.red_escuela.backend.billing.debtblock.dto;

import com.red_escuela.backend.billing.invoice.domain.InvoiceType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ChangeDebtBlockRuleRequest(
        @NotNull Boolean blocks,
        @NotNull @Min(0) @Max(120) Integer maxOverdueDocuments,
        List<InvoiceType> countedInvoiceTypes,
        @NotBlank @Size(max = 500) String reason) {

    public List<InvoiceType> countedInvoiceTypesOrAll() {
        return countedInvoiceTypes == null ? List.of() : countedInvoiceTypes;
    }
}

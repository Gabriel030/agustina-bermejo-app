package com.red_escuela.backend.billing.run.dto;

import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.shared.domain.Money;

public record MonthlyInvoiceRunItemDetails(String studentName, String studentEmail, FeeType feeType, Money amount) {
    public static final MonthlyInvoiceRunItemDetails EMPTY = new MonthlyInvoiceRunItemDetails(null, null, null, null);
}

package com.red_escuela.backend.billing.run.repository;

import java.math.BigDecimal;

public interface MonthlyInvoiceRunIssuedTotalRow {
    Long getRunId();

    String getCurrency();

    BigDecimal getTotal();
}

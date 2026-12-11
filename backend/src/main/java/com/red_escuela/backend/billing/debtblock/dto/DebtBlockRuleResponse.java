package com.red_escuela.backend.billing.debtblock.dto;

import com.red_escuela.backend.billing.debtblock.domain.DebtBlockRule;
import com.red_escuela.backend.billing.invoice.domain.InvoiceType;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.DebtBlockContext;

import java.util.List;

public record DebtBlockRuleResponse(DebtBlockContext context, boolean blocks, int maxOverdueDocuments, List<InvoiceType> countedInvoiceTypes,
                                    long version, BillingMode billingMode, boolean effective) {

    public static DebtBlockRuleResponse from(DebtBlockRule rule, BillingMode mode) {
        return new DebtBlockRuleResponse(rule.getContext(), rule.isBlocks(), rule.getMaxOverdueDocuments(), rule.countedTypes(), rule.getVersion(), mode,
                rule.isBlocks() && mode == BillingMode.FULL);
    }
}

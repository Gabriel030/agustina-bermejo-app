package com.red_escuela.backend.billing.operation;

public enum DirectApplicationPermission {
    PRICING_AND_CONFIGURATION("billing.apply_pricing_and_configuration_without_approval"),
    ADJUSTMENTS("billing.apply_adjustments_without_approval"),
    REFUNDS_AND_DEBT_BLOCKS("billing.apply_refunds_and_debt_blocks_without_approval"),
    BACKDATED_CASH_PAYMENT("billing.register_backdated_cash_payment");

    private final String code;

    DirectApplicationPermission(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

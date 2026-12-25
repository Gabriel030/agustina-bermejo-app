package com.red_escuela.backend.billing.operation;

public enum DirectApplicationPermission {
    PRICING_AND_CONFIGURATION("billing.apply_pricing_and_configuration_without_approval"),
    ADJUSTMENTS("billing.apply_adjustments_without_approval");

    private final String code;

    DirectApplicationPermission(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}

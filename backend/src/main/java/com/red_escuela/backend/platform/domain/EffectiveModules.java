package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.platform.model.FeatureCode;

public record EffectiveModules(BillingMode billingMode, FeatureSnapshot snapshot) {

    public boolean billingEnabled() {
        return billingMode.isEnabled();
    }

    public boolean analyticsEnabled() {
        return snapshot.isEnabled(FeatureCode.ANALYTICS);
    }

    public boolean crmEnabled() {
        return snapshot.isEnabled(FeatureCode.CRM);
    }

    public boolean chatEnabled() {
        return snapshot.isEnabled(FeatureCode.CHAT);
    }

    public boolean availableWithBilling(FeatureCode code) {
        return billingEnabled() && snapshot.isEnabled(code);
    }
}

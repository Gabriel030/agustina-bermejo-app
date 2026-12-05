package com.red_escuela.backend.platform.guard;

import com.red_escuela.backend.platform.api.BillingModeGate;
import com.red_escuela.backend.platform.api.FeatureQuery;
import com.red_escuela.backend.platform.model.FeatureCode;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.platform.exception.UnknownGuardedModuleException;
import org.springframework.stereotype.Component;

@Component
public class ModuleGuard {

    private final BillingModeGate billingModeGate;

    private final FeatureQuery featureQuery;

    public ModuleGuard(BillingModeGate billingModeGate, FeatureQuery featureQuery) {
        this.billingModeGate = billingModeGate;
        this.featureQuery = featureQuery;
    }

    public boolean permits(RequiresModule requirement) {
        if (RequiresModule.BILLING.equals(requirement.value())) {
            return billingModeGate.allows(requirement.minMode());
        }
        if (RequiresModule.ANALYTICS.equals(requirement.value())) {
            return featureQuery.isEnabled(FeatureCode.ANALYTICS);
        }
        throw new UnknownGuardedModuleException(requirement.value());
    }
}

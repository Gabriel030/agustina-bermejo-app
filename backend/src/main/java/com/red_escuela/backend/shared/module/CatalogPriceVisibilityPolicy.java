package com.red_escuela.backend.shared.module;

import com.red_escuela.backend.shared.permission.PermissionGate;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
public class CatalogPriceVisibilityPolicy {

    public static final String VIEW_PRICES_WHEN_BILLING_OFF_PERMISSION = "catalog.view_prices_when_billing_off";

    private final CurrentBillingModePort billingMode;
    private final PermissionGate permissionGate;

    public CatalogPriceVisibilityPolicy(CurrentBillingModePort billingMode, PermissionGate permissionGate) {
        this.billingMode = billingMode;
        this.permissionGate = permissionGate;
    }

    public boolean hidesPrices(HttpMethod method, Authentication authentication) {
        return HttpMethod.GET.equals(method)
                && !billingMode.currentMode().isEnabled()
                && !permissionGate.allows(authentication, VIEW_PRICES_WHEN_BILLING_OFF_PERMISSION);
    }
}

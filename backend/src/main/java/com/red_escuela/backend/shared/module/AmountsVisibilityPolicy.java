package com.red_escuela.backend.shared.module;

import com.red_escuela.backend.shared.permission.PermissionGate;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
public class AmountsVisibilityPolicy {

    public static final String VIEW_AMOUNTS_PERMISSION = "billing.view_amounts";

    private final PermissionGate permissionGate;

    public AmountsVisibilityPolicy(PermissionGate permissionGate) {
        this.permissionGate = permissionGate;
    }

    public boolean hidesAmounts(HttpMethod method, Authentication authentication) {
        return HttpMethod.GET.equals(method) && !permissionGate.allows(authentication, VIEW_AMOUNTS_PERMISSION);
    }
}

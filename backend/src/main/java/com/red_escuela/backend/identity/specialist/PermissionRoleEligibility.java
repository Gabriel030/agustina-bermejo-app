package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.Permission;

import java.util.Map;
import java.util.Set;

final class PermissionRoleEligibility {

    private static final String BILLING_MODULE = "billing";
    private static final Set<String> BILLING_STAFF_ROLES = Set.of("DIRECTOR", "SUBDIRECTOR", "ADMINISTRATIVO", "PRECEPTOR");
    private static final Set<String> BILLING_FINANCE_ROLES = Set.of("DIRECTOR", "SUBDIRECTOR", "ADMINISTRATIVO");
    private static final Set<String> BILLING_PERMISSIONS_FOR_ANY_ROLE = Set.of("billing.view_amounts");
    private static final Map<String, Set<String>> ELIGIBLE_ROLES_BY_PERMISSION = Map.of(
            "billing.read_student_billing", BILLING_FINANCE_ROLES,
            "billing.read_student_billing_overview", BILLING_FINANCE_ROLES,
            "billing.read_bank_transfer_receipts", BILLING_FINANCE_ROLES);

    private PermissionRoleEligibility() {
    }

    static boolean isEligible(Permission permission, String role) {
        Set<String> declared = ELIGIBLE_ROLES_BY_PERMISSION.get(permission.getCode());
        if (declared != null) {
            return declared.contains(role);
        }
        if (BILLING_PERMISSIONS_FOR_ANY_ROLE.contains(permission.getCode())) {
            return true;
        }
        if (BILLING_MODULE.equals(permission.getModule())) {
            return BILLING_STAFF_ROLES.contains(role);
        }
        return true;
    }
}

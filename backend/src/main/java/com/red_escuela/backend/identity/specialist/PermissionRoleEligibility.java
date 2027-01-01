package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.MoneyAccess;
import com.red_escuela.backend.identity.entity.Permission;
import com.red_escuela.backend.identity.entity.Role;

import java.util.Set;

final class PermissionRoleEligibility {

    private static final String BILLING_MODULE = "billing";
    private static final Set<String> BILLING_PERMISSIONS_FOR_ANY_ROLE = Set.of("billing.view_amounts");
    private static final Set<String> BILLING_PERMISSIONS_FOR_FINANCE_ROLES = Set.of(
            "billing.read_student_billing", "billing.read_student_billing_overview", "billing.read_bank_transfer_receipts");
    private static final Set<String> MONEY_NOTICE_PERMISSIONS = Set.of(
            "notice.discount_supervision", "notice.payment_proof_secretariat", "notice.collection_supervision",
            "notice.payment_reversal_supervision", "notice.billing_run_supervision");
    private static final Set<String> STAFF_ONLY_PERMISSIONS = Set.of(
            "crm.approve_budget_exception", "crm.approve_discount_offer_above_threshold", "crm.configure_discount_offer_threshold",
            "crm.manage_budget", "crm.manage_campaign", "crm.reassign_collection",
            "enrollment.decide_director_approval_request", "enrollment.read_director_approval_requests",
            "identity.read_permission_grid");

    private PermissionRoleEligibility() {
    }

    static boolean isEligible(Permission permission, Role role) {
        String code = permission.getCode();
        if (BILLING_PERMISSIONS_FOR_FINANCE_ROLES.contains(code)) {
            return role.getMoneyAccess() == MoneyAccess.FINANCE;
        }
        if (BILLING_PERMISSIONS_FOR_ANY_ROLE.contains(code)) {
            return true;
        }
        if (BILLING_MODULE.equals(permission.getModule()) || MONEY_NOTICE_PERMISSIONS.contains(code)) {
            return role.getMoneyAccess() != MoneyAccess.NONE;
        }
        if (STAFF_ONLY_PERMISSIONS.contains(code)) {
            return role.isStaff();
        }
        return true;
    }
}

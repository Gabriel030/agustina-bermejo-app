package com.red_escuela.backend.identity.dto;

import java.util.Set;

public enum PermissionActionKind {
    VIEW,
    CHANGE,
    MONEY;

    private static final Set<String> VIEW_MODULES = Set.of("menu", "notice");
    private static final Set<String> VIEW_ACTION_PREFIXES = Set.of("read", "view", "preview", "download", "access_all", "simulate");
    private static final Set<String> VIEW_EXCEPTIONS = Set.of(
            "academicstructure.resolution_view", "audit.read", "billing.validate_discount_definition", "certificate.document_settings_view",
            "certificate.exam_candidates_view", "certificate.exceptions_view", "certificate.exceptions_view_all",
            "certificate.regular_requests_view", "certificate.regular_settings_view", "certificate.regular_view",
            "certificate.signers_view", "certificate.templates_preview_draft", "certificate.templates_view",
            "catalog.view_prices_when_billing_off", "evaluation.view_closure_as_staff");
    private static final Set<String> BILLING_CHANGES_WITHOUT_MONEY = Set.of(
            "billing.manage_reminder_config", "billing.save_forecast_snapshot");
    private static final Set<String> MONEY_OUTSIDE_BILLING = Set.of(
            "certificate.exceptions_approve", "certificate.exceptions_create_direct", "crm.approve_budget_exception",
            "crm.approve_discount_offer", "crm.approve_discount_offer_above_threshold",
            "crm.configure_discount_offer_threshold", "crm.manage_budget", "crm.manage_collection",
            "crm.reassign_collection", "crm.request_discount_offer", "enrollment.advance_billing_year",
            "enrollment.create_ad_hoc_invoice", "enrollment.grant_enrollment_fee_exemption",
            "enrollment.revoke_enrollment_fee_exemption", "platform.change_payment_methods");

    public static PermissionActionKind classify(String code) {
        String module = code.substring(0, code.indexOf('.'));
        String action = code.substring(code.indexOf('.') + 1);
        if (VIEW_MODULES.contains(module) || VIEW_EXCEPTIONS.contains(code)
                || VIEW_ACTION_PREFIXES.stream().anyMatch(prefix -> action.equals(prefix) || action.startsWith(prefix + "_"))) {
            return VIEW;
        }
        if (MONEY_OUTSIDE_BILLING.contains(code)
                || ("billing".equals(module) && !BILLING_CHANGES_WITHOUT_MONEY.contains(code))) {
            return MONEY;
        }
        return CHANGE;
    }
}

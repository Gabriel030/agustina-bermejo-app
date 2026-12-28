package com.red_escuela.backend.security;

import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import com.red_escuela.backend.testsupport.SlowTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

@SlowTest(reason = "recorre los endpoints monetarios de billing fijados al Director contra el contexto completo")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class BillingFixedToDirectorPermissionsIT extends AuthorizationMatrixSupport {

    private static final List<String> ADMINISTRATIVE_CODES = List.of(
            "billing.retry_draft_invoice_items", "billing.approve_draft_invoices", "billing.discard_draft_invoices",
            "billing.manage_discount_definition", "billing.grant_student_discount", "billing.revoke_student_discount",
            "billing.propose_price_change", "billing.manage_year_billing_cohorts", "billing.withdraw_authorization_request",
            "billing.request_advance_enrollment_fee");

    private static final List<String> DIRECTOR_ONLY_CODES = List.of(
            "billing.run_billing", "billing.issue_monthly_invoices_manually", "billing.manage_promotion", "billing.cancel_price_version",
            "billing.manage_payment_plan_options", "billing.manage_year_billing_template", "billing.set_late_payment_settings",
            "billing.manage_payment_gateway", "billing.decide_authorization_request", "billing.publish_annual_upfront_terms",
            "billing.preview_monthly_run_cancellation", "billing.cancel_monthly_run_invoices");

    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private PermissionSnapshotCache cache;

    @AfterEach
    void restoreSeededGrants() {
        jdbcTemplate.update("delete from role_permission where permission_id in (select id from permission where code in (" + placeholders() + "))", batchCodes().toArray());
        for (String code : ADMINISTRATIVE_CODES) {
            jdbcTemplate.update("insert into role_permission (role, permission_id) select 'ADMINISTRATIVO', id from permission where code = ?", code);
        }
        jdbcTemplate.update("insert into role_permission (role, permission_id) select 'DIRECTOR', id from permission where code in (" + placeholders() + ")", batchCodes().toArray());
        jdbcTemplate.update("delete from role_permission where role = 'PRECEPTOR' and permission_id in (select id from permission where code in ('billing.revoke_payment_approval', 'billing.decide_authorization_request'))");
        cache.invalidate();
    }

    private static List<String> batchCodes() {
        List<String> all = new ArrayList<>(ADMINISTRATIVE_CODES);
        all.addAll(DIRECTOR_ONLY_CODES);
        return all;
    }

    private static String placeholders() {
        return String.join(",", Collections.nCopies(batchCodes().size(), "?"));
    }

    private Map<String, MappedEndpoint> endpointsByKey() {
        return mappedEndpoints().stream().collect(Collectors.toMap(MappedEndpoint::key, Function.identity(), (first, second) -> first));
    }

    private List<AuthorizationMatrixRow> rowsGatedBy(Set<String> codes) {
        Map<String, MappedEndpoint> endpoints = endpointsByKey();
        return AuthorizationMatrixFile.read().stream()
                .filter(row -> endpoints.containsKey(row.key()))
                .filter(row -> {
                    RequiresPermission annotation = endpoints.get(row.key()).handler().getMethodAnnotation(RequiresPermission.class);
                    return annotation != null && codes.contains(annotation.code());
                })
                .toList();
    }

    private AuthorizationMatrixRow rowOf(String key) {
        return AuthorizationMatrixFile.read().stream().filter(row -> row.key().equals(key)).findFirst().orElseThrow();
    }

    private boolean isRefusedByTheGate(AuthorizationMatrixRow row, MatrixRole role) throws Exception {
        int status = statusOf(endpointsByKey().get(row.key()), row.body() == null ? "" : row.body(), role);
        return status == 403 && lastResponseBody.endsWith(" EX null");
    }

    @Test
    void everyPermissionOfTheMonetaryBatchIsSensitiveAndOnlyTheAdministrativeOnesAreSeededBesidesTheDirector() {
        List<String> sensitive = jdbcTemplate.queryForList("select code from permission where sensitive and code in (" + placeholders() + ")", String.class, batchCodes().toArray());
        assertThat(sensitive).containsExactlyInAnyOrderElementsOf(batchCodes());
        List<String> seeded = jdbcTemplate.queryForList(
                "select p.code from role_permission rp join permission p on p.id = rp.permission_id where rp.role <> 'DIRECTOR' and p.code in (" + placeholders() + ")", String.class, batchCodes().toArray());
        assertThat(seeded).containsExactlyInAnyOrderElementsOf(ADMINISTRATIVE_CODES);
    }

@Test
void theGridDelegatesADirectorOnlyPermissionOnceConfirmedAndOpensTheEndpoint() throws Exception {
    AuthorizationMatrixRow executionRow = rowOf("POST /billing-runs/executions");
    assertThat(isRefusedByTheGate(executionRow, MatrixRole.ADMINISTRATIVO)).isTrue();
    assertThat(tryToDelegateThroughTheGrid("ADMINISTRATIVO", "billing.run_billing")).isEqualTo(200);
    assertThat(isRefusedByTheGate(executionRow, MatrixRole.ADMINISTRATIVO)).isFalse();
    assertThat(isRefusedByTheGate(executionRow, MatrixRole.PRECEPTOR)).isTrue();
    assertThat(isRefusedByTheGate(executionRow, MatrixRole.DIRECTOR)).isFalse();
}

@Test
void thePaymentApprovalRevocationCanBeDelegatedAndStaysClosedToTheOtherRoles() throws Exception {
    AuthorizationMatrixRow row = rowOf("POST /payments/{paymentId}/approval-revocation");
    assertThat(isRefusedByTheGate(row, MatrixRole.PRECEPTOR)).isTrue();
    assertThat(tryToDelegateThroughTheGrid("PRECEPTOR", "billing.revoke_payment_approval")).isEqualTo(200);
    assertThat(isRefusedByTheGate(row, MatrixRole.PRECEPTOR)).isFalse();
    assertThat(isRefusedByTheGate(row, MatrixRole.ADMINISTRATIVO)).isTrue();
    assertThat(isRefusedByTheGate(row, MatrixRole.DIRECTOR)).isFalse();
}

@Test
void theDecisionOfTheAuthorizationRequestPassesTheGateOnlyAfterTheGridDelegatesIt() throws Exception {
    MappedEndpoint approve = endpointsByKey().get("POST /authorization-requests/{id}/approve");
    Long requestId = ownership.resourceIdFor(OwnershipKind.AUTHORIZATION_REQUEST);
    String token = fixtures.tokenFor(MatrixRole.PRECEPTOR);

    assertThat(statusWithToken(approve, "", token, requestId)).isEqualTo(403);
    assertThat(lastResponseBody).endsWith(" EX null");

    assertThat(tryToDelegateThroughTheGrid("PRECEPTOR", "billing.decide_authorization_request")).isEqualTo(200);

    statusWithToken(approve, "", token, requestId);
    assertThat(lastResponseBody).doesNotEndWith(" EX null");
}

@Test
void delegatingAMonetaryPermissionWithoutConfirmationIsRefused() throws Exception {
    String body = "{\"reason\":\"Delegar permiso\",\"sensitiveConfirmed\":false,\"changes\":[{\"role\":\"ADMINISTRATIVO\",\"permissionCode\":\"billing.run_billing\",\"granted\":true}]}";
    var result = mockMvc.perform(put("/permissions/grid")
            .header("Authorization", "Bearer " + fixtures.tokenFor(MatrixRole.DIRECTOR)).contentType("application/json").content(body)).andReturn();
    assertThat(result.getResponse().getStatus()).isEqualTo(422);
    assertThat(result.getResponse().getContentAsString()).contains("SENSITIVE_PERMISSION_CONFIRMATION_REQUIRED");
}

    @Test
    void administrativeAndPreceptorAreRefusedAndTheDirectorReachesEveryEndpointOfTheFixedToDirectorPermissions() throws Exception {
        List<AuthorizationMatrixRow> rows = rowsGatedBy(Set.copyOf(DIRECTOR_ONLY_CODES));
        assertThat(rows).hasSizeGreaterThanOrEqualTo(DIRECTOR_ONLY_CODES.size());
        for (AuthorizationMatrixRow row : rows) {
            assertThat(isRefusedByTheGate(row, MatrixRole.ADMINISTRATIVO)).as(row.key()).isTrue();
            assertThat(isRefusedByTheGate(row, MatrixRole.PRECEPTOR)).as(row.key()).isTrue();
            assertThat(isRefusedByTheGate(row, MatrixRole.DIRECTOR)).as(row.key()).isFalse();
        }
    }
}

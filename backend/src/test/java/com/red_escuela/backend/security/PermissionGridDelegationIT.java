package com.red_escuela.backend.security;

import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import com.red_escuela.backend.testsupport.SlowTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@SlowTest(reason = "delega y revoca permisos de la grilla y verifica la decision de cada endpoint contra el contexto completo")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class PermissionGridDelegationIT extends AuthorizationMatrixSupport {

    record Grant(String endpointKey, MatrixRole role, String permissionCode) {
        @Override
        public String toString() {
            return role + " " + permissionCode + " on " + endpointKey;
        }
    }

    static Stream<Grant> grantsThatOpenAnEndpoint() {
        return Stream.of(
                new Grant("POST /academic-offering-cycles/{id}/approve", MatrixRole.PRECEPTOR, "academicstructure.review_offering_cycle"),
                new Grant("POST /course-sections/{id}/closure/approve", MatrixRole.PRECEPTOR, "evaluation.approve_commission_closure"),
                new Grant("GET /notification-metrics/collection-reminders", MatrixRole.ALUMNO, "notification.read_collection_reminder_metrics"),
                new Grant("GET /waitlists", MatrixRole.ALUMNO, "enrollment.read_waitlists"),
                new Grant("POST /waitlists/{kind}/entries/{enrollmentId}/remove", MatrixRole.PRECEPTOR, "enrollment.manage_waitlist"),
                new Grant("POST /program-enrollments/{id}/invoices/ad-hoc", MatrixRole.PRECEPTOR, "enrollment.create_ad_hoc_invoice"),
                new Grant("POST /refunds/{refundId}/completion", MatrixRole.PRECEPTOR, "billing.complete_refund"),
                new Grant("POST /refunds/{refundId}/failure", MatrixRole.PRECEPTOR, "billing.fail_refund"),
                new Grant("POST /chargebacks/{chargebackId}/reversal", MatrixRole.PRECEPTOR, "billing.reverse_chargeback"),
                new Grant("POST /payments/{paymentId}/chargebacks", MatrixRole.PRECEPTOR, "billing.register_chargeback"),
                new Grant("POST /invoices/{invoiceId}/credit-notes", MatrixRole.PRECEPTOR, "billing.issue_credit_note"),
                new Grant("POST /invoices/{invoiceId}/cancellations", MatrixRole.PRECEPTOR, "billing.cancel_invoice"),
                new Grant("POST /students/{studentId}/current-account/allocations", MatrixRole.PRECEPTOR, "billing.allocate_account_credit"),
                new Grant("POST /students/{studentId}/refund-requests", MatrixRole.PRECEPTOR, "billing.request_refund"),
                new Grant("GET /billing-configuration/COLLECTION_REMINDERS/topics/COLLECTION_REMINDERS/versions", MatrixRole.PRECEPTOR, "billing.read_reminder_config"),
                new Grant("GET /billing-configuration/collection-reminder-schedules", MatrixRole.PRECEPTOR, "billing.read_reminder_config"),
                new Grant("GET /billing/metrics/first-month", MatrixRole.PRECEPTOR, "billing.read_billing_metrics"),
                new Grant("GET /program-enrollments/{id}/payment-standing/history", MatrixRole.PRECEPTOR, "billing.read_payment_standing_history"),
                new Grant("GET /financial-dashboard/debtors/page", MatrixRole.ADMINISTRATIVO, "billing.read_debtors"),
                new Grant("GET /discount-definitions", MatrixRole.PRECEPTOR, "billing.read_discounts"),
                new Grant("GET /annual-upfront-requests", MatrixRole.PRECEPTOR, "billing.read_annual_upfront"),
                new Grant("POST /invoices/{invoiceId}/cancellations/preview", MatrixRole.PRECEPTOR, "billing.preview_invoice_cancellation"),
                new Grant("POST /students/{studentId}/cash-payments/preview", MatrixRole.PRECEPTOR, "billing.preview_cash_payment"),
                new Grant("GET /prices", MatrixRole.PRECEPTOR, "billing.read_prices"),
                new Grant("POST /payments/{paymentId}/approval-revocation/preview", MatrixRole.ADMINISTRATIVO, "billing.preview_approval_revocation"),
                new Grant("GET /annual-upfront-terms/versions", MatrixRole.ADMINISTRATIVO, "billing.read_annual_upfront_terms_versions"),
                new Grant("POST /program-enrollments/{id}/student-discounts", MatrixRole.PRECEPTOR, "billing.grant_student_discount"),
                new Grant("POST /program-enrollments/{id}/advance-enrollment-fee", MatrixRole.PRECEPTOR, "billing.request_advance_enrollment_fee"));
    }

    static Stream<Grant> billingGrantsThatOpenAnEndpoint() {
        return grantsThatOpenAnEndpoint().filter(grant -> grant.permissionCode().startsWith("billing."));
    }

    static Stream<Grant> seededGrantsThatCloseAnEndpointOnceRemoved() {
        return Stream.of(
                new Grant("POST /students/{studentId}/cash-payments", MatrixRole.ADMINISTRATIVO, "billing.register_cash_payment"),
                new Grant("POST /student-discounts/{id}/revocation", MatrixRole.ADMINISTRATIVO, "billing.revoke_student_discount"),
                new Grant("GET /certificate-signatories", MatrixRole.ADMINISTRATIVO, "certificate.signers_view"),
                new Grant("POST /exam-boards/{id}/exam-certificates/batch", MatrixRole.ADMINISTRATIVO, "certificate.exam_issue_batch"),
                new Grant("POST /exam-boards/{id}/exam-certificates/batch", MatrixRole.DOCENTE, "certificate.exam_issue_batch"));
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private PermissionSnapshotCache cache;

    private final List<Grant> insertedGrants = new ArrayList<>();
    private final List<Grant> deletedGrants = new ArrayList<>();

    @AfterEach
    void restoreTheSeededGrid() {
        for (Grant grant : insertedGrants) {
            deleteGrant(grant);
        }
        for (Grant grant : deletedGrants) {
            deleteGrant(grant);
            jdbcTemplate.update("insert into role_permission (role, permission_id) select ?, id from permission where code = ?", grant.role().name(), grant.permissionCode());
        }
        insertedGrants.clear();
        deletedGrants.clear();
        cache.invalidate();
    }

    private void deleteGrant(Grant grant) {
        jdbcTemplate.update("delete from role_permission where role = ? and permission_id = (select id from permission where code = ?)", grant.role().name(), grant.permissionCode());
    }

    private Map<String, MappedEndpoint> endpointsByKey() {
        return mappedEndpoints().stream().collect(Collectors.toMap(MappedEndpoint::key, Function.identity(), (first, second) -> first));
    }

    private String bodyOf(String key) {
        return AuthorizationMatrixFile.read().stream()
                .filter(row -> row.key().equals(key))
                .map(AuthorizationMatrixRow::body)
                .findFirst()
                .map(body -> body == null ? "" : body)
                .orElseThrow();
    }

    private boolean isRefusedByTheGate(String key, MatrixRole role) throws Exception {
        MappedEndpoint endpoint = endpointsByKey().get(key);
        assertThat(endpoint).as(key).isNotNull();
        int status = statusOf(endpoint, bodyOf(key), role);
        return status == 403 && lastResponseBody.endsWith(" EX null");
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("grantsThatOpenAnEndpoint")
    void grantingAPermissionOfTheGridOpensTheEndpointToTheRoleAndOnlyToIt(Grant grant) throws Exception {
        assertThat(isRefusedByTheGate(grant.endpointKey(), grant.role())).as("before").isTrue();

        jdbcTemplate.update("insert into role_permission (role, permission_id) select ?, id from permission where code = ?", grant.role().name(), grant.permissionCode());
        insertedGrants.add(grant);
        cache.invalidate();

        assertThat(isRefusedByTheGate(grant.endpointKey(), grant.role())).as("after " + lastResponseBody).isFalse();
        MatrixRole bystander = grant.role() == MatrixRole.DOCENTE ? MatrixRole.ALUMNO : MatrixRole.DOCENTE;
        assertThat(isRefusedByTheGate(grant.endpointKey(), bystander)).as("another role " + bystander).isTrue();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("seededGrantsThatCloseAnEndpointOnceRemoved")
    void removingASeededPermissionOfTheGridClosesTheEndpointToTheRoleButNotToTheDirector(Grant grant) throws Exception {
        assertThat(isRefusedByTheGate(grant.endpointKey(), grant.role())).as("before").isFalse();

        deleteGrant(grant);
        deletedGrants.add(grant);
        cache.invalidate();

        assertThat(isRefusedByTheGate(grant.endpointKey(), grant.role())).as("after").isTrue();
        assertThat(isRefusedByTheGate(grant.endpointKey(), MatrixRole.DIRECTOR)).as("director").isFalse();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("billingGrantsThatOpenAnEndpoint")
    void theGridRejectsBillingPermissionsForDocenteAndAlumnoAndLeavesTheEndpointClosedToThem(Grant grant) throws Exception {
        assertThat(tryToDelegateThroughTheGrid("DOCENTE", grant.permissionCode())).as(lastResponseBody).isEqualTo(422);
        assertThat(tryToDelegateThroughTheGrid("ALUMNO", grant.permissionCode())).as(lastResponseBody).isEqualTo(422);

        assertThat(isRefusedByTheGate(grant.endpointKey(), MatrixRole.DOCENTE)).as("docente").isTrue();
        assertThat(isRefusedByTheGate(grant.endpointKey(), MatrixRole.ALUMNO)).as("alumno").isTrue();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("billingGrantsThatOpenAnEndpoint")
    void theGridAcceptsTheBillingPermissionForAnEligibleRoleAndOnlyThatRoleGetsIn(Grant grant) throws Exception {
        assertThat(isRefusedByTheGate(grant.endpointKey(), grant.role())).as("before").isTrue();

        assertThat(tryToDelegateThroughTheGrid(grant.role().name(), grant.permissionCode())).as(lastResponseBody).isEqualTo(200);
        insertedGrants.add(grant);

        assertThat(isRefusedByTheGate(grant.endpointKey(), grant.role())).as("after " + lastResponseBody).isFalse();
        assertThat(isRefusedByTheGate(grant.endpointKey(), MatrixRole.DOCENTE)).as("docente").isTrue();
        assertThat(isRefusedByTheGate(grant.endpointKey(), MatrixRole.ALUMNO)).as("alumno").isTrue();
    }
}

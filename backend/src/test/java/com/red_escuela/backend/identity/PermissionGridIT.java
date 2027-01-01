package com.red_escuela.backend.identity;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import com.red_escuela.backend.testsupport.GatePermissionProbeConfiguration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles({"test", "gate-probe"})
@Import(GatePermissionProbeConfiguration.class)
class PermissionGridIT extends AbstractIntegrationTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    JdbcTemplate jdbcTemplate;
    @Autowired
    PermissionSnapshotCache cache;

    @AfterEach
    void restoreGrid() {
        jdbcTemplate.update("delete from role_permission where role = 'ADMINISTRATIVO' and permission_id in (select id from permission where code in ('audit.read', 'announcement.create'))");
        jdbcTemplate.update("delete from role_permission where role in ('DOCENTE', 'ALUMNO', 'PRECEPTOR') and permission_id in (select id from permission where code = 'billing.read_billing_metrics')");
        jdbcTemplate.update("delete from audit_log where action in ('PERMISSION_GRID_CHANGED', 'PERMISSION_SENSITIVE_CHANGED')");
        jdbcTemplate.update("delete from role_permission where permission_id in (select id from permission where code = 'announcement.fixed_probe')");
        jdbcTemplate.update("delete from permission where code = 'announcement.fixed_probe'");
        jdbcTemplate.update("delete from role_permission where role = 'DOCENTE' and permission_id = (select id from permission where code = 'announcement.create')");
        jdbcTemplate.update("insert into role_permission (role, permission_id) select 'DOCENTE', id from permission where code = 'announcement.create'");
        jdbcTemplate.update("delete from role_permission where role = 'DIRECTOR' and permission_id = (select id from permission where code = 'announcement.create')");
        jdbcTemplate.update("insert into role_permission (role, permission_id) select 'DIRECTOR', id from permission where code = 'announcement.create'");
        cache.invalidate();
    }

    private int callCreateAs(String role) throws Exception {
        return mockMvc.perform(get("/grid-probe/create").with(user("7").roles(role))).andReturn().getResponse().getStatus();
    }

    private String body(String role, boolean granted, String permissionCode, String reason) {
        return "{\"reason\":\"" + reason + "\",\"changes\":[{\"role\":\"" + role + "\",\"permissionCode\":\""
                + permissionCode + "\",\"granted\":" + granted + "}]}";
    }

    private int updateGrid(String json) throws Exception {
        return mockMvc.perform(put("/permissions/grid").with(user("director-it").roles("DIRECTOR"))
                .contentType(APPLICATION_JSON).content(json)).andReturn().getResponse().getStatus();
    }

    @Test
    void editingTheGridChangesTheAccess() throws Exception {
        assertThat(callCreateAs("DOCENTE")).isEqualTo(200);

        assertThat(updateGrid(body("DOCENTE", false, "announcement.create", "Quitar permiso de prueba"))).isEqualTo(200);
        assertThat(callCreateAs("DOCENTE")).isEqualTo(403);

        assertThat(updateGrid(body("DOCENTE", true, "announcement.create", "Devolver permiso de prueba"))).isEqualTo(200);
        assertThat(callCreateAs("DOCENTE")).isEqualTo(200);
    }

    @Test
    void gridDecidesForTheDirectorToo() throws Exception {
        assertThat(callCreateAs("DIRECTOR")).isEqualTo(200);

        assertThat(updateGrid(body("DIRECTOR", false, "announcement.create", "Quitar permiso al Director"))).isEqualTo(200);
        assertThat(callCreateAs("DIRECTOR")).isEqualTo(403);

        assertThat(updateGrid(body("DIRECTOR", true, "announcement.create", "Devolver permiso al Director"))).isEqualTo(200);
        assertThat(callCreateAs("DIRECTOR")).isEqualTo(200);
    }

    private String sensitiveBody(String role, boolean granted, boolean confirmed) {
        return "{\"reason\":\"Delegar auditoria por ausencia\",\"sensitiveConfirmed\":" + confirmed
                + ",\"changes\":[{\"role\":\"" + role + "\",\"permissionCode\":\"audit.read\",\"granted\":" + granted + "}]}";
    }

    private int readAuditLogAs(String role) throws Exception {
        return mockMvc.perform(get("/audit-log").with(user("7").roles(role))).andReturn().getResponse().getStatus();
    }

    @Test
    void delegatingSensitiveAuditReadOpensAccessAndRevokingItClosesAgain() throws Exception {
        assertThat(readAuditLogAs("ADMINISTRATIVO")).isEqualTo(403);

        assertThat(updateGrid(sensitiveBody("ADMINISTRATIVO", true, true))).isEqualTo(200);
        assertThat(readAuditLogAs("ADMINISTRATIVO")).isEqualTo(200);
        assertThat(readAuditLogAs("DIRECTOR")).isEqualTo(200);

        assertThat(updateGrid(sensitiveBody("ADMINISTRATIVO", false, true))).isEqualTo(200);
        assertThat(readAuditLogAs("ADMINISTRATIVO")).isEqualTo(403);
        assertThat(readAuditLogAs("DIRECTOR")).isEqualTo(200);
    }

    @Test
    void sensitiveChangeWithoutConfirmationIsRejectedAndChangesNothing() throws Exception {
        mockMvc.perform(put("/permissions/grid").with(user("director-it").roles("DIRECTOR")).contentType(APPLICATION_JSON)
                        .content(sensitiveBody("ADMINISTRATIVO", true, false)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("SENSITIVE_PERMISSION_CONFIRMATION_REQUIRED"));
        assertThat(updateGrid(sensitiveBody("ADMINISTRATIVO", true, false).replace("\"sensitiveConfirmed\":false,", ""))).isEqualTo(422);
        assertThat(readAuditLogAs("ADMINISTRATIVO")).isEqualTo(403);
        assertThat(jdbcTemplate.queryForObject("select count(*) from audit_log where action = 'PERMISSION_SENSITIVE_CHANGED'", Integer.class)).isZero();
    }

    @Test
    void revokingSensitivePermissionWithoutConfirmationIsRejectedAndChangesNothing() throws Exception {
        assertThat(updateGrid(sensitiveBody("ADMINISTRATIVO", true, true))).isEqualTo(200);
        assertThat(updateGrid(sensitiveBody("ADMINISTRATIVO", false, false))).isEqualTo(422);
        assertThat(updateGrid(sensitiveBody("ADMINISTRATIVO", false, false).replace("\"sensitiveConfirmed\":false,", ""))).isEqualTo(422);
        assertThat(readAuditLogAs("ADMINISTRATIVO")).isEqualTo(200);
        assertThat(jdbcTemplate.queryForObject("select count(*) from audit_log where action = 'PERMISSION_SENSITIVE_CHANGED'", Integer.class)).isEqualTo(1);
    }

    @Test
    void unconfirmedSensitiveChangeRejectsTheWholeRequestIncludingNonSensitiveChanges() throws Exception {
        String mixed = "{\"reason\":\"Cambio mixto\",\"changes\":[{\"role\":\"PRECEPTOR\",\"permissionCode\":\"announcement.read\",\"granted\":true},"
                + "{\"role\":\"ADMINISTRATIVO\",\"permissionCode\":\"audit.read\",\"granted\":true}]}";
        assertThat(updateGrid(mixed)).isEqualTo(422);
        assertThat(jdbcTemplate.queryForObject("select count(*) from role_permission where role = 'PRECEPTOR' and permission_id = (select id from permission where code = 'announcement.read')", Integer.class)).isZero();
    }

    @Test
    void sensitiveChangeIsAuditedAsHighlightedEventWithRoleBeforeAfterAndReason() throws Exception {
        assertThat(updateGrid(sensitiveBody("ADMINISTRATIVO", true, true))).isEqualTo(200);
        assertThat(updateGrid(sensitiveBody("ADMINISTRATIVO", true, true))).isEqualTo(200);
        assertThat(updateGrid(sensitiveBody("ADMINISTRATIVO", false, true))).isEqualTo(200);
        List<java.util.Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select before_value, after_value, reason, actor_role from audit_log where action = 'PERMISSION_SENSITIVE_CHANGED' order by id");
        assertThat(rows).hasSize(2);
        assertThat(rows.get(0).get("before_value")).isEqualTo("audit.read:ADMINISTRATIVO:DENIED");
        assertThat(rows.get(0).get("after_value")).isEqualTo("audit.read:ADMINISTRATIVO:GRANTED");
        assertThat(rows.get(0).get("reason")).isEqualTo("Delegar auditoria por ausencia");
        assertThat(rows.get(0).get("actor_role")).isEqualTo("DIRECTOR");
        assertThat(rows.get(1).get("after_value")).isEqualTo("audit.read:ADMINISTRATIVO:DENIED");
        assertThat(jdbcTemplate.queryForObject("select count(*) from audit_log where action = 'PERMISSION_GRID_CHANGED'", Integer.class)).isZero();
    }

    @Test
    void unusedCertificatePermissionsAreNotInTheCatalogNorGranted() {
        assertThat(jdbcTemplate.queryForObject("select count(*) from permission where code in ('certificate.approve', 'certificate.audit_view')", Integer.class)).isZero();
        assertThat(jdbcTemplate.queryForObject("select count(*) from role_permission rp left join permission p on p.id = rp.permission_id where p.id is null", Integer.class)).isZero();
    }

    @Test
    void nonSensitivePermissionStillEditsWithoutConfirmation() throws Exception {
        assertThat(updateGrid(body("PRECEPTOR", true, "announcement.read", "Sin confirmacion reforzada"))).isEqualTo(200);
        jdbcTemplate.update("delete from role_permission where role = 'PRECEPTOR' and permission_id = (select id from permission where code = 'announcement.read')");
        cache.invalidate();
    }

    @Test
    void nonDirectorCannotDelegateSensitivePermissions() throws Exception {
        int status = mockMvc.perform(put("/permissions/grid").with(user("8").roles("ADMINISTRATIVO"))
                .contentType(APPLICATION_JSON).content(sensitiveBody("ADMINISTRATIVO", true, true))).andReturn().getResponse().getStatus();
        assertThat(status).isEqualTo(403);
        assertThat(jdbcTemplate.queryForObject("select count(*) from role_permission where role = 'ADMINISTRATIVO' and permission_id = (select id from permission where code = 'audit.read')", Integer.class)).isZero();
    }

    @Test
    void theSeededSensitivePermissionsAreExactlyTheCriticalOnesOfEachMigratedModule() throws Exception {
        assertThat(jdbcTemplate.queryForList("select code from permission where sensitive", String.class)).containsExactlyInAnyOrder("attendance.cancel_class_session", "attendance.justify", "attendance.review_change_request", "attendance.review_justification", "audit.read", "dataimport.commit", "dataimport.download", "dataimport.rollback", "dataimport.seal", "identity.create_staff", "identity.update_staff", "identity.withdraw_staff", "identity.reactivate_staff", "identity.reset_staff_password", "identity.withdraw_student", "identity.reactivate_student", "identity.reset_student_password", "identity.passkeys.revoke", "identity.read_student_withdrawal_reason", "identity.read_staff_failed_login_attempts", "identity.export_personal_data", "identity.change_staff_role", "platform.change_payment_methods", "platform.change_whatsapp_settings", "notification.confirm_broadcast", "notification.cancel_broadcast", "notification.send_invitation_wave", "document.debt-exception.issue", "notification.create_message_template", "notification.update_message_template", "notification.deactivate_message_template", "notification.create_whatsapp_template", "notification.update_whatsapp_template", "graduation.approve_request", "graduation.reject_request", "graduation.reissue_certificate", "graduation.review_imported_certificate", "certificate.revoke", "certificate.issue", "certificate.templates_manage", "certificate.signers_manage", "certificate.document_settings_manage", "certificate.regular_settings_manage", "certificate.exceptions_view_all", "certificate.exceptions_create_direct", "certificate.exceptions_approve", "certificate.exceptions_reject", "certificate.exam_issue_batch", "enrollment.change_subject_section", "enrollment.withdraw_subject", "enrollment.withdraw_enrollment", "enrollment.advance_billing_year", "enrollment.create_ad_hoc_invoice", "enrollment.grant_enrollment_fee_exemption", "enrollment.revoke_enrollment_fee_exemption", "enrollment.manage_waitlist", "enrollment.review_program_application", "enrollment.record_subject_equivalence", "enrollment.void_subject_equivalence", "evaluation.review_section_evaluation_config", "evaluation.publish_grades", "evaluation.authorize_grade_publication", "evaluation.record_exam_recovery", "evaluation.correct_published_grade", "evaluation.close_exam_board", "evaluation.record_exam_board_final_grades", "evaluation.confirm_commission_closure", "evaluation.approve_commission_closure", "evaluation.reopen_commission_closure", "evaluation.reopen_exam_board", "evaluation.manage_closure_exceptions", "evaluation.cancel_exam_board", "academicstructure.review_offering_cycle", "academicstructure.review_section_modification", "academicstructure.change_program_status", "academicstructure.change_course_status", "academicstructure.change_catalog_visibility", "academicstructure.delete_holiday", "academicstructure.review_subject", "academicstructure.change_subject_status", "academicstructure.change_section_status", "academicstructure.remove_section_instructor", "academicstructure.change_term_status", "academicstructure.correct_locked_plan", "academicstructure.manage_term_enrollment_window", "billing.register_cash_payment", "billing.register_annual_upfront_cash_payment", "billing.submit_bank_transfer_receipt", "billing.review_bank_transfer_receipt", "billing.revoke_payment_approval", "billing.register_chargeback", "billing.reverse_chargeback", "billing.request_refund", "billing.complete_refund", "billing.fail_refund", "billing.issue_credit_note", "billing.cancel_invoice", "billing.allocate_account_credit", "billing.run_billing", "billing.issue_monthly_invoices_manually", "billing.retry_draft_invoice_items", "billing.approve_draft_invoices", "billing.discard_draft_invoices", "billing.manage_discount_definition", "billing.grant_student_discount", "billing.revoke_student_discount", "billing.manage_promotion", "billing.propose_price_change", "billing.cancel_price_version", "billing.manage_payment_plan_options", "billing.manage_year_billing_template", "billing.manage_year_billing_cohorts", "billing.set_late_payment_settings", "billing.manage_payment_gateway", "billing.decide_authorization_request", "billing.withdraw_authorization_request", "billing.request_advance_enrollment_fee", "billing.apply_pricing_and_configuration_without_approval", "billing.apply_adjustments_without_approval", "billing.apply_refunds_and_debt_blocks_without_approval", "billing.register_backdated_cash_payment", "billing.publish_annual_upfront_terms", "billing.grant_debt_block_exception", "billing.revoke_debt_block_exception", "billing.preview_monthly_run_cancellation", "billing.cancel_monthly_run_invoices", "billing.undo_account_credit_allocation", "crm.manage_budget", "crm.approve_discount_offer", "crm.approve_budget_exception", "chat.review_conversation", "identity.manage_person_permissions", "billing.change_debt_block_rules", "billing.read_debt_block_rules", "crm.approve_discount_offer_above_threshold", "crm.configure_discount_offer_threshold", "crm.manage_campaign", "crm.reassign_collection", "enrollment.decide_director_approval_request", "enrollment.read_director_approval_requests", "identity.read_permission_grid", "identity.manage_roles", "identity.assign_roles");
        mockMvc.perform(get("/permissions/catalog").with(user("director-it").roles("DIRECTOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modules[?(@.module=='audit')].permissions[0].sensitive").value(org.hamcrest.Matchers.hasItem(true)))
                .andExpect(jsonPath("$.modules[?(@.module=='audit')].permissions[0].fixedToDirector").value(org.hamcrest.Matchers.hasItem(false)));
    }

    @Test
    void gridGrantsOfPreviouslyFixedPermissionsAreHonoredByTheGate() throws Exception {
        jdbcTemplate.update("insert into permission (code, module, description, fixed_to_director) values ('announcement.fixed_probe', 'announcement', 'Permiso de prueba', true)");
        jdbcTemplate.update("insert into role_permission (role, permission_id) select 'DOCENTE', id from permission where code = 'announcement.fixed_probe'");
        assertThat(mockMvc.perform(get("/grid-probe/fixed").with(user("7").roles("DOCENTE"))).andReturn().getResponse().getStatus()).isEqualTo(200);
    }

    @Test
    void permissionGridAdministrationCodesAreFixedToTheDirectorAndTheDeputyDirectorOnlyReadsTheGrid() {
        assertThat(jdbcTemplate.queryForList("select code from permission where module = 'identity' and code like '%permission_%' and fixed_to_director", String.class))
                .containsExactlyInAnyOrder("identity.manage_permission_grid", "identity.read_person_permissions", "identity.manage_person_permissions");
        assertThat(jdbcTemplate.queryForList("select code from permission where module = 'identity' and code like '%permission_grid' and director_irrevocable", String.class))
                .containsExactlyInAnyOrder("identity.read_permission_grid", "identity.manage_permission_grid");
        assertThat(jdbcTemplate.queryForList("select p.code from role_permission rp join permission p on p.id = rp.permission_id where rp.role = 'SUBDIRECTOR' and p.code like 'identity.%permission_%'", String.class))
                .containsExactlyInAnyOrder("identity.read_permission_grid", "identity.read_person_permissions");
    }

    @Test
    void aPermissionFixedToTheDirectorCannotBeRevokedFromHimAndTheGridDoesNotChange() throws Exception {
        String fixedCode = "identity.manage_permission_grid";
        assertThat(directorGrantsOf(fixedCode)).isEqualTo(1);
        mockMvc.perform(put("/permissions/grid").with(user("director-it").roles("DIRECTOR")).contentType(APPLICATION_JSON)
                        .content(body("DIRECTOR", false, fixedCode, "Quitar la administración de la grilla al Director")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DIRECTOR_FIXED_PERMISSION_NOT_REVOCABLE"));
        assertThat(directorGrantsOf(fixedCode)).isEqualTo(1);
    }

@Test
void theReadPermissionsTheFixedPermissionsDependOnCannotBeRevokedFromTheDirector() throws Exception {
    List<String> irrevocableCodes = List.of("billing.read_authorization_requests", "billing.read_billing_runs", "billing.read_late_payment_settings",
            "billing.read_prices", "billing.read_year_billing_templates", "billing.read_annual_upfront_terms_versions", "billing.read_discounts", "identity.manage_person_permissions", "identity.manage_permission_grid", "identity.read_permission_grid", "identity.manage_roles", "identity.assign_roles");
    assertThat(jdbcTemplate.queryForList("select code from permission where director_irrevocable", String.class)).containsExactlyInAnyOrderElementsOf(irrevocableCodes);
    for (String code : irrevocableCodes) {
        mockMvc.perform(put("/permissions/grid").with(user("director-it").roles("DIRECTOR")).contentType(APPLICATION_JSON)
                        .content(body("DIRECTOR", false, code, "Quitar lectura al Director")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DIRECTOR_FIXED_PERMISSION_NOT_REVOCABLE"));
        assertThat(directorGrantsOf(code)).as(code).isEqualTo(1);
    }
}

@Test
void anIrrevocableReadPermissionCanStillBeDelegatedToAnotherRole() throws Exception {
    assertThat(updateGrid(body("PRECEPTOR", true, "billing.read_prices", "Delegar lectura de precios"))).isEqualTo(200);
    jdbcTemplate.update("delete from role_permission where role = 'PRECEPTOR' and permission_id = (select id from permission where code = 'billing.read_prices')");
    cache.invalidate();
}

    @Test
    void everyPermissionFixedToTheDirectorIsSeededToHimSoItCanNeverBeLockedOut() {
        Integer fixedWithoutDirector = jdbcTemplate.queryForObject(
                "select count(*) from permission p where p.fixed_to_director and not exists (select 1 from role_permission rp where rp.permission_id = p.id and rp.role = 'DIRECTOR')", Integer.class);
        assertThat(fixedWithoutDirector).isZero();
    }

    private Integer directorGrantsOf(String code) {
        return jdbcTemplate.queryForObject(
                "select count(*) from role_permission rp join permission p on p.id = rp.permission_id where rp.role = 'DIRECTOR' and p.code = ?", Integer.class, code);
    }

    @Test
    void unknownRoleCodeAndDuplicateChangesAreRejectedWith4xx() throws Exception {
        assertThat(updateGrid(body("NOPE", true, "announcement.create", "Rol inexistente"))).isEqualTo(422);
        assertThat(updateGrid(body("DOCENTE", true, "announcement.nope", "Código inexistente"))).isEqualTo(422);
        String duplicated = "{\"reason\":\"Duplicado\",\"changes\":[{\"role\":\"PRECEPTOR\",\"permissionCode\":\"announcement.read\",\"granted\":true},"
                + "{\"role\":\"PRECEPTOR\",\"permissionCode\":\"announcement.read\",\"granted\":false}]}";
        assertThat(updateGrid(duplicated)).isEqualTo(422);
        assertThat(jdbcTemplate.queryForObject("select count(*) from role_permission where role = 'PRECEPTOR' and permission_id = (select id from permission where code = 'announcement.read')", Integer.class)).isZero();
    }

    @Test
    void editWritesOneAuditEntryWithTheReasonAndNothingWhenUnchanged() throws Exception {
        assertThat(updateGrid(body("PRECEPTOR", true, "announcement.read", "Habilitar lectura a preceptores"))).isEqualTo(200);
        assertThat(updateGrid(body("PRECEPTOR", true, "announcement.read", "Sin cambios reales"))).isEqualTo(200);
        List<String> reasons = jdbcTemplate.queryForList("select reason from audit_log where action = 'PERMISSION_GRID_CHANGED'", String.class);
        assertThat(reasons).containsExactly("Habilitar lectura a preceptores");
        jdbcTemplate.update("delete from role_permission where role = 'PRECEPTOR' and permission_id = (select id from permission where code = 'announcement.read')");
        cache.invalidate();
    }

    @Test
    void nonDirectorCannotReadOrEditTheGrid() throws Exception {
        mockMvc.perform(get("/permissions/grid").with(user("7").roles("ADMINISTRATIVO"))).andExpect(status().isForbidden());
        mockMvc.perform(put("/permissions/grid").with(user("7").roles("ADMINISTRATIVO")).contentType(APPLICATION_JSON)
                .content(body("DOCENTE", true, "announcement.read", "Intento"))).andExpect(status().isForbidden());
    }

    @Test
    void gridAndCatalogExposeTheSeedGroupedByModuleWithDirectorHoldingEverything() throws Exception {
        mockMvc.perform(get("/permissions/catalog").with(user("director-it").roles("DIRECTOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.modules[?(@.module=='certificate')].permissions.length()").value(org.hamcrest.Matchers.contains(25)))
                .andExpect(jsonPath("$.modules[?(@.module=='audit')].permissions[0].code").value(org.hamcrest.Matchers.contains("audit.read")));
        mockMvc.perform(get("/permissions/grid").with(user("director-it").roles("DIRECTOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.editable").value(true))
                .andExpect(jsonPath("$.roles[?(@.role=='DIRECTOR')].permissionCodes.length()").value(org.hamcrest.Matchers.contains(jdbcTemplate.queryForObject("select count(*) from role_permission where role = 'DIRECTOR'", Integer.class))))
                .andExpect(jsonPath("$.roles[?(@.role=='ADMINISTRATIVO')].permissionCodes").isNotEmpty());
    }

    @Test
    void subdirectorReadsCatalogAndGridAsNonEditableAndCannotWrite() throws Exception {
        mockMvc.perform(get("/permissions/catalog").with(user("8").roles("SUBDIRECTOR"))).andExpect(status().isOk());
        mockMvc.perform(get("/permissions/grid").with(user("8").roles("SUBDIRECTOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.editable").value(false))
                .andExpect(jsonPath("$.roles[?(@.role=='SUBDIRECTOR')].permissionCodes").value(org.hamcrest.Matchers.contains(org.hamcrest.Matchers.hasItems("evaluation.authorize_grade_publication", "certificate.exceptions_approve", "certificate.exceptions_reject", "certificate.exceptions_view_all", "identity.read_permission_grid", "academicstructure.manage_intermediate_titles", "graduation.issue_intermediate_title_certificates", "attendance.record_teacher", "attendance.read_teacher", "attendance.reinstate", "attendance.assign_absence_type", "analytics.read_combined_risk", "attendance.read_regime", "attendance.configure_risk_threshold", "evaluation.configure_exam_board_settings", "evaluation.configure_grade_rounding"))));
        mockMvc.perform(put("/permissions/grid").with(user("8").roles("SUBDIRECTOR")).contentType(APPLICATION_JSON)
                .content(body("DOCENTE", true, "announcement.read", "Intento"))).andExpect(status().isForbidden());
    }

    @Test
    void expandedSubdirectorPassesOnlyThroughTheAdministrativeGrant() throws Exception {
        assertThat(callAsAuthorities("ADMINISTRATIVO", "SUBDIRECTOR")).isEqualTo(403);

        assertThat(updateGrid(body("DOCENTE", true, "announcement.create", "Permiso solo para docente"))).isEqualTo(200);
        assertThat(callAsAuthorities("ADMINISTRATIVO", "SUBDIRECTOR")).isEqualTo(403);

        assertThat(updateGrid(body("ADMINISTRATIVO", true, "announcement.create", "Permiso para administrativo"))).isEqualTo(200);
        assertThat(callAsAuthorities("ADMINISTRATIVO", "SUBDIRECTOR")).isEqualTo(200);
    }

    private int callAsAuthorities(String... roles) throws Exception {
        return mockMvc.perform(get("/grid-probe/create").with(user("8").roles(roles))).andReturn().getResponse().getStatus();
    }

    private int grantedRolesOf(String permissionCode, String role) {
        return jdbcTemplate.queryForObject("select count(*) from role_permission where role = ? and permission_id = (select id from permission where code = ?)",
                Integer.class, role, permissionCode);
    }

    private void assertGrantIsRejectedAsNotEligible(String role, String permissionCode) throws Exception {
        mockMvc.perform(put("/permissions/grid").with(user("director-it").roles("DIRECTOR")).contentType(APPLICATION_JSON)
                        .content(body(role, true, permissionCode, "Delegar facturacion de prueba")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PERMISSION_ROLE_NOT_ELIGIBLE"));
        assertThat(grantedRolesOf(permissionCode, role)).isZero();
    }

    @Test
    @Tag("D-563")
    void aBillingPermissionCannotBeGrantedToDocente() throws Exception {
        assertGrantIsRejectedAsNotEligible("DOCENTE", "billing.read_billing_metrics");
    }

    @Test
    @Tag("D-563")
    void aBillingPermissionCannotBeGrantedToAlumno() throws Exception {
        assertGrantIsRejectedAsNotEligible("ALUMNO", "billing.read_billing_metrics");
    }

    @Test
    @Tag("D-563")
    void theReadOfAnyStudentBillingCannotBeGrantedToDocenteAlumnoOrPreceptor() throws Exception {
        assertGrantIsRejectedAsNotEligible("DOCENTE", "billing.read_student_billing");
        assertGrantIsRejectedAsNotEligible("ALUMNO", "billing.read_student_billing");
        assertGrantIsRejectedAsNotEligible("PRECEPTOR", "billing.read_student_billing");
    }

    @Test
    void aRejectedBillingGrantRejectsTheWholeRequestAndChangesNothing() throws Exception {
        String json = "{\"reason\":\"Delegar facturacion de prueba\",\"changes\":["
                + "{\"role\":\"PRECEPTOR\",\"permissionCode\":\"billing.read_billing_metrics\",\"granted\":true},"
                + "{\"role\":\"DOCENTE\",\"permissionCode\":\"billing.read_billing_metrics\",\"granted\":true}]}";

        assertThat(updateGrid(json)).isEqualTo(422);
        assertThat(grantedRolesOf("billing.read_billing_metrics", "PRECEPTOR")).isZero();
    }

    @Test
    void aBillingPermissionCanBeGrantedToPreceptorAndRevokedFromDocente() throws Exception {
        assertThat(updateGrid(body("PRECEPTOR", true, "billing.read_billing_metrics", "Delegar metricas al preceptor"))).isEqualTo(200);
        assertThat(grantedRolesOf("billing.read_billing_metrics", "PRECEPTOR")).isEqualTo(1);

        assertThat(updateGrid(body("DOCENTE", false, "billing.read_billing_metrics", "Quitar metricas al docente"))).isEqualTo(200);
    }

    @Test
    void aBillingPermissionAlreadyOfAnIneligibleRoleCanStillBeRevoked() throws Exception {
        jdbcTemplate.update("insert into role_permission (role, permission_id) select 'DOCENTE', id from permission where code = 'billing.read_billing_metrics'");
        cache.invalidate();

        assertThat(updateGrid(body("DOCENTE", false, "billing.read_billing_metrics", "Quitar metricas al docente"))).isEqualTo(200);
        assertThat(grantedRolesOf("billing.read_billing_metrics", "DOCENTE")).isZero();
    }

    @Test
    void aNonBillingPermissionIsStillGrantableToDocente() throws Exception {
        assertThat(updateGrid(body("DOCENTE", true, "announcement.create", "Delegar anuncios al docente"))).isEqualTo(200);
    }
}

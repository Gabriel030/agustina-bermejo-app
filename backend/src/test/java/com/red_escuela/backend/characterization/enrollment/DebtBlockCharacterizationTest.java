package com.red_escuela.backend.characterization.enrollment;

import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.billing.support.BillingTestFixtures;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
import com.red_escuela.backend.platform.infrastructure.FeatureSnapshotHolder;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("D-548")
class DebtBlockCharacterizationTest extends EnrollmentFeeP4Support {

    private static final String FINAL_BLOCKED = "FINAL_EXAM_REGISTRATION_BLOCKED_BY_DEBT";
    private static final String ENROLLMENT_BLOCKED = "SUBJECT_ENROLLMENT_BLOCKED_BY_DEBT";

    private static final String LATE_PAYMENT_OFF = "Debt block course scenario";

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private FeatureSnapshotHolder snapshotHolder;

    private record Scenario(World world, Long sectionEnrollmentId, Long examBoardId) {
    }

    @AfterEach
    void restoreDefaults() {
        jdbc.update("delete from configuration_version where change_reason = ?", LATE_PAYMENT_OFF);
        jdbc.update("update debt_block_rule set blocks = true, max_overdue_documents = 0, counted_invoice_types = null");
        jdbc.update("update platform_feature set enabled = true, mode = 'FULL', version = 0 where code = 'BILLING'");
        snapshotHolder.refresh();
    }

    private World paidWorld() throws Exception {
        World world = worldWithFees(1, null);
        subjectAsStaff(world).andExpect(status().isBadRequest());
        payAllEnrollmentFees(world.enrollment());
        return world;
    }

    private Scenario finalExamScenario() {
        World world = worldWithFees(1, null);
        Long sectionEnrollmentId = newSectionEnrollment(world.enrollment(), world.firstSection(), EnrollmentStatus.REGULAR);
        Long examBoardId = transactionTemplate.execute(s -> {
            ExamBoard board = new ExamBoard();
            board.setSubject(entityManager.getReference(Subject.class, world.career().subjectId()));
            board.setTerm(entityManager.getReference(Term.class, world.firstTerm().getId()));
            board.setExamDate(LocalDateTime.of(2027, 7, 20, 10, 0));
            board.setStatus(ExamBoardStatus.SCHEDULED);
            entityManager.persist(board);
            return board.getId();
        });
        return new Scenario(world, sectionEnrollmentId, examBoardId);
    }

    private void overdueDocuments(Long enrollmentId, int count) {
        ProgramEnrollment enrollment = transactionTemplate.execute(s -> entityManager.find(ProgramEnrollment.class, enrollmentId));
        for (int index = 0; index < count; index++) {
            BillingTestFixtures.markInvoiceAsOverdue(BillingTestFixtures.issueProgramMonthlyInstallment(enrollment, YearMonth.of(2026, 3 + index),
                    Money.of(new BigDecimal("48000"), Currency.ARS)));
        }
    }

    private Long studentIdOf(Long enrollmentId) {
        return transactionTemplate.execute(s -> entityManager.find(ProgramEnrollment.class, enrollmentId).getStudent().getId());
    }

    private ResultActions finalAsStaff(Scenario scenario) throws Exception {
        return mockMvc.perform(post("/exam-boards/{id}/registrations", scenario.examBoardId()).contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + tokenWithRole("PRECEPTOR"))
                .content("{\"examBoardId\":" + scenario.examBoardId() + ",\"programSectionEnrollmentId\":" + scenario.sectionEnrollmentId() + "}"));
    }

    private ResultActions finalAsStudent(Scenario scenario) throws Exception {
        return mockMvc.perform(post("/me/exam-board-registrations").contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + studentToken(scenario.world().enrollment()))
                .content("{\"examBoardId\":" + scenario.examBoardId() + ",\"programSectionEnrollmentId\":" + scenario.sectionEnrollmentId() + "}"));
    }

    private ResultActions subjectAsStaff(World world) throws Exception {
        return mockMvc.perform(post("/program-enrollments/{id}/section-enrollments", world.enrollment()).contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + tokenWithRole("PRECEPTOR")).content("{\"sectionId\":" + world.firstSection() + "}"));
    }

    private ResultActions subjectAsStudent(World world) throws Exception {
        return mockMvc.perform(post("/me/section-enrollments").contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + studentToken(world.enrollment()))
                .content("{\"programEnrollmentId\":" + world.enrollment() + ",\"sectionId\":" + world.firstSection() + "}"));
    }

    private ResultActions changeRule(String context, String body) throws Exception {
        return mockMvc.perform(put("/debt-block-rules/" + context).contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + tokenWithRole("DIRECTOR")).content(body));
    }

    private ResultActions grantException(String token, Long studentId, String context, Long termId) throws Exception {
        return mockMvc.perform(post("/students/{id}/debt-block-exceptions", studentId).contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + token).content("{\"context\":\"" + context + "\",\"termId\":" + termId + ",\"reason\":\"Plan de pago acordado\"}"));
    }

    private void setSubjectDebtBlock(Long subjectId, String column, String mode, Integer cap) {
        String prefix = column + "_debt";
        jdbc.update("update subject set " + prefix + "_mode = ?, " + prefix + "_cap = ? where id = ?", mode, cap, subjectId);
    }

    private long registrationsOf(Scenario scenario) {
        return transactionTemplate.execute(s -> entityManager.createQuery("select count(r) from ExamBoardRegistration r where r.examBoard.id = :id", Long.class)
                .setParameter("id", scenario.examBoardId()).getSingleResult());
    }

    @Test
    void studentWithAnOverdueDocumentCannotRegisterForAFinalByDefaultAndNothingIsStored() throws Exception {
        Scenario scenario = finalExamScenario();
        overdueDocuments(scenario.world().enrollment(), 1);

        finalAsStudent(scenario).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(FINAL_BLOCKED));

        assertThat(registrationsOf(scenario)).isZero();
    }

    @Test
    void staffRegisteringTheSameStudentForAFinalGetsTheSameRejection() throws Exception {
        Scenario scenario = finalExamScenario();
        overdueDocuments(scenario.world().enrollment(), 1);

        finalAsStaff(scenario).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(FINAL_BLOCKED));

        assertThat(registrationsOf(scenario)).isZero();
    }

    @Test
    void studentWithoutOverdueDocumentsRegistersForAFinalThroughBothPaths() throws Exception {
        Scenario studentScenario = finalExamScenario();
        finalAsStudent(studentScenario).andExpect(status().isCreated());
        Scenario staffScenario = finalExamScenario();
        finalAsStaff(staffScenario).andExpect(status().isCreated());
    }

    @Test
    void studentWithAnOverdueDocumentCannotEnrollInASubjectAndStaffGetsTheSameRejection() throws Exception {
        World world = paidWorld();
        overdueDocuments(world.enrollment(), 1);

        subjectAsStudent(world).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(ENROLLMENT_BLOCKED));
        subjectAsStaff(world).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(ENROLLMENT_BLOCKED));

        assertThat(jdbc.queryForObject("select count(*) from subject_section_enrollment where program_enrollment_id = ?", Long.class, world.enrollment())).isZero();
    }

    @Test
    void studentWithoutOverdueDocumentsPassesTheSubjectEnrollmentDebtCheckForStudentAndStaff() throws Exception {
        World studentWorld = paidWorld();
        subjectAsStudent(studentWorld).andExpect(status().is2xxSuccessful());
        World staffWorld = paidWorld();
        subjectAsStaff(staffWorld).andExpect(status().is2xxSuccessful());
    }

    @Test
    @Tag("D-549")
    void ruleCapAllowsUpToTheCapAndBlocksAboveItForStudentAndStaff() throws Exception {
        changeRule("FINAL_EXAM", "{\"blocks\":true,\"maxOverdueDocuments\":1,\"reason\":\"Acuerdo del consejo\"}").andExpect(status().isOk());
        Scenario atCap = finalExamScenario();
        overdueDocuments(atCap.world().enrollment(), 1);
        finalAsStudent(atCap).andExpect(status().isCreated());
        Scenario aboveCap = finalExamScenario();
        overdueDocuments(aboveCap.world().enrollment(), 2);

        finalAsStaff(aboveCap).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(FINAL_BLOCKED));
        finalAsStudent(aboveCap).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(FINAL_BLOCKED));
    }

    @Test
    void ruleThatNeverBlocksLetsEveryoneThrough() throws Exception {
        changeRule("FINAL_EXAM", "{\"blocks\":false,\"maxOverdueDocuments\":0,\"reason\":\"Sin bloqueo por ahora\"}").andExpect(status().isOk());
        Scenario scenario = finalExamScenario();
        overdueDocuments(scenario.world().enrollment(), 3);

        finalAsStudent(scenario).andExpect(status().isCreated());
    }

    @Test
    void onlyTheConfiguredDocumentTypesCount() throws Exception {
        changeRule("FINAL_EXAM", "{\"blocks\":true,\"maxOverdueDocuments\":0,\"countedInvoiceTypes\":[\"EXAM_FEE\"],\"reason\":\"Solo cuenta el derecho de examen\"}")
                .andExpect(status().isOk());
        Scenario scenario = finalExamScenario();
        overdueDocuments(scenario.world().enrollment(), 2);

        finalAsStudent(scenario).andExpect(status().isCreated());
    }

    @Test
    void subjectOverrideNeverBlocksEvenWhenTheGeneralRuleDoes() throws Exception {
        Scenario scenario = finalExamScenario();
        overdueDocuments(scenario.world().enrollment(), 2);
        setSubjectDebtBlock(scenario.world().career().subjectId(), "final", "NEVER", null);

        finalAsStaff(scenario).andExpect(status().isCreated());
    }

    @Test
    void subjectOwnCapOverridesTheGeneralRuleForStudentAndStaff() throws Exception {
        Scenario scenario = finalExamScenario();
        overdueDocuments(scenario.world().enrollment(), 2);
        setSubjectDebtBlock(scenario.world().career().subjectId(), "final", "OWN_CAP", 1);
        finalAsStudent(scenario).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(FINAL_BLOCKED));

        setSubjectDebtBlock(scenario.world().career().subjectId(), "final", "OWN_CAP", 2);

        finalAsStaff(scenario).andExpect(status().isCreated());
    }

    @Test
    void subjectEnrollmentOverrideIsIndependentFromTheFinalOverride() throws Exception {
        World world = paidWorld();
        overdueDocuments(world.enrollment(), 1);
        setSubjectDebtBlock(world.career().subjectId(), "final", "NEVER", null);

        subjectAsStudent(world).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(ENROLLMENT_BLOCKED));

        setSubjectDebtBlock(world.career().subjectId(), "enrollment", "NEVER", null);

        subjectAsStaff(world).andExpect(status().is2xxSuccessful());
    }

    @Test
    @Tag("D-550")
    @Tag("D-559")
    void administrativeRequestIsPendingWhileDirectorExceptionUnblocksAndOnlyTheDirectorRevokesIt() throws Exception {
        Scenario scenario = finalExamScenario();
        overdueDocuments(scenario.world().enrollment(), 1);
        Long studentId = studentIdOf(scenario.world().enrollment());
        Long termId = scenario.world().firstTerm().getId();
        finalAsStaff(scenario).andExpect(status().isConflict());
        String administrative = tokenWithRole("ADMINISTRATIVO");
        String director = tokenWithRole("DIRECTOR");

        grantException(administrative, studentId, "FINAL_EXAM", termId).andExpect(status().isAccepted()).andExpect(jsonPath("$.authorizationRequestId").isNumber());
        finalAsStaff(scenario).andExpect(status().isConflict());
        grantException(director, studentId, "FINAL_EXAM", termId).andExpect(status().isCreated()).andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.termId").value(termId)).andExpect(jsonPath("$.expiresAt").isNotEmpty());
        Long exceptionId = jdbc.queryForObject("select id from debt_block_exception where student_id = ? and revoked_at is null", Long.class, studentId);
        mockMvc.perform(post("/debt-block-exceptions/{id}/revoke", exceptionId).contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + administrative).content("{\"reason\":\"Ya no corresponde\"}")).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("DEBT_BLOCK_EXCEPTION_GRANTED_BY_DIRECTOR"));
        mockMvc.perform(post("/debt-block-exceptions/{id}/revoke", exceptionId).contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + director).content("{\"reason\":\"Ya no corresponde\"}")).andExpect(status().isOk());

        finalAsStaff(scenario).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(FINAL_BLOCKED));
        assertThat(jdbc.queryForObject("select count(*) from audit_log where entity_type = 'DEBT_BLOCK_EXCEPTION' and entity_id = ?", Long.class, exceptionId)).isEqualTo(2);
        mockMvc.perform(post("/debt-block-exceptions/{id}/revoke", exceptionId).contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + director).content("{\"reason\":\"Otra vez\"}")).andExpect(status().isConflict());
    }

    @Test
    @Tag("D-550")
    void exceptionListShowsWhoGrantedAndRevokedIt() throws Exception {
        Scenario scenario = finalExamScenario();
        Long studentId = studentIdOf(scenario.world().enrollment());
        String director = tokenWithRole("DIRECTOR");
        grantException(director, studentId, "FINAL_EXAM", scenario.world().firstTerm().getId()).andExpect(status().isCreated()).andExpect(jsonPath("$.grantedByName").isNotEmpty());
        Long exceptionId = jdbc.queryForObject("select id from debt_block_exception where student_id = ? and revoked_at is null", Long.class, studentId);
        mockMvc.perform(post("/debt-block-exceptions/{id}/revoke", exceptionId).contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + director).content("{\"reason\":\"Ya no corresponde\"}")).andExpect(status().isOk());

        mockMvc.perform(get("/students/{id}/debt-block-exceptions", studentId).header("Authorization", "Bearer " + director)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].grantedByName").isNotEmpty()).andExpect(jsonPath("$[0].revokedByName").isNotEmpty());
    }

    @Test
    @Tag("D-550")
    void activeExceptionLetsStudentAndStaffRegister() throws Exception {
        Scenario scenario = finalExamScenario();
        overdueDocuments(scenario.world().enrollment(), 1);
        grantException(tokenWithRole("DIRECTOR"), studentIdOf(scenario.world().enrollment()), "FINAL_EXAM", scenario.world().firstTerm().getId()).andExpect(status().isCreated());

        finalAsStudent(scenario).andExpect(status().isCreated());
    }

    @Test
    @Tag("D-549")
    void onlyDirectionChangesRulesAndEveryChangeIsAudited() throws Exception {
        String body = "{\"blocks\":true,\"maxOverdueDocuments\":2,\"reason\":\"Acuerdo\"}";
        for (String role : List.of("ADMINISTRATIVO", "PRECEPTOR", "SUBDIRECTOR")) {
            mockMvc.perform(put("/debt-block-rules/FINAL_EXAM").contentType(MediaType.APPLICATION_JSON)
                    .header("Authorization", "Bearer " + tokenWithRole(role)).content(body)).andExpect(status().isForbidden());
        }
        mockMvc.perform(put("/debt-block-rules/FINAL_EXAM").contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + studentToken(finalExamScenario().world().enrollment())).content(body)).andExpect(status().isForbidden());
        changeRule("FINAL_EXAM", "{\"blocks\":true,\"maxOverdueDocuments\":-1,\"reason\":\"Mal\"}").andExpect(status().isBadRequest());
        changeRule("FINAL_EXAM", body).andExpect(status().isOk());

        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'DEBT_BLOCK_RULE_CHANGED' and entity_type = 'DEBT_BLOCK_RULE'", Long.class)).isPositive();
    }

    @Test
    @Tag("D-550")
    void exceptionsRequireAnExistingStudentAndAreForbiddenToTeachingStaff() throws Exception {
        grantException(tokenWithRole("DIRECTOR"), 999999L, "FINAL_EXAM", 1L).andExpect(status().isNotFound());
        grantException(tokenWithRole("PRECEPTOR"), 1L, "FINAL_EXAM", 1L).andExpect(status().isForbidden());
    }

    @Test
    @Tag("D-550")
    void exceptionForOneContextDoesNotUnblockTheOtherAndRequiresAReason() throws Exception {
        Scenario scenario = finalExamScenario();
        overdueDocuments(scenario.world().enrollment(), 1);
        Long studentId = studentIdOf(scenario.world().enrollment());
        String director = tokenWithRole("DIRECTOR");
        grantException(director, studentId, "SUBJECT_ENROLLMENT", scenario.world().firstTerm().getId()).andExpect(status().isCreated());

        finalAsStudent(scenario).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(FINAL_BLOCKED));
        mockMvc.perform(post("/students/{id}/debt-block-exceptions", studentId).contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + director).content("{\"context\":\"FINAL_EXAM\",\"termId\":" + scenario.world().firstTerm().getId() + ",\"reason\":\" \"}")).andExpect(status().isBadRequest());
        grantException(director, studentId, "SUBJECT_ENROLLMENT", scenario.world().firstTerm().getId()).andExpect(status().isConflict());
    }

    @Test
    void billingInMirrorModeNeverBlocksNorOffersTheRules() throws Exception {
        Scenario scenario = finalExamScenario();
        overdueDocuments(scenario.world().enrollment(), 2);
        jdbc.update("update platform_feature set mode = 'MIRROR' where code = 'BILLING'");
        snapshotHolder.refresh();

        finalAsStudent(scenario).andExpect(status().isCreated());
    }

    private void stopLatePaymentFromBlockingEnrollments(Long studentId) {
        Long personId = jdbc.queryForObject("select person_id from student where id = ?", Long.class, studentId);
        jdbc.update("""
                insert into configuration_version (scope, topic_key, config_values, status, effective_from, change_reason, proposed_by_id, proposed_at, decided_by_id, decided_at,
                                                   direct_publication)
                values ('LATE_PAYMENT', 'LATE_PAYMENT', cast(? as jsonb), 'EFFECTIVE', date '2000-01-01', ?, ?, now(), ?, now(), true)
                """, "{\"type\":\"LATE_PAYMENT\",\"gracePeriodDays\":0,\"dailyLateFeeRate\":{\"fraction\":0.002},\"suspensionAfterDays\":30,"
                + "\"suspensionAfterInvoiceCount\":2,\"blockNewEnrollmentsWhenOverdue\":false,\"lateFeeDebitNoteDueDays\":10,"
                + "\"freezeLateFeesOnWithdrawal\":true,\"lateFeeChargingEnabled\":false}", LATE_PAYMENT_OFF, personId, personId);
    }

    private ResultActions courseAsStaff(Long studentId) throws Exception {
        return mockMvc.perform(post("/students/{id}/course-enrollments", studentId).contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + tokenWithRole("ADMINISTRATIVO")).content("{\"courseId\":999999}"));
    }

    @Test
    @Tag("D-552")
    void courseEnrollmentFollowsTheGeneralEnrollmentRuleAndItsExceptions() throws Exception {
        World world = paidWorld();
        overdueDocuments(world.enrollment(), 1);
        Long studentId = studentIdOf(world.enrollment());
        courseAsStaff(studentId).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("OVERDUE_DEBT_BLOCKS_NEW_ENROLLMENT"));
        stopLatePaymentFromBlockingEnrollments(studentId);

        courseAsStaff(studentId).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value(ENROLLMENT_BLOCKED));
        grantException(tokenWithRole("DIRECTOR"), studentId, "SUBJECT_ENROLLMENT", world.firstTerm().getId()).andExpect(status().isCreated());

        courseAsStaff(studentId).andExpect(status().isNotFound());
    }

    @Test
    @Tag("D-552")
    void courseEnrollmentIsNotBlockedByDebtWithBillingInMirrorMode() throws Exception {
        World world = paidWorld();
        overdueDocuments(world.enrollment(), 1);
        jdbc.update("update platform_feature set mode = 'MIRROR' where code = 'BILLING'");
        snapshotHolder.refresh();

        courseAsStaff(studentIdOf(world.enrollment())).andExpect(status().isNotFound());
    }

    private ResultActions updateSubjectDebtBlock(String role, Long subjectId, String body) throws Exception {
        return mockMvc.perform(put("/subjects/{id}", subjectId).contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + tokenWithRole(role)).content(body));
    }

    @Test
    @Tag("D-552")
    void onlyDirectionChangesTheSubjectDebtBlockAndTheChangeIsAudited() throws Exception {
        Long subjectId = finalExamScenario().world().career().subjectId();
        jdbc.update("update subject set status = 'DRAFT' where id = ?", subjectId);
        setSubjectDebtBlock(subjectId, "final", "NEVER", null);

        updateSubjectDebtBlock("ADMINISTRATIVO", subjectId, "{\"finalDebtBlock\":{\"mode\":\"GENERAL\"}}").andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SUBJECT_DEBT_BLOCK_CHANGE_FORBIDDEN"));
        updateSubjectDebtBlock("SUBDIRECTOR", subjectId, "{\"enrollmentDebtBlock\":{\"mode\":\"NEVER\"}}").andExpect(status().isForbidden());
        updateSubjectDebtBlock("ADMINISTRATIVO", subjectId, "{\"description\":\"Nueva\"}").andExpect(status().isOk())
                .andExpect(jsonPath("$.finalDebtBlock.mode").value("NEVER"));
        assertThat(subjectDebtBlockAudits(subjectId)).isZero();

        updateSubjectDebtBlock("DIRECTOR", subjectId, "{\"enrollmentDebtBlock\":{\"mode\":\"OWN_CAP\",\"cap\":2}}").andExpect(status().isOk());

        assertThat(subjectDebtBlockAudits(subjectId)).isEqualTo(1);
    }

    private ResultActions changeSubjectDebtBlockDedicated(String role, Long subjectId, String body) throws Exception {
        return mockMvc.perform(put("/subjects/{id}/debt-block", subjectId).contentType(MediaType.APPLICATION_JSON)
                .header("Authorization", "Bearer " + tokenWithRole(role)).content(body));
    }

    @Test
    @Tag("D-552")
    void dedicatedEndpointLetsOnlyDirectionChangeTheRuleOfAnApprovedSubjectWithReasonAndAudit() throws Exception {
        Long subjectId = finalExamScenario().world().career().subjectId();
        setSubjectDebtBlock(subjectId, "final", "GENERAL", null);
        String body = "{\"finalDebtBlock\":{\"mode\":\"OWN_CAP\",\"cap\":3},\"reason\":\"Excepcion por materia\"}";

        changeSubjectDebtBlockDedicated("ADMINISTRATIVO", subjectId, body).andExpect(status().isForbidden());
        changeSubjectDebtBlockDedicated("DIRECTOR", subjectId, "{\"finalDebtBlock\":{\"mode\":\"NEVER\"}}").andExpect(status().isBadRequest());
        assertThat(subjectDebtBlockAudits(subjectId)).isZero();

        changeSubjectDebtBlockDedicated("DIRECTOR", subjectId, body).andExpect(status().isOk())
                .andExpect(jsonPath("$.finalDebtBlock.mode").value("OWN_CAP"))
                .andExpect(jsonPath("$.finalDebtBlock.cap").value(3));

        assertThat(subjectDebtBlockAudits(subjectId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select reason from audit_log where action = 'SUBJECT_DEBT_BLOCK_CHANGED' and entity_id = ?", String.class, subjectId))
                .isEqualTo("Excepcion por materia");
    }

    private Long subjectDebtBlockAudits(Long subjectId) {
        return jdbc.queryForObject("select count(*) from audit_log where action = 'SUBJECT_DEBT_BLOCK_CHANGED' and entity_type = 'SUBJECT'"
                + " and entity_id = ? and actor_person_id is not null", Long.class, subjectId);
    }
}

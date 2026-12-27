package com.red_escuela.backend.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import com.red_escuela.backend.platform.infrastructure.FeatureSnapshotHolder;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Tag("D-564")
class MirrorExternalPayerEndpointsIT extends AuthorizationMatrixSupport {

    private static final String REASON = "Paga por transferencia al contador";

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PlatformTransactionManager transactionManager;
    @Autowired
    private FeatureSnapshotHolder snapshotHolder;

    @AfterEach
    void restoreBillingFull() {
        useBillingMode("FULL");
    }

    private void useBillingMode(String mode) {
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        template.executeWithoutResult(status -> jdbc.update("update platform_feature set enabled = ?, mode = ?, version = 0 where code = 'BILLING'",
                !mode.equals("OFF"), mode));
        snapshotHolder.refresh();
    }

    private Map<String, Object> studentWithEnrollment() {
        return jdbc.queryForMap("select id, student_id from program_enrollment order by id limit 1");
    }

    private long studentId() {
        return ((Number) studentWithEnrollment().get("student_id")).longValue();
    }

    private String bearer(MatrixRole role) {
        return "Bearer " + fixtures.tokenFor(role);
    }

    private ResultActions mark(MatrixRole role, Long programEnrollmentId, String reason) throws Exception {
        String body = "{\"programEnrollmentId\":" + programEnrollmentId + ",\"reason\":\"" + reason + "\"}";
        return mockMvc.perform(put("/students/" + studentId() + "/mirror-external-payer").header("Authorization", bearer(role))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions unmark(MatrixRole role, long markId, String reason) throws Exception {
        return mockMvc.perform(delete("/students/" + studentId() + "/mirror-external-payer/" + markId).header("Authorization", bearer(role))
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"" + reason + "\"}"));
    }

    private ResultActions overview(MatrixRole role) throws Exception {
        return mockMvc.perform(get("/students/" + studentId() + "/mirror-external-payer").header("Authorization", bearer(role)));
    }

    private ResultActions statusOf(MatrixRole role) throws Exception {
        return mockMvc.perform(get("/students/" + studentId() + "/mirror-external-payer/status").header("Authorization", bearer(role)));
    }

    private long idOf(ResultActions result) throws Exception {
        MvcResult mvc = result.andReturn();
        return JsonPath.parse(mvc.getResponse().getContentAsString()).read("$.id", Long.class);
    }

    @ParameterizedTest
    @CsvSource({"OFF,DIRECTOR", "OFF,SUBDIRECTOR", "OFF,ADMINISTRATIVO", "MIRROR,DIRECTOR", "MIRROR,SUBDIRECTOR", "MIRROR,ADMINISTRATIVO"})
    void managersMarkAndTheDirectorUnmarksWhileBillingIsOffOrMirror(String mode, MatrixRole role) throws Exception {
        useBillingMode(mode);
        long enrollmentId = ((Number) studentWithEnrollment().get("id")).longValue();

        long markId = idOf(mark(role, enrollmentId, REASON).andExpect(status().isOk()).andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.programEnrollmentId").value(enrollmentId)));
        mark(role, enrollmentId, REASON).andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("MIRROR_PAYER_ALREADY_MARKED"));
        overview(role).andExpect(status().isOk()).andExpect(jsonPath("$.markingAvailable").value(true)).andExpect(jsonPath("$.marks[0].reason").value(REASON));
        statusOf(MatrixRole.PRECEPTOR).andExpect(status().isOk()).andExpect(jsonPath("$.paidExternally").value(true));

        unmark(MatrixRole.DIRECTOR, markId, "Pasó a pagar con el instituto").andExpect(status().isOk()).andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.endReason").value("Pasó a pagar con el instituto"));
        unmark(MatrixRole.DIRECTOR, markId, "Pasó a pagar con el instituto").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MIRROR_PAYER_ALREADY_ENDED"));
        statusOf(MatrixRole.PRECEPTOR).andExpect(jsonPath("$.paidExternally").value(false));
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'MIRROR_EXTERNAL_PAYER_MARKED' and entity_id = ?", Integer.class, markId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'MIRROR_EXTERNAL_PAYER_UNMARKED' and entity_id = ?", Integer.class, markId)).isEqualTo(1);
    }

    @ParameterizedTest
    @CsvSource({"SUBDIRECTOR", "ADMINISTRATIVO"})
    void onlyTheDirectorCanEndAMark(MatrixRole role) throws Exception {
        useBillingMode("MIRROR");
        long enrollmentId = ((Number) studentWithEnrollment().get("id")).longValue();
        long markId = idOf(mark(role, enrollmentId, REASON).andExpect(status().isOk()));

        unmark(role, markId, "Pasó a pagar con el instituto").andExpect(status().isForbidden());

        statusOf(MatrixRole.PRECEPTOR).andExpect(jsonPath("$.paidExternally").value(true));
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'MIRROR_EXTERNAL_PAYER_UNMARKED' and entity_id = ?", Integer.class, markId)).isZero();
    }

    @Test
    void marksCanBeWholeStudentAndShortReasonsAreRejected() throws Exception {
        useBillingMode("OFF");
        mockMvc.perform(put("/students/" + studentId() + "/mirror-external-payer").header("Authorization", bearer(MatrixRole.DIRECTOR))
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"" + REASON + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.programEnrollmentId").doesNotExist());
        mockMvc.perform(put("/students/" + studentId() + "/mirror-external-payer").header("Authorization", bearer(MatrixRole.DIRECTOR))
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"corto\"}")).andExpect(status().is4xxClientError());
    }

    @Test
    void anEnrollmentOfAnotherStudentIsRejected() throws Exception {
        useBillingMode("OFF");
        mark(MatrixRole.DIRECTOR, 999_999_999L, REASON).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @CsvSource({"PRECEPTOR", "DOCENTE", "ALUMNO"})
    void rolesWithoutTheManagePermissionCannotMarkUnmarkOrReadTheHistory(MatrixRole role) throws Exception {
        useBillingMode("MIRROR");
        long enrollmentId = ((Number) studentWithEnrollment().get("id")).longValue();
        mark(role, enrollmentId, REASON).andExpect(status().isForbidden());
        unmark(role, 1L, REASON).andExpect(status().isForbidden());
        overview(role).andExpect(status().isForbidden());
    }

    @Test
    void theMarkingIsUnavailableInFullButTheHistoryStaysReadable() throws Exception {
        useBillingMode("MIRROR");
        long enrollmentId = ((Number) studentWithEnrollment().get("id")).longValue();
        long markId = idOf(mark(MatrixRole.DIRECTOR, enrollmentId, REASON).andExpect(status().isOk()));
        useBillingMode("FULL");

        mark(MatrixRole.DIRECTOR, enrollmentId, REASON).andExpect(status().isNotFound());
        unmark(MatrixRole.DIRECTOR, markId, REASON).andExpect(status().isNotFound());
        overview(MatrixRole.DIRECTOR).andExpect(status().isOk()).andExpect(jsonPath("$.markingAvailable").value(false))
                .andExpect(jsonPath("$.marks[0].active").value(true));
        statusOf(MatrixRole.PRECEPTOR).andExpect(status().isOk()).andExpect(jsonPath("$.paidExternally").value(false));
    }

    @Test
    void thePreceptorSeesOnlyTheStatusWithoutReasonOrHistory() throws Exception {
        useBillingMode("OFF");
        long enrollmentId = ((Number) studentWithEnrollment().get("id")).longValue();
        mark(MatrixRole.ADMINISTRATIVO, enrollmentId, REASON).andExpect(status().isOk());

        String body = statusOf(MatrixRole.PRECEPTOR).andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        assertThat(body).isEqualTo("{\"paidExternally\":true}");
        assertThat(body).doesNotContain(REASON).doesNotContain("marks").doesNotContain("markedBy");
        overview(MatrixRole.PRECEPTOR).andExpect(status().isForbidden());
    }
}

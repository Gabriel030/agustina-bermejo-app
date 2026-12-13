package com.red_escuela.backend.characterization.enrollment;

import com.red_escuela.backend.platform.infrastructure.FeatureSnapshotHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("D-557")
@Tag("D-560")
class EnrollmentFeeExemptionAuthorizationTest extends EnrollmentFeeP4Support {
    private static final String REASON = "Plan de pago acordado con el alumno";

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private FeatureSnapshotHolder snapshotHolder;

    @AfterEach
    void restoreBillingMode() {
        setBillingMode("FULL");
    }

    private void setBillingMode(String mode) {
        jdbc.update("update platform_feature set enabled = ?, mode = ? where code = 'BILLING'", !"OFF".equals(mode), mode);
        snapshotHolder.refresh();
    }

    private Long pendingRequestIdOf(ResultActions response) throws Exception {
        response.andExpect(status().isAccepted()).andExpect(jsonPath("$.authorizationRequestId").isNumber());
        String body = response.andReturn().getResponse().getContentAsString();
        return Long.valueOf(body.replaceAll("\\D+", ""));
    }

    private ResultActions approve(String token, Long requestId) throws Exception {
        return mockMvc.perform(post("/authorization-requests/{id}/approve", requestId).contentType("application/json")
                .header("Authorization", "Bearer " + token).content("{}"));
    }

    private String operationTypeOf(Long requestId) {
        return jdbc.queryForObject("select operation_type from authorization_request where id = ?", String.class, requestId);
    }

    @Test
    void administrativeGrantOnlyLeavesAPendingRequestAndCreatesNoExemption() throws Exception {
        World world = worldWithFees(1, null);

        Long requestId = pendingRequestIdOf(grantExemption(tokenWithRole("ADMINISTRATIVO"), world.enrollment(), world.year().templateId(), 1, REASON));

        assertThat(countExemptions(world.enrollment())).isZero();
        assertThat(operationTypeOf(requestId)).isEqualTo("GRANT_ENROLLMENT_FEE_EXEMPTION");
    }

    @Test
    void subdirectorGrantsImmediatelyWithoutAnAuthorizationRequest() throws Exception {
        World world = worldWithFees(1, null);

        grantExemption(tokenWithRole("SUBDIRECTOR"), world.enrollment(), world.year().templateId(), 1, REASON).andExpect(status().isCreated());

        assertThat(countExemptions(world.enrollment())).isEqualTo(1);
        assertThat(jdbc.queryForObject("select granted_authorization_request_id from enrollment_fee_exemption where program_enrollment_id = ?", Long.class,
                world.enrollment())).isNull();
    }

    @Test
    void directorGrantsImmediatelyWithoutAnAuthorizationRequest() throws Exception {
        World world = worldWithFees(1, null);

        grantExemption(tokenWithRole("DIRECTOR"), world.enrollment(), world.year().templateId(), 1, REASON).andExpect(status().isCreated());

        assertThat(countExemptions(world.enrollment())).isEqualTo(1);
        assertThat(jdbc.queryForObject("select granted_authorization_request_id from enrollment_fee_exemption where program_enrollment_id = ?", Long.class,
                world.enrollment())).isNull();
    }

    @Test
    void directorApprovalCreatesTheExemptionGrantedByTheRequesterAndLinkedToTheRequest() throws Exception {
        World world = worldWithFees(1, null);
        String administrative = tokenWithRole("ADMINISTRATIVO");
        Long requestId = pendingRequestIdOf(grantExemption(administrative, world.enrollment(), world.year().templateId(), 1, REASON));
        Long requesterId = jdbc.queryForObject("select requested_by_id from authorization_request where id = ?", Long.class, requestId);

        approve(tokenWithRole("DIRECTOR"), requestId).andExpect(status().isOk());

        assertThat(countExemptions(world.enrollment())).isEqualTo(1);
        assertThat(jdbc.queryForObject("select granted_by_id from enrollment_fee_exemption where program_enrollment_id = ?", Long.class, world.enrollment()))
                .isEqualTo(requesterId);
        assertThat(jdbc.queryForObject("select granted_authorization_request_id from enrollment_fee_exemption where program_enrollment_id = ?", Long.class,
                world.enrollment())).isEqualTo(requestId);
    }

    @Test
    void administrativeRevocationLeavesTheExemptionActiveUntilTheDirectorApproves() throws Exception {
        World world = worldWithFees(1, null);
        grantExemption(tokenWithRole("DIRECTOR"), world.enrollment(), world.year().templateId(), 1, REASON).andExpect(status().isCreated());
        Long exemptionId = jdbc.queryForObject("select id from enrollment_fee_exemption where program_enrollment_id = ?", Long.class, world.enrollment());

        Long requestId = pendingRequestIdOf(revokeExemption(tokenWithRole("ADMINISTRATIVO"), exemptionId, "Todavia debe la matricula"));

        assertThat(operationTypeOf(requestId)).isEqualTo("REVOKE_ENROLLMENT_FEE_EXEMPTION");
        assertThat(jdbc.queryForObject("select revoked_at is null from enrollment_fee_exemption where id = ?", Boolean.class, exemptionId)).isTrue();

        approve(tokenWithRole("DIRECTOR"), requestId).andExpect(status().isOk());

        assertThat(jdbc.queryForObject("select revoked_at is not null from enrollment_fee_exemption where id = ?", Boolean.class, exemptionId)).isTrue();
        assertThat(jdbc.queryForObject("select revoked_authorization_request_id from enrollment_fee_exemption where id = ?", Long.class, exemptionId)).isEqualTo(requestId);
    }

    @Test
    void subdirectorRevokesImmediatelyWithoutAnAuthorizationRequest() throws Exception {
        World world = worldWithFees(1, null);
        grantExemption(tokenWithRole("DIRECTOR"), world.enrollment(), world.year().templateId(), 1, REASON).andExpect(status().isCreated());
        Long exemptionId = jdbc.queryForObject("select id from enrollment_fee_exemption where program_enrollment_id = ?", Long.class, world.enrollment());

        revokeExemption(tokenWithRole("SUBDIRECTOR"), exemptionId, "Todavia debe la matricula").andExpect(status().is2xxSuccessful());

        assertThat(jdbc.queryForObject("select revoked_at is not null from enrollment_fee_exemption where id = ?", Boolean.class, exemptionId)).isTrue();
    }

    @Test
    void directorRevokesImmediatelyRecordingTheActor() throws Exception {
        World world = worldWithFees(1, null);
        String director = tokenWithRole("DIRECTOR");
        grantExemption(director, world.enrollment(), world.year().templateId(), 1, REASON).andExpect(status().isCreated());
        Long exemptionId = jdbc.queryForObject("select id from enrollment_fee_exemption where program_enrollment_id = ?", Long.class, world.enrollment());

        revokeExemption(director, exemptionId, "Todavia debe la matricula").andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("select revoked_by_id is not null and revoked_authorization_request_id is null from enrollment_fee_exemption where id = ?",
                Boolean.class, exemptionId)).isTrue();
    }

    @Test
    void invalidGrantIsRejectedBeforeOpeningAnAuthorizationRequest() throws Exception {
        World world = worldWithFees(1, null);
        grantExemption(tokenWithRole("DIRECTOR"), world.enrollment(), world.year().templateId(), 1, REASON).andExpect(status().isCreated());
        Long before = jdbc.queryForObject("select count(*) from authorization_request", Long.class);

        grantExemption(tokenWithRole("ADMINISTRATIVO"), world.enrollment(), world.year().templateId(), 1, "Segundo intento con otro motivo").andExpect(status().isConflict());

        assertThat(jdbc.queryForObject("select count(*) from authorization_request", Long.class)).isEqualTo(before);
    }

    @Test
    void exemptionWritesRequireTheBillingModuleInFullMode() throws Exception {
        World world = worldWithFees(1, null);
        setBillingMode("MIRROR");

        grantExemption(tokenWithRole("DIRECTOR"), world.enrollment(), world.year().templateId(), 1, REASON).andExpect(status().isNotFound());

        assertThat(countExemptions(world.enrollment())).isZero();
    }
}

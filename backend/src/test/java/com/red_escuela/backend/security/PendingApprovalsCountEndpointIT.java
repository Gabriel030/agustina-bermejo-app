package com.red_escuela.backend.security;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.red_escuela.backend.platform.infrastructure.FeatureSnapshotHolder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

class PendingApprovalsCountEndpointIT extends AuthorizationMatrixSupport {

    private static final String PATH = "/approvals/pending-count";

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private FeatureSnapshotHolder snapshotHolder;

    @AfterEach
    void restoreBillingFull() {
        committed(() -> jdbc.update("update platform_feature set enabled = true, mode = 'FULL', version = 0 where code = 'BILLING'"));
        snapshotHolder.refresh();
    }

    @Test
    void directorReceivesTheBreakdownAndATotalThatAddsItUp() throws Exception {
        JsonNode body = readAs(MatrixRole.DIRECTOR);

        long sum = body.get("graduations").asLong() + body.get("offerings").asLong() + body.get("evaluationConfigs").asLong()
                + body.get("exceptions").asLong() + body.get("gradePublications").asLong() + body.get("billingAuthorizations").asLong();
        assertThat(body.get("total").asLong()).isEqualTo(sum);
    }

    @Test
    void breakdownMatchesTheSizeOfTheListingsItReplaces() throws Exception {
        JsonNode body = readAs(MatrixRole.DIRECTOR);

        assertThat(body.get("graduations").asInt()).isEqualTo(listSize("/graduation-requests?status=ADMIN_VERIFIED"));
        assertThat(body.get("offerings").asInt()).isEqualTo(listSize("/academic-offering-cycles?status=PENDING_APPROVAL"));
        assertThat(body.get("evaluationConfigs").asInt()).isEqualTo(listSize("/section-evaluation-configs?status=PENDING_APPROVAL"));
        assertThat(body.get("exceptions").asInt()).isEqualTo(listSize("/director-approval-requests"));
        assertThat(body.get("gradePublications").asLong()).isEqualTo(
                json(get("/grade-publication/inbox/summary").header("Authorization", "Bearer " + fixtures.tokenFor(MatrixRole.DIRECTOR)))
                        .get("pendingCount").asLong());
    }

    @Test
    void subdirectorReceivesTheSameShape() throws Exception {
        JsonNode body = readAs(MatrixRole.SUBDIRECTOR);

        assertThat(body.fieldNames()).toIterable().containsExactlyInAnyOrder("total", "graduations", "offerings",
                "evaluationConfigs", "exceptions", "gradePublications", "billingAuthorizations");
    }

    @Test
    void billingAuthorizationsStayAtZeroWhileBillingModuleIsOff() throws Exception {
        committed(() -> jdbc.update("update platform_feature set enabled = false, mode = 'OFF' where code = 'BILLING'"));
        snapshotHolder.refresh();

        assertThat(readAs(MatrixRole.DIRECTOR).get("billingAuthorizations").asLong()).isZero();
    }

    @Test
    void rolesWithoutApprovalsAccessAreForbidden() throws Exception {
        for (MatrixRole role : new MatrixRole[] {MatrixRole.ALUMNO, MatrixRole.DOCENTE, MatrixRole.PRECEPTOR, MatrixRole.ADMINISTRATIVO}) {
            int status = mockMvc.perform(get(PATH).header("Authorization", "Bearer " + fixtures.tokenFor(role)))
                    .andReturn().getResponse().getStatus();
            assertThat(status).as(role.name()).isEqualTo(403);
        }
    }

    private JsonNode readAs(MatrixRole role) throws Exception {
        return json(get(PATH).header("Authorization", "Bearer " + fixtures.tokenFor(role)));
    }

    private int listSize(String path) throws Exception {
        JsonNode body = json(get(path).header("Authorization", "Bearer " + fixtures.tokenFor(MatrixRole.DIRECTOR)));
        return body.size();
    }

    private JsonNode json(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder request) throws Exception {
        var response = mockMvc.perform(request).andReturn().getResponse();
        assertThat(response.getStatus()).as(response.getContentAsString()).isEqualTo(200);
        return new ObjectMapper().readTree(response.getContentAsString());
    }

    private void committed(Runnable work) {
        TransactionTemplate template = new TransactionTemplate(transactionManager);
        template.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        template.executeWithoutResult(status -> work.run());
    }
}

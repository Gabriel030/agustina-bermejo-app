package com.red_escuela.backend.demo;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@TestPropertySource(properties = "demo.dataset=ci")
class DemoRegularCertificateSeedIT extends AbstractFullDemoSeedIT {

    @Test
    void certificatesAreSeededWithTwoValidAndOneRevoked() {
        Map<String, Long> certificatesByStatus = jdbcTemplate.queryForList("select status, count(*) as total from regular_student_certificate group by status").stream()
                .collect(Collectors.toMap(row -> (String) row.get("status"), row -> ((Number) row.get("total")).longValue()));

        assertThat(certificatesByStatus).containsExactlyInAnyOrderEntriesOf(Map.of("VALID", 2L, "REVOKED", 1L));
    }

    @Test
    void threeRequestsAreLeftPendingApproval() {
        JsonNode pending = api.get(DemoPersona.ADMIN, "/regular-certificate-requests?outcome=PENDING_APPROVAL");

        assertThat(pending).hasSize(3);
        pending.forEach(request -> assertThat(request.path("certificateId").isNull()).isTrue());
    }

    @Test
    void everyApplicantHoldsASingleCertificateOrPendingRequest() {
        List<Long> enrollmentIds = jdbcTemplate.queryForList("select program_enrollment_id from regular_student_certificate "
                + "union all select program_enrollment_id from regular_certificate_request where outcome = 'PENDING_APPROVAL'", Long.class);

        assertThat(enrollmentIds).hasSize(6).doesNotHaveDuplicates();
    }

    @Test
    void seedingAgainDoesNotDuplicateTheRegularCertificates() {
        Integer certificatesBefore = jdbcTemplate.queryForObject("select count(*) from regular_student_certificate", Integer.class);
        Integer requestsBefore = jdbcTemplate.queryForObject("select count(*) from regular_certificate_request", Integer.class);

        seedAgain();

        assertThat(jdbcTemplate.queryForObject("select count(*) from regular_student_certificate", Integer.class)).isEqualTo(certificatesBefore);
        assertThat(jdbcTemplate.queryForObject("select count(*) from regular_certificate_request", Integer.class)).isEqualTo(requestsBefore);
    }
}

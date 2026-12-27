package com.red_escuela.backend.demo;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@TestPropertySource(properties = "demo.dataset=ci")
class DemoCertificateSignatoriesSeedIT extends AbstractFullDemoSeedIT {

    @Test
    void signatoriesHaveOwnNamesTwoActiveAndOneInactive() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList("select name, role, active from certificate_signatory");
        Map<String, Boolean> activeByName = rows.stream()
                .collect(Collectors.toMap(row -> (String) row.get("name"), row -> (Boolean) row.get("active")));

        assertThat(activeByName).containsExactlyInAnyOrderEntriesOf(Map.of(
                DemoCertificateSignatoriesSeedStep.PRINCIPAL_NAME, true,
                DemoCertificateSignatoriesSeedStep.SECRETARY_NAME, true,
                DemoCertificateSignatoriesSeedStep.INACTIVE_NAME, false));
        rows.forEach(row -> assertThat((String) row.get("role")).isNotBlank().isNotEqualTo("Dirección"));
    }

    @Test
    void inactiveSignatoryOnlySignsProofDocuments() {
        List<String> types = jdbcTemplate.queryForList("select p.document_type from certificate_signatory_permission p "
                + "join certificate_signatory s on s.id = p.signatory_id where s.name = ?", String.class,
                DemoCertificateSignatoriesSeedStep.INACTIVE_NAME);

        assertThat(types).containsExactlyInAnyOrder("REGULAR_STUDENT_CERTIFICATE", "EXAM_REGISTRATION_CERTIFICATE");
    }
}

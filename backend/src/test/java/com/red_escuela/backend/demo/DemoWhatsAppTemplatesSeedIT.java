package com.red_escuela.backend.demo;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@TestPropertySource(properties = "demo.dataset=ci")
class DemoWhatsAppTemplatesSeedIT extends AbstractFullDemoSeedIT {

    @Test
    void fourTemplatesAreLinkedOnePerUsageWithMixedStatuses() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "select template_usage, status, language_code from whatsapp_template_mapping order by template_usage");

        assertThat(rows).extracting(row -> row.get("template_usage")).containsExactlyInAnyOrder("COLLECTIONS", "ACADEMIC", "ADMISSION", "INSTITUTIONAL");
        assertThat(rows).extracting(row -> row.get("status")).containsExactlyInAnyOrder("APPROVED", "APPROVED", "PENDING", "REJECTED");
        assertThat(rows).extracting(row -> row.get("language_code")).containsOnly("es_AR");
    }
}

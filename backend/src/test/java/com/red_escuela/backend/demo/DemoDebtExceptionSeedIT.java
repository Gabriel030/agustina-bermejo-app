package com.red_escuela.backend.demo;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class DemoDebtExceptionSeedIT extends AbstractFullDemoSeedIT {

    @Test
    void oneExceptionIsLeftActiveAndOneIsUsed() {
        List<String> statuses = jdbcTemplate.queryForList("select status from document_debt_exception order by id", String.class);

        assertThat(statuses).containsExactly("ACTIVE", "USED");
    }

    @Test
    void everyExceptionCarriesItsReason() {
        Map<String, String> reasonsByStatus = jdbcTemplate.queryForList("select status, reason from document_debt_exception").stream()
                .collect(Collectors.toMap(row -> (String) row.get("status"), row -> (String) row.get("reason")));

        assertThat(reasonsByStatus).containsEntry("ACTIVE", DemoDebtExceptionSeedStep.UNUSED_EXCEPTION_REASON)
                .containsEntry("USED", DemoDebtExceptionSeedStep.USED_EXCEPTION_REASON);
    }

    @Test
    void issuedExceptionsAreListedForTheAdministrative() {
        JsonNode listed = api.get(DemoPersona.ADMIN, "/document-debt-exceptions");

        assertThat(listed.path("content")).hasSize(2);
    }

    @Test
    void seedingAgainDoesNotDuplicateTheExceptions() {
        seedAgain();

        assertThat(jdbcTemplate.queryForObject("select count(*) from document_debt_exception", Integer.class)).isEqualTo(2);
    }
}

package com.red_escuela.backend.demo;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.JsonNode;

import static org.assertj.core.api.Assertions.assertThat;

@TestPropertySource(properties = "demo.dataset=ci")
class DemoAnnualUpfrontTermsSeedIT extends AbstractFullDemoSeedIT {

    @Test
    void version2IsPublishedByTheDemoDirectorAndIsTheCurrentOne() {
        JsonNode versions = api.get(DemoPersona.DIRECTOR, "/annual-upfront-terms/versions");

        assertThat(versions).hasSize(2);
        JsonNode versionTwo = versionNumbered(versions, 2);
        assertThat(versionTwo.path("versionNumber").asInt()).isEqualTo(2);
        assertThat(versionTwo.path("current").asBoolean()).isTrue();
        assertThat(versionTwo.path("publishedByName").asString()).isEqualTo("Director Demo");
        assertThat(versionTwo.path("text").asString()).isEqualTo(DemoAnnualUpfrontTermsSeedStep.TERMS_TEXT);
    }

    @Test
    void seedingAgainDoesNotPublishAnotherVersion() {
        seedAgain();

        Integer versions = jdbcTemplate.queryForObject("select count(*) from annual_upfront_terms_version", Integer.class);
        assertThat(versions).isEqualTo(2);
    }

    private JsonNode versionNumbered(JsonNode versions, int number) {
        for (JsonNode version : versions) {
            if (version.path("versionNumber").asInt() == number) {
                return version;
            }
        }
        throw new AssertionError("missing version " + number);
    }
}

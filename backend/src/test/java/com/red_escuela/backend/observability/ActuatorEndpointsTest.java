package com.red_escuela.backend.observability;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.testsupport.SharedPropertyOverrides;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@SharedPropertyOverrides
class ActuatorEndpointsTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthIsPublicAndHidesComponentDetails() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist());
    }

    @Test
    void infoRequiresCredentials() throws Exception {
        mockMvc.perform(get("/actuator/info"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void infoWithCredentialsExposesVersionCommitAndBuildTime() throws Exception {
        mockMvc.perform(get("/actuator/info").with(httpBasic("scraper", "local-test")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.app.version").value("unknown"))
                .andExpect(jsonPath("$.app.commit").value("unknown"))
                .andExpect(jsonPath("$.app['built-at']").value("unknown"));
    }

    @Test
    void prometheusRequiresCredentials() throws Exception {
        mockMvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void prometheusWithCredentialsExposesTheExpectedMeterFamilies() throws Exception {
        String body = mockMvc.perform(get("/actuator/prometheus").with(httpBasic("scraper", "local-test")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/plain"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .contains("jvm_memory_used_bytes")
                .contains("hikaricp_connections_active");
    }

    @Test
    void requestsAreCountedByTemplatedUriNotByConcreteId() throws Exception {
        mockMvc.perform(get("/students/1/program-enrollments").with(user("tester").roles("ADMINISTRATIVO")));
        mockMvc.perform(get("/students/2/program-enrollments").with(user("tester").roles("ADMINISTRATIVO")));

        String body = mockMvc.perform(get("/actuator/prometheus").with(httpBasic("scraper", "local-test")))
                .andReturn()
                .getResponse()
                .getContentAsString();

        assertThat(body)
                .contains("uri=\"/students/{id}/program-enrollments\"")
                .doesNotContain("uri=\"/students/1/program-enrollments\"")
                .doesNotContain("uri=\"/students/2/program-enrollments\"");
    }
}

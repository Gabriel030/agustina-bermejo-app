package com.red_escuela.backend.identity;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class RoleListIT extends AbstractIntegrationTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    JdbcTemplate jdbcTemplate;

    @Test
    void givenDirector_whenListingRoles_thenEveryRoleComesInDisplayOrderWithItsTraits() throws Exception {
        List<String> expectedCodes = jdbcTemplate.queryForList(
                "select name from role where name <> 'PLATFORM_ADMIN' order by display_order, name", String.class);

        String body = mockMvc.perform(get("/roles").with(user("1").roles("DIRECTOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles[?(@.code=='DIRECTOR')].system").value(hasItem(true)))
                .andExpect(jsonPath("$.roles[?(@.code=='DOCENTE')].teaches").value(hasItem(true)))
                .andExpect(jsonPath("$.roles[?(@.code=='ADMINISTRATIVO')].moneyAccess").value(hasItem("FINANCE")))
                .andReturn().getResponse().getContentAsString();

        List<String> codes = com.jayway.jsonpath.JsonPath.read(body, "$.roles[*].code");
        assertThat(codes).containsExactlyElementsOf(expectedCodes);
    }

    @Test
    void givenActivePeopleWithARole_whenListingRoles_thenThePersonCountMatchesTheDatabase() throws Exception {
        Long expected = jdbcTemplate.queryForObject(
                "select count(*) from person_role pr join person p on p.id = pr.person_id join role r on r.id = pr.role_id where r.name = 'ALUMNO' and p.status = 'ACTIVE'", Long.class);

        String body = mockMvc.perform(get("/roles").with(user("1").roles("DIRECTOR")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();

        List<Integer> counts = com.jayway.jsonpath.JsonPath.read(body, "$.roles[?(@.code=='ALUMNO')].personCount");
        assertThat(counts).containsExactly(expected.intValue());
    }

    @Test
    void givenARoleWithoutStaffReadPermission_whenListingRoles_thenIsForbidden() throws Exception {
        mockMvc.perform(get("/roles").with(user("2").roles("ALUMNO")))
                .andExpect(status().isForbidden());
    }
}

package com.red_escuela.backend.identity;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
class MePermissionsIT extends AbstractIntegrationTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    JdbcTemplate jdbcTemplate;
    @Autowired
    PermissionSnapshotCache cache;

    @AfterEach
    void restoreGrid() {
        jdbcTemplate.update("delete from role_permission where role = 'DOCENTE' and permission_id = (select id from permission where code = 'announcement.create')");
        jdbcTemplate.update("insert into role_permission (role, permission_id) select 'DOCENTE', id from permission where code = 'announcement.create'");
        cache.invalidate();
    }

    @Test
    void directorGetsEveryPermissionOfTheCatalog() throws Exception {
        List<String> catalog = jdbcTemplate.queryForList(
                "select code from permission where module not in ('menu', 'notice') or id in (select permission_id from role_permission where role = 'DIRECTOR') order by code", String.class);

        String body = mockMvc.perform(get("/me/permissions").with(user("1").roles("DIRECTOR")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(com.jayway.jsonpath.JsonPath.<List<String>>read(body, "$.permissionCodes")).containsExactlyElementsOf(catalog);
    }

    @Test
    void roleSeesExactlyWhatTheGridGrantsToIt() throws Exception {
        List<String> granted = jdbcTemplate.queryForList(
                "select p.code from role_permission rp join permission p on p.id = rp.permission_id where rp.role = 'DOCENTE' order by p.code", String.class);

        String body = mockMvc.perform(get("/me/permissions").with(user("2").roles("DOCENTE")))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        assertThat(com.jayway.jsonpath.JsonPath.<List<String>>read(body, "$.permissionCodes")).containsExactlyElementsOf(granted);
    }

    @Test
    void revokingAPermissionFromTheGridRemovesItFromTheResponseOnceTheCacheIsInvalidated() throws Exception {
        mockMvc.perform(get("/me/permissions").with(user("2").roles("DOCENTE")))
                .andExpect(jsonPath("$.permissionCodes").value(hasItem("announcement.create")));

        jdbcTemplate.update("delete from role_permission where role = 'DOCENTE' and permission_id = (select id from permission where code = 'announcement.create')");
        cache.invalidate();

        mockMvc.perform(get("/me/permissions").with(user("2").roles("DOCENTE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.permissionCodes").value(not(hasItem("announcement.create"))));
    }

    @Test
    void personWithSeveralRolesGetsTheUnionOfTheirGrants() throws Exception {
        mockMvc.perform(get("/me/permissions").with(user("3").roles("DOCENTE", "ADMINISTRATIVO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.permissionCodes").value(hasItem("announcement.create")))
                .andExpect(jsonPath("$.permissionCodes").value(hasItem("certificate.issue")));
    }

    @Test
    void studentGetsOnlyItsOwnBillingRecipientAndViewAmountsPermissions() throws Exception {
        mockMvc.perform(get("/me/permissions").with(user("4").roles("ALUMNO")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.permissionCodes").value(containsInAnyOrder("billing.read_own_billing_recipient", "billing.view_amounts", "chat.use")));
    }

    @Test
    void anonymousCallerIsRejected() throws Exception {
        mockMvc.perform(get("/me/permissions")).andExpect(status().isUnauthorized());
    }
}

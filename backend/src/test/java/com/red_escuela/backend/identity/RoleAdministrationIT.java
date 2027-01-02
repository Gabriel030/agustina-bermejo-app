package com.red_escuela.backend.identity;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.testsupport.GatePermissionProbeConfiguration;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles({"test", "gate-probe"})
@Import(GatePermissionProbeConfiguration.class)
class RoleAdministrationIT extends AbstractIntegrationTest {

    private static final String REASON = "Prueba de administración de roles";

    @Autowired
    MockMvc mockMvc;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    PermissionSnapshotCache cache;

    @AfterEach
    void removeCustomRoles() {
        jdbc.update("delete from person_role where role_id in (select id from role where name like 'ITEST_%')");
        removeAssignedStaff();
        jdbc.update("delete from role_permission where role like 'ITEST_%'");
        jdbc.update("delete from role where name like 'ITEST_%'");
        jdbc.update("delete from audit_log where action in ('ROLE_CREATED', 'ROLE_UPDATED', 'ROLE_DELETED', 'PERMISSION_GRID_CHANGED', 'PERMISSION_SENSITIVE_CHANGED')");
        cache.invalidate();
    }

    private ResultActions asDirector(MockHttpServletRequestBuilder request, String body) throws Exception {
        return mockMvc.perform(request.with(user("director-it").roles("DIRECTOR")).contentType(APPLICATION_JSON).content(body));
    }

    private ResultActions createRole(String label, String extra) throws Exception {
        return asDirector(post("/roles"), "{\"label\":\"" + label + "\",\"reason\":\"" + REASON + "\"" + extra + "}");
    }

    private void grant(String role, String permissionCode, boolean granted) throws Exception {
        asDirector(put("/permissions/grid"), "{\"reason\":\"" + REASON + "\",\"sensitiveConfirmed\":true,\"changes\":[{\"role\":\""
                + role + "\",\"permissionCode\":\"" + permissionCode + "\",\"granted\":" + granted + "}]}")
                .andExpect(status().isOk());
    }

    private List<String> effective(String role) {
        return jdbc.queryForList("select p.code from role_permission rp join permission p on p.id = rp.permission_id where rp.role = ? order by 1", String.class, role);
    }

    private long count(String sql, Object... arguments) {
        return jdbc.queryForObject(sql, Long.class, arguments);
    }

    @Test
    void seededRolesDoNotDifferFromTheirBase() {
        assertThat(jdbc.queryForList("""
                select r.name || ':' || p.code from role r
                cross join permission p
                where exists (select 1 from role_permission rp where rp.role_id = r.id and rp.permission_id = p.id)
                   <> exists (select 1 from role_base_permission rb where rb.role_id = r.id and rb.permission_id = p.id)
                """, String.class)).isEmpty();
    }

    @Test
    void copiedRoleGetsTheSourceAccessWithoutDifferencesAndTheDirectorCanAssignIt() throws Exception {
        createRole("Itest Copia", ",\"copyFromRole\":\"PRECEPTOR\",\"sensitiveConfirmed\":true")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("ITEST_COPIA"))
                .andExpect(jsonPath("$.addedCount").value(0))
                .andExpect(jsonPath("$.removedCount").value(0))
                .andExpect(jsonPath("$.admitsPreceptorAssignment").value(true))
                .andExpect(jsonPath("$.moneyAccess").value("OPERATIONAL"));

        assertThat(effective("ITEST_COPIA")).isEqualTo(effective("PRECEPTOR"));
        assertThat(count("select count(*) from role_manages m join role a on a.id = m.actor_role_id join role t on t.id = m.target_role_id where a.name = 'DIRECTOR' and t.name = 'ITEST_COPIA' and m.can_assign")).isEqualTo(1);
        assertThat(count("select count(*) from audit_log where action = 'ROLE_CREATED'")).isEqualTo(1);
    }

    @Test
    void actorCannotAssignARoleExtendedBeyondTheActorPermissions() throws Exception {
        grant("DOCENTE", "menu.show_course_offering", true);
        try {
            createStaffAs("ADMINISTRATIVO", "DOCENTE").andExpect(status().isCreated());
            removeAssignedStaff();
            grant("DOCENTE", "attendance.configure_risk_threshold", true);

            createStaffAs("ADMINISTRATIVO", "DOCENTE")
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("ROLE_EXCEEDS_ACTOR_PERMISSIONS"));
            createStaffAs("SUBDIRECTOR", "DOCENTE").andExpect(status().isCreated());
        } finally {
            removeAssignedStaff();
            grant("DOCENTE", "attendance.configure_risk_threshold", false);
            grant("DOCENTE", "menu.show_course_offering", false);
        }
    }

    @Test
    void changingToARoleExtendedBeyondTheActorPermissionsIsRejected() throws Exception {
        createStaffAs("DIRECTOR", "PRECEPTOR").andExpect(status().isCreated());
        Long personId = count("select id from person where email = 'role-admin@test.local'");
        grant("DOCENTE", "attendance.configure_risk_threshold", true);
        grant("DIRECTOR", "attendance.configure_risk_threshold", false);
        try {
            changeRolesAs("DIRECTOR", personId, "DOCENTE")
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("ROLE_EXCEEDS_ACTOR_PERMISSIONS"));
        } finally {
            grant("DIRECTOR", "attendance.configure_risk_threshold", true);
            grant("DOCENTE", "attendance.configure_risk_threshold", false);
            removeAssignedStaff();
        }
    }

    @Test
    void changingStaffRolesRequiresTheAssignRolesPermission() throws Exception {
        createStaffAs("DIRECTOR", "DOCENTE").andExpect(status().isCreated());
        Long personId = count("select id from person where email = 'role-admin@test.local'");
        jdbc.update("insert into role_permission (role, permission_id) select 'ADMINISTRATIVO', id from permission where code = 'identity.change_staff_role'");
        cache.invalidate();
        try {
            changeRolesAs("ADMINISTRATIVO", personId, "PRECEPTOR")
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.code").value("ROLE_NOT_ASSIGNABLE_BY_ACTOR"));
        } finally {
            jdbc.update("delete from role_permission where role = 'ADMINISTRATIVO' and permission_id = (select id from permission where code = 'identity.change_staff_role')");
            removeAssignedStaff();
        }
    }

    @Test
    void newStaffTeachingRoleIsListedAssignableThroughRoleManagesAndGetsAnInstructorProfile() throws Exception {
        createRole("Itest Dictante", ",\"teaches\":true")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.staff").value(true))
                .andExpect(jsonPath("$.teaches").value(true));

        createStaffAs("ADMINISTRATIVO", "ITEST_DICTANTE")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ROLE_NOT_ASSIGNABLE_BY_ACTOR"));

        jdbc.update("""
                insert into role_manages (actor_role_id, target_role_id, can_assign)
                select a.id, t.id, true from role a cross join role t where a.name = 'ADMINISTRATIVO' and t.name = 'ITEST_DICTANTE'
                """);
        createStaffAs("ADMINISTRATIVO", "ITEST_DICTANTE").andExpect(status().isCreated());

        assertThat(count("select count(*) from instructor i join person p on p.id = i.person_id where p.email = 'role-admin@test.local'"))
                .isEqualTo(1);
        asDirector(get("/staff"), "")
                .andExpect(jsonPath("$[?(@.email=='role-admin@test.local')]", hasSize(1)));
        asDirector(get("/staff?role=ITEST_DICTANTE"), "")
                .andExpect(jsonPath("$[?(@.email=='role-admin@test.local')]", hasSize(1)));
        asDirector(get("/instructors"), "")
                .andExpect(jsonPath("$[?(@.name=='Rol Prueba')]", hasSize(1)));
    }

    private ResultActions createStaffAs(String actorRole, String targetRole) throws Exception {
        return mockMvc.perform(post("/staff").with(user("actor-it").roles(actorRole)).contentType(APPLICATION_JSON)
                .content("{\"nombre\":\"Rol\",\"apellido\":\"Prueba\",\"dni\":\"30999888\",\"email\":\"role-admin@test.local\",\"role\":\""
                        + targetRole + "\"}"));
    }

    private ResultActions changeRolesAs(String actorRole, Long personId, String targetRole) throws Exception {
        return mockMvc.perform(put("/staff/" + personId + "/roles").with(user("actor-it").roles(actorRole))
                .contentType(APPLICATION_JSON)
                .content("{\"roles\":[\"" + targetRole + "\"],\"reason\":\"" + REASON + "\"}"));
    }

    private void removeAssignedStaff() {
        jdbc.update("delete from person_role where person_id in (select id from person where email = 'role-admin@test.local')");
        jdbc.update("delete from instructor where person_id in (select id from person where email = 'role-admin@test.local')");
        jdbc.update("delete from person where email = 'role-admin@test.local'");
    }

    @Test
    void emptyRoleHasNoAccess() throws Exception {
        createRole("Itest Vacio", "").andExpect(status().isCreated()).andExpect(jsonPath("$.moneyAccess").value("NONE"));

        assertThat(effective("ITEST_VACIO")).isEmpty();
        for (String path : List.of("/roles", "/permissions/grid", "/audit-log", "/grid-probe/create")) {
            mockMvc.perform(get(path).with(user("7").roles("ITEST_VACIO"))).andExpect(status().isForbidden());
        }
    }

    @Test
    void gridChangesShowAsDifferencesAndRestoringTheBaseRemovesThem() throws Exception {
        createRole("Itest Base", ",\"copyFromRole\":\"DOCENTE\",\"sensitiveConfirmed\":true").andExpect(status().isCreated());
        grant("ITEST_BASE", "audit.read", true);
        grant("ITEST_BASE", "announcement.create", false);

        asDirector(get("/permissions/grid"), "")
                .andExpect(jsonPath("$.roles[?(@.role=='ITEST_BASE')].addedPermissionCodes[0]").value("audit.read"))
                .andExpect(jsonPath("$.roles[?(@.role=='ITEST_BASE')].removedPermissionCodes[0]").value("announcement.create"));
        asDirector(get("/roles"), "")
                .andExpect(jsonPath("$.roles[?(@.code=='ITEST_BASE')].addedCount").value(1))
                .andExpect(jsonPath("$.roles[?(@.code=='ITEST_BASE')].removedCount").value(1));

        asDirector(post("/roles/ITEST_BASE/restore-base"), "{\"reason\":\"" + REASON + "\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.addedCount").value(0))
                .andExpect(jsonPath("$.removedCount").value(0));

        assertThat(effective("ITEST_BASE")).isEqualTo(effective("DOCENTE"));
        assertThat(count("select count(*) from audit_log where action = 'ROLE_UPDATED' and after_value = 'ITEST_BASE:REMOVED:1'")).isEqualTo(1);
    }

    @Test
    void chosenPermissionsDeriveTheMoneyAccessAndRejectDirectorOnlyOnes() throws Exception {
        createRole("Itest Caja", ",\"permissionCodes\":[\"billing.read_student_billing\"],\"sensitiveConfirmed\":true")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.moneyAccess").value("FINANCE"))
                .andExpect(jsonPath("$.addedCount").value(1));
        createRole("Itest Fijo", ",\"permissionCodes\":[\"identity.manage_roles\"],\"sensitiveConfirmed\":true")
                .andExpect(status().is4xxClientError());

        assertThat(count("select count(*) from role where name = 'ITEST_FIJO'")).isZero();
    }

    @Test
    void roleWithPeopleIsNotDeletedAndSystemRolesAreProtected() throws Exception {
        createRole("Itest Borrar", "").andExpect(status().isCreated());
        jdbc.update("insert into address default values");
        long addressId = count("select max(id) from address");
        jdbc.update("insert into person (username, email, status, address_id) values ('role-admin.itest', 'role-admin@test.local', 'DELETED', ?)", addressId);
        jdbc.update("insert into person_role (person_id, role_id) select p.id, r.id from person p, role r where p.email = 'role-admin@test.local' and r.name = 'ITEST_BORRAR'");
        String body = "{\"reason\":\"" + REASON + "\"}";

        asDirector(delete("/roles/ITEST_BORRAR"), body)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.details.personCount").value(1));
        asDirector(delete("/roles/ALUMNO"), body).andExpect(status().isConflict());

        jdbc.update("delete from person_role where role_id = (select id from role where name = 'ITEST_BORRAR')");
        asDirector(delete("/roles/ITEST_BORRAR"), body).andExpect(status().isNoContent());

        assertThat(count("select count(*) from role where name in ('ITEST_BORRAR', 'ALUMNO')")).isEqualTo(1);
    }

    @Test
    void editingChangesLabelAndRejectsStaleVersionsSystemRolesAndDuplicates() throws Exception {
        createRole("Itest Editar", "").andExpect(status().isCreated());
        createRole("Itest Editar", "").andExpect(status().isConflict());
        long version = count("select version from role where name = 'ITEST_EDITAR'");

        asDirector(patch("/roles/ITEST_EDITAR"), "{\"label\":\"Itest Renombrado\",\"version\":" + version + ",\"reason\":\"" + REASON + "\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("ITEST_EDITAR"))
                .andExpect(jsonPath("$.label").value("Itest Renombrado"));
        asDirector(patch("/roles/ITEST_EDITAR"), "{\"label\":\"Otro\",\"version\":" + version + ",\"reason\":\"" + REASON + "\"}")
                .andExpect(status().isConflict());
        asDirector(patch("/roles/DIRECTOR"), "{\"label\":\"Otro\",\"version\":0,\"reason\":\"" + REASON + "\"}")
                .andExpect(status().isConflict());
    }
}

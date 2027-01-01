package com.red_escuela.backend.identity;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.specialist.PersonPermissionExpiryJob;
import com.red_escuela.backend.shared.permission.PersonPermissionSnapshotCache;
import com.red_escuela.backend.testsupport.SharedMockBeans;
import com.red_escuela.backend.testsupport.SlowTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@SharedMockBeans
@SlowTest(reason = "Runs every person permission scenario through HTTP against a real database")
class PersonPermissionManagementIT extends AbstractIntegrationTest {

    private static final String EMAIL_SUFFIX = ".ppm-it@example.org";
    private static final String PERMISSION = "identity.read_staff";
    private static final String REASON = "Necesita cubrir una suplencia";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PersonPermissionSnapshotCache extensionCache;
    @Autowired
    private PersonPermissionExpiryJob expiryJob;

    private Long targetId;
    private Long directorId;

    @BeforeEach
    void setUp() {
        cleanUp();
        targetId = insertPerson("target");
        directorId = insertPerson("director");
        assignRole(targetId, "PRECEPTOR");
        assignRole(directorId, "DIRECTOR");
    }

    @AfterEach
    void cleanUp() {
        String people = "select id from person where email like '%" + EMAIL_SUFFIX + "'";
        jdbc.update("delete from person_permission_extension where person_id in (" + people + ") or granted_by in (" + people + ")");
        jdbc.update("delete from person_role where person_id in (" + people + ")");
        jdbc.update("delete from person where email like '%" + EMAIL_SUFFIX + "'");
        extensionCache.invalidateAll();
    }

    @Test
    void givenADirector_whenExtendingAPreceptor_thenItIsCreatedAuditedAndAppliesAtOnce() throws Exception {
        callStaffEndpoint().andExpect(status().isForbidden());

        grant("PRECEPTOR", PERMISSION, "ADDED", null, false)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.permission").value(PERMISSION));

        callStaffEndpoint().andExpect(status().isOk());
        assertThat(auditCount("PERSON_PERMISSION_EXTENDED")).isOne();
        mockMvc.perform(get("/staff/{id}/permissions", targetId).param("role", "PRECEPTOR").with(director()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.permissions[?(@.code=='" + PERMISSION + "')].source").value("ADDED"));
    }

    @Test
    void givenAnActorWithoutTheManagePermission_whenWriting_thenEveryVerbIsForbidden() throws Exception {
        var actor = user(directorId.toString()).roles("SUBDIRECTOR");
        mockMvc.perform(post("/staff/{id}/permissions", targetId).with(actor).contentType(MediaType.APPLICATION_JSON)
                        .content(grantBody("PRECEPTOR", PERMISSION, "ADDED", null, false)))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/staff/{id}/permissions/{extensionId}", targetId, 1L).with(actor)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"" + REASON + "\"}"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/staff/{id}/permissions/restore", targetId).with(actor)
                        .contentType(MediaType.APPLICATION_JSON).content(restoreBody(false)))
                .andExpect(status().isForbidden());
    }

    @Test
    void givenAPermissionTheActorOnlyHoldsThroughTheirOwnExtension_whenGrantingIt_thenItIsForbidden() throws Exception {
        String notHeld = jdbc.queryForObject("""
                select code from permission where module <> 'billing' and not director_irrevocable and not fixed_to_director
                and code not in (select p.code from permission p join role_permission rp on rp.permission_id = p.id
                                 where rp.role in ('DIRECTOR', 'PRECEPTOR'))
                order by code limit 1""", String.class);
        grant("PRECEPTOR", notHeld, "ADDED", null, true)
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PERSON_PERMISSION_NOT_HELD_BY_ACTOR"));

        insertExtension(directorId, "DIRECTOR", notHeld, "ADDED", null);
        extensionCache.invalidateAll();

        grant("PRECEPTOR", notHeld, "ADDED", null, true).andExpect(status().isForbidden());
    }

    @Test
    void givenAFixedPermission_whenExtendingOrReducing_thenItIsRejected() throws Exception {
        grant("PRECEPTOR", "identity.manage_person_permissions", "ADDED", null, true)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PERSON_PERMISSION_NOT_EXTENDABLE"));
        grant("PRECEPTOR", "identity.manage_person_permissions", "REDUCED", null, true)
                .andExpect(jsonPath("$.code").value("PERSON_PERMISSION_NOT_EXTENDABLE"));
    }

    @Test
    void givenTheActorThemselvesOrAnUnknownPerson_whenGranting_thenForbiddenOrNotFound() throws Exception {
        mockMvc.perform(post("/staff/{id}/permissions", directorId).with(director()).contentType(MediaType.APPLICATION_JSON)
                        .content(grantBody("DIRECTOR", PERMISSION, "REDUCED", null, false)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PERSON_PERMISSION_SELF_CHANGE"));
        mockMvc.perform(post("/staff/{id}/permissions", Long.MAX_VALUE).with(director()).contentType(MediaType.APPLICATION_JSON)
                        .content(grantBody("PRECEPTOR", PERMISSION, "ADDED", null, false)))
                .andExpect(status().isNotFound());
    }

    @Test
    void givenARoleTheActorDoesNotManage_whenGranting_thenItIsForbidden() throws Exception {
        jdbc.update("""
                delete from role_manages where actor_role_id = (select id from role where name = 'DIRECTOR')
                and target_role_id = (select id from role where name = 'DOCENTE')""");
        try {
            assignRole(targetId, "DOCENTE");
            grant("DOCENTE", PERMISSION, "ADDED", null, false).andExpect(status().isForbidden());
        } finally {
            jdbc.update("""
                    insert into role_manages (actor_role_id, target_role_id)
                    select actor.id, target.id from role actor, role target
                    where actor.name = 'DIRECTOR' and target.name = 'DOCENTE'""");
        }
    }

    @Test
    void givenMoney_whenExtending_thenItDemandsAFutureExpiryAndConfirmation() throws Exception {
        String money = heldOnlyByDirector("module = 'billing'");
        grant("PRECEPTOR", money, "ADDED", null, true)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PERSON_PERMISSION_EXPIRY_REQUIRED"));
        grant("PRECEPTOR", money, "ADDED", LocalDateTime.now().minusDays(1), true)
                .andExpect(jsonPath("$.code").value("PERSON_PERMISSION_EXPIRY_NOT_FUTURE"));
        grant("PRECEPTOR", money, "ADDED", LocalDateTime.now().plusYears(5), false)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PERSON_PERMISSION_CONFIRMATION_REQUIRED"));
        grant("PRECEPTOR", money, "ADDED", LocalDateTime.now().plusYears(5), true).andExpect(status().isCreated());
    }

    @Test
    void givenADataScopePermission_whenExtending_thenItDemandsConfirmation() throws Exception {
        String scope = heldOnlyByDirector("module <> 'billing' and code like '%\\_all'");
        Boolean sensitive = jdbc.queryForObject("select sensitive from permission where code = ?", Boolean.class, scope);
        jdbc.update("update permission set sensitive = false where code = ?", scope);
        try {
            grant("PRECEPTOR", scope, "ADDED", null, false)
                    .andExpect(jsonPath("$.code").value("PERSON_PERMISSION_CONFIRMATION_REQUIRED"));
            grant("PRECEPTOR", scope, "ADDED", null, true).andExpect(status().isCreated());
        } finally {
            jdbc.update("update permission set sensitive = ? where code = ?", sensitive, scope);
        }
    }

    @Test
    void givenAChangeTheRoleAlreadyDefines_whenGranting_thenItIsRejected() throws Exception {
        grant("PRECEPTOR", PERMISSION, "REDUCED", null, false)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("PERSON_PERMISSION_REDUNDANT"));
        assignRole(targetId, "ADMINISTRATIVO");
        grant("ADMINISTRATIVO", PERMISSION, "ADDED", null, false)
                .andExpect(jsonPath("$.code").value("PERSON_PERMISSION_REDUNDANT"));
    }

    @Test
    void givenAFixedRoleOrARoleNotHeld_whenGranting_thenItIsRejected() throws Exception {
        for (String role : new String[]{"DIRECTOR", "ALUMNO", "PLATFORM_ADMIN"}) {
            grant(role, PERMISSION, "ADDED", null, false)
                    .andExpect(jsonPath("$.code").value("PERSON_PERMISSION_ROLE_NOT_EXTENDABLE"));
        }
        grant("DOCENTE", PERMISSION, "ADDED", null, false)
                .andExpect(jsonPath("$.code").value("PERSON_PERMISSION_ROLE_NOT_ASSIGNED"));
    }

    @Test
    void givenAnExtensionInForce_whenGrantingItAgainAndThenRevoking_thenItConflictsAndReturnsToTheRole() throws Exception {
        grant("PRECEPTOR", PERMISSION, "ADDED", null, false).andExpect(status().isCreated());
        grant("PRECEPTOR", PERMISSION, "ADDED", null, false)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("PERSON_PERMISSION_EXTENSION_ALREADY_EXISTS"));
        Long extensionId = jdbc.queryForObject("select id from person_permission_extension where person_id = ?", Long.class, targetId);

        revoke(extensionId).andExpect(status().isNoContent());

        callStaffEndpoint().andExpect(status().isForbidden());
        assertThat(auditCount("PERSON_PERMISSION_REVOKED")).isOne();
        revoke(extensionId).andExpect(status().isNotFound());
    }

    @Test
    void givenSeveralExtensionsInForce_whenRestoringTheRole_thenAllAreArchivedWithOneSummary() throws Exception {
        String scope = heldOnlyByDirector("module <> 'billing' and code like '%\\_all'");
        grant("PRECEPTOR", PERMISSION, "ADDED", null, false).andExpect(status().isCreated());
        grant("PRECEPTOR", scope, "ADDED", null, true).andExpect(status().isCreated());

        mockMvc.perform(post("/staff/{id}/permissions/restore", targetId).with(director())
                        .contentType(MediaType.APPLICATION_JSON).content(restoreBody(true)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.restoredCount").value(2));

        assertThat(inForceCount()).isZero();
        assertThat(auditCount("PERSON_PERMISSIONS_RESTORED")).isOne();
        assertThat(auditCount("PERSON_PERMISSION_REVOKED")).isEqualTo(2);
    }

    @Test
    void givenAnExpiredExtension_whenTheJobRuns_thenItIsArchivedBySystem() {
        insertExtension(targetId, "PRECEPTOR", PERMISSION, "ADDED", LocalDateTime.now().minusMinutes(1));

        expiryJob.archiveExpiredExtensions();

        assertThat(inForceCount()).isZero();
        assertThat(jdbc.queryForObject("""
                select count(*) from audit_log where action = 'PERSON_PERMISSION_EXPIRED' and entity_id = ?
                and actor_person_id is null""", Integer.class, targetId)).isOne();
    }

    @Test
    void givenAnExpiredExtensionNotYetArchived_whenGrantingAgain_thenTheOldOneIsArchived() throws Exception {
        insertExtension(targetId, "PRECEPTOR", PERMISSION, "ADDED", LocalDateTime.now().minusMinutes(1));

        grant("PRECEPTOR", PERMISSION, "ADDED", null, false).andExpect(status().isCreated());

        assertThat(inForceCount()).isOne();
        assertThat(auditCount("PERSON_PERMISSION_EXPIRED")).isOne();
    }

    @Test
    void givenAnExtension_whenTheRoleIsRemoved_thenItIsArchivedInTheSameOperation() throws Exception {
        assignRole(targetId, "ADMINISTRATIVO");
        grant("PRECEPTOR", PERMISSION, "ADDED", null, false).andExpect(status().isCreated());

        mockMvc.perform(put("/staff/{id}/roles", targetId).with(director()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roles\":[\"ADMINISTRATIVO\"],\"reason\":\"" + REASON + "\"}"))
                .andExpect(status().isOk());

        assertThat(inForceCount()).isZero();
        assertThat(auditCount("PERSON_PERMISSION_REVOKED")).isOne();
    }

    @Test
    void givenAnExtension_whenThePersonIsWithdrawn_thenItIsArchivedAndNoNewOneIsAccepted() throws Exception {
        grant("PRECEPTOR", PERMISSION, "ADDED", null, false).andExpect(status().isCreated());

        mockMvc.perform(post("/staff/{id}/withdraw", targetId).with(director())).andExpect(status().isNoContent());

        assertThat(inForceCount()).isZero();
        assertThat(auditCount("PERSON_PERMISSION_REVOKED")).isOne();
        grant("PRECEPTOR", PERMISSION, "ADDED", null, false)
                .andExpect(jsonPath("$.code").value("PERSON_PERMISSION_TARGET_INACTIVE"));
    }

    @Test
    void givenAnAddedExtension_whenTheRoleStartsGrantingIt_thenOnlyThatExtensionIsArchivedBySystem() throws Exception {
        String other = heldOnlyByDirector("module <> 'billing'");
        insertExtension(targetId, "PRECEPTOR", PERMISSION, "ADDED", null);
        insertExtension(targetId, "PRECEPTOR", other, "ADDED", null);
        jsonRole("PRECEPTOR", "extendedPersonCount", 1);
        readGrid().andExpect(jsonPath(affectedPath("PRECEPTOR", PERMISSION)).value(1));

        try {
            changeGrid("PRECEPTOR", PERMISSION, true);

            assertThat(inForceCodes()).containsExactly(other);
            assertThat(jdbc.queryForMap("""
                    select actor_person_id, reason from audit_log
                    where action = 'PERSON_PERMISSION_REVOKED' and entity_id = ?""", targetId))
                    .containsEntry("actor_person_id", null)
                    .containsEntry("reason", "Lo otorga el rol");
        } finally {
            changeGrid("PRECEPTOR", PERMISSION, false);
        }
        assertThat(inForceCodes()).containsExactly(other);
    }

    @Test
    void givenAReducedExtension_whenTheRoleStopsGrantingIt_thenItIsArchived() throws Exception {
        String held = jdbc.queryForObject("""
                select p.code from permission p join role_permission rp on rp.permission_id = p.id
                where rp.role = 'PRECEPTOR' and p.module = 'attendance' and not p.sensitive order by p.code limit 1""",
                String.class);
        insertExtension(targetId, "PRECEPTOR", held, "REDUCED", null);
        readGrid().andExpect(jsonPath(affectedPath("PRECEPTOR", held)).value(1));

        try {
            changeGrid("PRECEPTOR", held, false);

            assertThat(inForceCodes()).isEmpty();
            assertThat(jdbc.queryForObject("""
                    select reason from audit_log where action = 'PERSON_PERMISSION_REVOKED' and entity_id = ?""",
                    String.class, targetId)).isEqualTo("El rol ya no lo otorga");
        } finally {
            changeGrid("PRECEPTOR", held, true);
        }
    }

    @Test
    void givenAModifiedRole_whenRestoringItsBase_thenOnlyTheExtensionsThatBecameRedundantAreArchived() throws Exception {
        String other = heldOnlyByDirector("module <> 'billing'");
        changeGrid("PRECEPTOR", PERMISSION, true);
        insertExtension(targetId, "PRECEPTOR", PERMISSION, "REDUCED", null);
        insertExtension(targetId, "PRECEPTOR", other, "ADDED", null);

        mockMvc.perform(post("/roles/{code}/restore-base", "PRECEPTOR").with(director())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"" + REASON + "\",\"sensitiveConfirmed\":true}"))
                .andExpect(status().isOk());

        assertThat(inForceCodes()).containsExactly(other);
    }

    private void changeGrid(String role, String permission, boolean granted) throws Exception {
        mockMvc.perform(put("/permissions/grid").with(director()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"changes\":[{\"role\":\"" + role + "\",\"permissionCode\":\"" + permission
                                + "\",\"granted\":" + granted + "}],\"reason\":\"" + REASON
                                + "\",\"sensitiveConfirmed\":true}"))
                .andExpect(status().isOk());
    }

    private void jsonRole(String role, String field, int expected) throws Exception {
        mockMvc.perform(get("/permissions/grid").with(director()))
                .andExpect(jsonPath("$.roles[?(@.role=='" + role + "')]." + field).value(expected));
    }

    private ResultActions readGrid() throws Exception {
        return mockMvc.perform(get("/permissions/grid").with(director())).andExpect(status().isOk());
    }

    private String affectedPath(String role, String permission) {
        return "$.roles[?(@.role=='" + role + "')].extensionCounts[?(@.permissionCode=='" + permission
                + "')].personCount";
    }

    private java.util.List<String> inForceCodes() {
        return jdbc.queryForList("""
                select p.code from person_permission_extension e join permission p on p.id = e.permission_id
                where e.person_id = ? and e.revoked_at is null order by p.code""", String.class, targetId);
    }

    private ResultActions callStaffEndpoint() throws Exception {
        return mockMvc.perform(get("/staff").with(user(targetId.toString()).roles("PRECEPTOR")));
    }

    private org.springframework.test.web.servlet.request.RequestPostProcessor director() {
        return user(directorId.toString()).roles("DIRECTOR");
    }

    private ResultActions grant(String role, String permission, String effect, LocalDateTime expiresAt,
                                boolean confirmed) throws Exception {
        return mockMvc.perform(post("/staff/{id}/permissions", targetId).with(director())
                .contentType(MediaType.APPLICATION_JSON)
                .content(grantBody(role, permission, effect, expiresAt, confirmed)));
    }

    private ResultActions revoke(Long extensionId) throws Exception {
        return mockMvc.perform(delete("/staff/{id}/permissions/{extensionId}", targetId, extensionId).with(director())
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"" + REASON + "\"}"));
    }

    private String grantBody(String role, String permission, String effect, LocalDateTime expiresAt, boolean confirmed) {
        String expiry = expiresAt == null ? "" : ",\"expiresAt\":\"" + expiresAt.withNano(0) + "\"";
        return "{\"role\":\"" + role + "\",\"permission\":\"" + permission + "\",\"effect\":\"" + effect
                + "\",\"reason\":\"" + REASON + "\",\"sensitiveConfirmed\":" + confirmed + expiry + "}";
    }

    private String restoreBody(boolean confirmed) {
        return "{\"role\":\"PRECEPTOR\",\"reason\":\"" + REASON + "\",\"sensitiveConfirmed\":" + confirmed + "}";
    }

    private String heldOnlyByDirector(String condition) {
        return jdbc.queryForObject("select code from permission where " + condition + "\n" + """
                 and not director_irrevocable and not fixed_to_director
                 and id in (select permission_id from role_permission where role = 'DIRECTOR')
                 and id not in (select permission_id from role_permission where role = 'PRECEPTOR')
                 order by code limit 1""", String.class);
    }

    private void insertExtension(Long personId, String role, String permission, String effect, LocalDateTime expiresAt) {
        jdbc.update("""
                insert into person_permission_extension (person_id, role_id, permission_id, effect, reason, granted_by, granted_at, expires_at)
                select ?, r.id, p.id, ?, ?, ?, now(), ? from role r, permission p where r.name = ? and p.code = ?""",
                personId, effect, REASON, directorId, expiresAt, role, permission);
    }

    private int inForceCount() {
        return jdbc.queryForObject("select count(*) from person_permission_extension where person_id = ? and revoked_at is null",
                Integer.class, targetId);
    }

    private int auditCount(String action) {
        return jdbc.queryForObject("select count(*) from audit_log where action = ? and entity_id = ?",
                Integer.class, action, targetId);
    }

    private void assignRole(Long personId, String role) {
        jdbc.update("insert into person_role (person_id, role_id) select ?, id from role where name = ?", personId, role);
    }

    private Long insertPerson(String label) {
        jdbc.update("insert into address default values");
        Long addressId = jdbc.queryForObject("select max(id) from address", Long.class);
        String email = label + EMAIL_SUFFIX;
        jdbc.update("insert into person (username, email, status, address_id) values (?, ?, 'ACTIVE', ?)",
                label + ".ppm-it", email, addressId);
        return jdbc.queryForObject("select id from person where email = ?", Long.class, email);
    }
}

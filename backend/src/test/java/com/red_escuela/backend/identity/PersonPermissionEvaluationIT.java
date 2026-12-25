package com.red_escuela.backend.identity;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.api.PersonRecipientFinder;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PersonPermissionEffect;
import com.red_escuela.backend.identity.entity.PersonPermissionExtension;
import com.red_escuela.backend.identity.repository.PersonPermissionExtensionRepository;
import com.red_escuela.backend.shared.permission.PermissionGate;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import com.red_escuela.backend.shared.permission.PersonPermissionExtensionSource;
import com.red_escuela.backend.shared.permission.PersonPermissionSnapshotCache;
import com.red_escuela.backend.testsupport.SharedMockBeans;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@SharedMockBeans
class PersonPermissionEvaluationIT extends AbstractIntegrationTest {

    private static final String EMAIL_SUFFIX = ".ppe-eval-it@example.org";
    private static final String STAFF_PERMISSION = "identity.read_staff";
    private static final String STAFF_ENDPOINT = "/staff";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PersonPermissionExtensionRepository repository;
    @Autowired
    private PersonPermissionSnapshotCache extensionCache;
    @Autowired
    private PermissionSnapshotCache roleCache;
    @Autowired
    private PersonPermissionExtensionSource extensionSource;
    @Autowired
    private PersonRecipientFinder recipientFinder;

    private Long personId;
    private Long grantorId;

    @BeforeEach
    void setUp() {
        cleanUp();
        personId = insertPerson("target");
        grantorId = insertPerson("grantor");
        extensionCache.invalidateAll();
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from person_permission_extension where granted_by in (select id from person where email like '%" + EMAIL_SUFFIX + "')");
        jdbc.update("delete from person where email like '%" + EMAIL_SUFFIX + "'");
        extensionCache.invalidateAll();
    }

    @Test
    void givenAnAddedExtensionInForce_whenCallingAProtectedEndpoint_thenItIsAllowedAndWithoutItForbidden() throws Exception {
        assertThat(roleGrants("PRECEPTOR", STAFF_PERMISSION)).isFalse();
        mockMvc.perform(get(STAFF_ENDPOINT).with(user(personId.toString()).roles("PRECEPTOR")))
                .andExpect(status().isForbidden());

        saveExtension("PRECEPTOR", STAFF_PERMISSION, PersonPermissionEffect.ADDED, null, false);
        extensionCache.invalidate(personId);

        mockMvc.perform(get(STAFF_ENDPOINT).with(user(personId.toString()).roles("PRECEPTOR")))
                .andExpect(status().isOk());
    }

    @Test
    void givenAReducedExtensionInForce_whenCallingTheEndpointAndReadingMyPermissions_thenItIsForbiddenAndAbsent() throws Exception {
        assertThat(roleGrants("ADMINISTRATIVO", STAFF_PERMISSION)).isTrue();
        saveExtension("ADMINISTRATIVO", STAFF_PERMISSION, PersonPermissionEffect.REDUCED, null, false);

        mockMvc.perform(get(STAFF_ENDPOINT).with(user(personId.toString()).roles("ADMINISTRATIVO")))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/me/permissions").with(user(personId.toString()).roles("ADMINISTRATIVO")))
                .andExpect(jsonPath("$.permissionCodes").value(not(hasItem(STAFF_PERMISSION))));
    }

    @Test
    void givenAnAddedExtensionInForce_whenReadingMyPermissions_thenItIsIncluded() throws Exception {
        saveExtension("PRECEPTOR", STAFF_PERMISSION, PersonPermissionEffect.ADDED, null, false);

        mockMvc.perform(get("/me/permissions").with(user(personId.toString()).roles("PRECEPTOR")))
                .andExpect(jsonPath("$.permissionCodes").value(hasItem(STAFF_PERMISSION)));
    }

    @Test
    void givenAnExpiredExtensionAndNoJobRun_whenEvaluating_thenItIsNotGranted() throws Exception {
        saveExtension("PRECEPTOR", STAFF_PERMISSION, PersonPermissionEffect.ADDED, LocalDateTime.now().minusMinutes(1), false);

        mockMvc.perform(get(STAFF_ENDPOINT).with(user(personId.toString()).roles("PRECEPTOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void givenAnExtensionThatExpiresLater_whenEvaluating_thenItIsGrantedWhileInForce() throws Exception {
        saveExtension("PRECEPTOR", STAFF_PERMISSION, PersonPermissionEffect.ADDED, LocalDateTime.now().plusDays(1), false);

        mockMvc.perform(get(STAFF_ENDPOINT).with(user(personId.toString()).roles("PRECEPTOR")))
                .andExpect(status().isOk());
    }

    @Test
    void givenARevokedExtension_whenEvaluating_thenItDoesNotApply() throws Exception {
        saveExtension("PRECEPTOR", STAFF_PERMISSION, PersonPermissionEffect.ADDED, null, true);

        mockMvc.perform(get(STAFF_ENDPOINT).with(user(personId.toString()).roles("PRECEPTOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void givenTwoRolesAndExtensionsInOnlyOne_whenEvaluatingBeforeActiveRole_thenTheUnionIncludesOnlyThatRolesExtensions() throws Exception {
        saveExtension("PRECEPTOR", STAFF_PERMISSION, PersonPermissionEffect.ADDED, null, false);
        saveExtension("DOCENTE", "identity.update_staff", PersonPermissionEffect.ADDED, null, false);

        String bothRoles = mockMvc.perform(get("/me/permissions").with(user(personId.toString()).roles("PRECEPTOR", "DOCENTE")))
                .andReturn().getResponse().getContentAsString();
        String onlyPreceptor = mockMvc.perform(get("/me/permissions").with(user(personId.toString()).roles("PRECEPTOR")))
                .andReturn().getResponse().getContentAsString();

        List<String> bothCodes = com.jayway.jsonpath.JsonPath.read(bothRoles, "$.permissionCodes");
        List<String> preceptorCodes = com.jayway.jsonpath.JsonPath.read(onlyPreceptor, "$.permissionCodes");
        assertThat(bothCodes).contains(STAFF_PERMISSION, "identity.update_staff");
        assertThat(preceptorCodes).contains(STAFF_PERMISSION).doesNotContain("identity.update_staff");
    }

    @Test
    void givenAddedAndReducedExtensions_whenFindingRecipientsByPermission_thenAddedIsIncludedAndReducedExcluded() {
        Long reducedPersonId = insertPerson("reduced");
        Long administrativeId = insertPerson("administrative");
        assignRole(reducedPersonId, "ADMINISTRATIVO");
        assignRole(administrativeId, "ADMINISTRATIVO");
        assignRole(personId, "PRECEPTOR");
        saveExtension(personId, "PRECEPTOR", STAFF_PERMISSION, PersonPermissionEffect.ADDED);
        saveExtension(reducedPersonId, "ADMINISTRATIVO", STAFF_PERMISSION, PersonPermissionEffect.REDUCED);

        List<Long> recipientIds = recipientFinder.findByPermission(STAFF_PERMISSION).stream().map(Person::getId).toList();

        assertThat(recipientIds).contains(personId, administrativeId).doesNotContain(reducedPersonId);
    }

    @Test
    void givenThePropertyTurnedOff_whenEvaluating_thenExtensionsAreIgnored() {
        saveExtension("PRECEPTOR", STAFF_PERMISSION, PersonPermissionEffect.ADDED, null, false);
        PersonPermissionSnapshotCache disabled = new PersonPermissionSnapshotCache(extensionSource, Clock.systemUTC(), false);
        PermissionGate disabledGate = new PermissionGate(roleCache, disabled);
        PermissionGate enabledGate = new PermissionGate(roleCache, extensionCache);
        var authentication = new UsernamePasswordAuthenticationToken(
                personId.toString(), "n/a", AuthorityUtils.createAuthorityList("ROLE_PRECEPTOR"));

        assertThat(disabledGate.allows(authentication, STAFF_PERMISSION)).isFalse();
        assertThat(disabledGate.grantedTo(authentication)).doesNotContain(STAFF_PERMISSION);
        assertThat(enabledGate.allows(authentication, STAFF_PERMISSION)).isTrue();
    }

    @Test
    void givenACachedDenial_whenTheExtensionIsCreatedAndTheCacheInvalidated_thenItAppliesBeforeTheTtl() throws Exception {
        mockMvc.perform(get(STAFF_ENDPOINT).with(user(personId.toString()).roles("PRECEPTOR")))
                .andExpect(status().isForbidden());

        saveExtension("PRECEPTOR", STAFF_PERMISSION, PersonPermissionEffect.ADDED, null, false);
        mockMvc.perform(get(STAFF_ENDPOINT).with(user(personId.toString()).roles("PRECEPTOR")))
                .andExpect(status().isForbidden());

        extensionCache.invalidate(personId);
        mockMvc.perform(get(STAFF_ENDPOINT).with(user(personId.toString()).roles("PRECEPTOR")))
                .andExpect(status().isOk());
    }

    private boolean roleGrants(String role, String permission) {
        Integer count = jdbc.queryForObject(
                "select count(*) from role_permission rp join permission p on p.id = rp.permission_id where rp.role = ? and p.code = ?",
                Integer.class, role, permission);
        return count != null && count > 0;
    }

    private void saveExtension(String role, String permission, PersonPermissionEffect effect, LocalDateTime expiresAt, boolean revoked) {
        PersonPermissionExtension extension = build(personId, role, permission, effect, expiresAt);
        if (revoked) {
            extension.setRevokedAt(LocalDateTime.now());
            extension.setRevokedBy(grantorId);
            extension.setRevokeReason("Ya no hace falta");
        }
        repository.saveAndFlush(extension);
    }

    private void saveExtension(Long forPersonId, String role, String permission, PersonPermissionEffect effect) {
        repository.saveAndFlush(build(forPersonId, role, permission, effect, null));
    }

    private PersonPermissionExtension build(Long forPersonId, String role, String permission, PersonPermissionEffect effect, LocalDateTime expiresAt) {
        return PersonPermissionExtension.builder()
                .personId(forPersonId)
                .roleId(jdbc.queryForObject("select id from role where name = ?", Long.class, role))
                .permissionId(jdbc.queryForObject("select id from permission where code = ?", Long.class, permission))
                .effect(effect)
                .reason("Necesita cubrir una suplencia")
                .grantedBy(grantorId)
                .grantedAt(LocalDateTime.now())
                .expiresAt(expiresAt)
                .build();
    }

    private void assignRole(Long forPersonId, String role) {
        jdbc.update("insert into person_role (person_id, role_id) select ?, id from role where name = ?", forPersonId, role);
    }

    private Long insertPerson(String label) {
        jdbc.update("insert into address default values");
        Long addressId = jdbc.queryForObject("select max(id) from address", Long.class);
        String email = label + EMAIL_SUFFIX;
        jdbc.update("insert into person (username, email, status, address_id) values (?, ?, 'ACTIVE', ?)", label + ".ppe-eval-it", email, addressId);
        return jdbc.queryForObject("select id from person where email = ?", Long.class, email);
    }
}

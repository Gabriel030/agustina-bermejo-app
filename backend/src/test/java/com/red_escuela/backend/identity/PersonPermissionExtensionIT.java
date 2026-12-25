package com.red_escuela.backend.identity;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.PersonPermissionEffect;
import com.red_escuela.backend.identity.entity.PersonPermissionExtension;
import com.red_escuela.backend.identity.repository.PersonPermissionExtensionRepository;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.testsupport.SharedMockBeans;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@SharedMockBeans
class PersonPermissionExtensionIT extends AbstractIntegrationTest {

    private static final String EMAIL_SUFFIX = ".ppe-it@example.org";

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PersonPermissionExtensionRepository repository;

    private Long personId;
    private Long grantorId;
    private Long roleId;
    private Long permissionId;

    @BeforeEach
    void setUp() {
        cleanUp();
        personId = insertPerson("target");
        grantorId = insertPerson("grantor");
        roleId = jdbc.queryForObject("select id from role where name = 'DOCENTE'", Long.class);
        permissionId = jdbc.queryForObject("select id from permission where code = 'identity.read_staff'", Long.class);
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from person where email like '%" + EMAIL_SUFFIX + "'");
    }

    @Test
    void givenTwoActiveExtensionsForTheSameCombination_whenSaving_thenTheSecondFails() {
        repository.saveAndFlush(extension(PersonPermissionEffect.ADDED, null));

        assertThatThrownBy(() -> repository.saveAndFlush(extension(PersonPermissionEffect.ADDED, null)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void givenAnArchivedExtension_whenSavingAnActiveOneForTheSameCombination_thenItIsAccepted() {
        PersonPermissionExtension archived = extension(PersonPermissionEffect.ADDED, null);
        archived.setRevokedAt(LocalDateTime.now());
        archived.setRevokedBy(grantorId);
        archived.setRevokeReason("Ya no hace falta");
        repository.saveAndFlush(archived);

        repository.saveAndFlush(extension(PersonPermissionEffect.REDUCED, LocalDateTime.now().plusDays(3)));

        assertThat(repository.findByPersonIdAndRevokedAtIsNull(personId)).hasSize(1);
    }

    @Test
    void givenARevokedExtensionWithoutWhoRevokedIt_whenSaving_thenItFails() {
        PersonPermissionExtension inconsistent = extension(PersonPermissionEffect.ADDED, null);
        inconsistent.setRevokedAt(LocalDateTime.now());

        assertThatThrownBy(() -> repository.saveAndFlush(inconsistent)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void givenAShortReason_whenSaving_thenItFails() {
        PersonPermissionExtension shortReason = extension(PersonPermissionEffect.ADDED, null);
        shortReason.setReason("corto");

        assertThatThrownBy(() -> repository.saveAndFlush(shortReason)).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void givenAPersonWithExtensions_whenDeletingThePerson_thenItsExtensionsAreDeleted() {
        repository.saveAndFlush(extension(PersonPermissionEffect.ADDED, null));
        assertThat(jdbc.queryForObject("select count(*) from person_permission_extension where person_id = ?", Integer.class, personId)).isEqualTo(1);

        jdbc.update("delete from person where id = ?", personId);

        assertThat(jdbc.queryForObject("select count(*) from person_permission_extension where person_id = ?", Integer.class, personId)).isZero();
    }

    @Test
    void givenTheFiveNewAuditActions_whenInsertingAuditRows_thenTheCheckConstraintAcceptsThem() {
        AuditAction[] actions = {AuditAction.PERSON_PERMISSION_EXTENDED, AuditAction.PERSON_PERMISSION_REDUCED,
                AuditAction.PERSON_PERMISSION_REVOKED, AuditAction.PERSON_PERMISSION_EXPIRED, AuditAction.PERSON_PERMISSIONS_RESTORED};

        Arrays.stream(actions).forEach(action -> jdbc.update(
                "insert into audit_log (occurred_at, action, entity_type, entity_id, reason) values (now(), ?, 'PERSON', ?, 'motivo de prueba')",
                action.name(), personId));

        assertThat(jdbc.queryForObject("select count(*) from audit_log where entity_type = 'PERSON' and entity_id = ? and action like 'PERSON_PERMISSION%'",
                Integer.class, personId)).isEqualTo(5);
        jdbc.update("delete from audit_log where entity_type = 'PERSON' and entity_id = ?", personId);
    }

    @Test
    void givenTheNewPermissions_whenReadingTheCatalog_thenManageIsFixedSensitiveAndIrrevocable() {
        assertThat(jdbc.queryForObject(
                "select fixed_to_director and sensitive and director_irrevocable from permission where code = 'identity.manage_person_permissions'",
                Boolean.class)).isTrue();
        assertThat(jdbc.queryForList(
                "select r.name from role_base_permission b join role r on r.id = b.role_id join permission p on p.id = b.permission_id where p.code = 'identity.manage_person_permissions'",
                String.class)).containsExactly("DIRECTOR");
        assertThat(jdbc.queryForList(
                "select r.name from role_base_permission b join role r on r.id = b.role_id join permission p on p.id = b.permission_id where p.code = 'identity.read_person_permissions' order by 1",
                String.class)).containsExactly("DIRECTOR", "SUBDIRECTOR");
    }

    private PersonPermissionExtension extension(PersonPermissionEffect effect, LocalDateTime expiresAt) {
        return PersonPermissionExtension.builder()
                .personId(personId)
                .roleId(roleId)
                .permissionId(permissionId)
                .effect(effect)
                .reason("Necesita cubrir una suplencia")
                .grantedBy(grantorId)
                .grantedAt(LocalDateTime.now())
                .expiresAt(expiresAt)
                .build();
    }

    private Long insertPerson(String label) {
        jdbc.update("insert into address default values");
        Long addressId = jdbc.queryForObject("select max(id) from address", Long.class);
        String email = label + EMAIL_SUFFIX;
        jdbc.update("insert into person (username, email, status, address_id) values (?, ?, 'ACTIVE', ?)", label + ".ppe-it", email, addressId);
        return jdbc.queryForObject("select id from person where email = ?", Long.class, email);
    }
}

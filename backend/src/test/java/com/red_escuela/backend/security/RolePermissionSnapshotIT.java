package com.red_escuela.backend.security;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.specialist.TablePermissionPolicyStore;
import com.red_escuela.backend.shared.permission.PermissionSnapshot;
import com.red_escuela.backend.shared.permission.RoleInheritance;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RolePermissionSnapshotIT extends AbstractIntegrationTest {

    private static final Path SNAPSHOT = Path.of("src/test/resources/security/role-effective-permissions.json");

    @Autowired
    private TablePermissionPolicyStore store;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void givenSeededRoles_whenReadingEffectivePermissions_thenTheyMatchTheSnapshotFile() {
        JsonNode snapshot = snapshotFile();
        Set<String> expected = pairsOf(snapshot);
        Set<String> expectedRoles = new TreeSet<>(snapshot.propertyNames());
        Set<String> seededRoles = new TreeSet<>(jdbcTemplate.queryForList("select name from role", String.class));

        Set<String> actual = effectivePairs();

        assertThat(seededRoles).as("roles in the role table versus role-effective-permissions.json").isEqualTo(expectedRoles);

        Set<String> granted = difference(actual, expected);
        Set<String> revoked = difference(expected, actual);
        assertThat(granted).as("granted now but missing from role-effective-permissions.json: %s", granted).isEmpty();
        assertThat(revoked).as("in role-effective-permissions.json but no longer granted: %s", revoked).isEmpty();
    }

    @Test
    void givenSubdirector_whenReadingEffectivePermissions_thenAdministrativoPermissionsAreIncluded() {
        Set<String> administrativo = permissionsOf("ADMINISTRATIVO");
        Set<String> subdirector = permissionsOf("SUBDIRECTOR");

        assertThat(RoleInheritance.inheritedBy("SUBDIRECTOR")).contains("ADMINISTRATIVO");
        assertThat(administrativo).isNotEmpty();
        assertThat(subdirector).containsAll(administrativo);
    }

    @Test
    void givenDirectorEditedGrid_whenReadingEffectivePermissions_thenTheCalculatedSnapshotReflectsIt() {
        String role = "PRECEPTOR";
        Set<String> before = permissionsOf(role);
        String revoked = before.iterator().next();
        String granted = jdbcTemplate.queryForList("select code from permission order by code", String.class).stream()
                .filter(code -> !before.contains(code))
                .findFirst()
                .orElseThrow();

        jdbcTemplate.update("insert into role_permission (role, permission_id) select ?, id from permission where code = ?", role, granted);
        jdbcTemplate.update("delete from role_permission where role = ? and permission_id in (select id from permission where code = ?)", role, revoked);
        Set<String> after = permissionsOf(role);

        assertThat(after).contains(granted).doesNotContain(revoked);
        assertThat(effectivePairs()).contains(role + "|" + granted).doesNotContain(role + "|" + revoked);
    }

    private Set<String> permissionsOf(String role) {
        PermissionSnapshot snapshot = store.load();
        Set<String> permissions = new TreeSet<>(snapshot.permissionsOf(role));
        RoleInheritance.inheritedBy(role).forEach(inherited -> permissions.addAll(snapshot.permissionsOf(inherited)));
        return permissions;
    }

    private Set<String> effectivePairs() {
        List<String> roles = jdbcTemplate.queryForList("select name from role order by name", String.class);
        Set<String> pairs = new TreeSet<>();
        roles.forEach(role -> permissionsOf(role).forEach(code -> pairs.add(role + "|" + code)));
        return pairs;
    }

    private static Set<String> difference(Set<String> left, Set<String> right) {
        Set<String> result = new TreeSet<>(left);
        result.removeAll(right);
        return result;
    }

    private static Set<String> pairsOf(JsonNode snapshot) {
        Set<String> pairs = new TreeSet<>();
        snapshot.propertyNames().forEach(role -> snapshot.get(role).forEach(code -> pairs.add(role + "|" + code.asString())));
        return pairs;
    }

    private static JsonNode snapshotFile() {
        try {
            return new ObjectMapper().readTree(Files.readString(SNAPSHOT));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

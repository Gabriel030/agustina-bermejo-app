package com.red_escuela.backend.shared.permission;

import com.red_escuela.backend.testsupport.PermissionGates;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;

import java.time.Clock;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class PermissionGateGrantedToTest {

    private final InMemoryPermissionPolicyStore store = new InMemoryPermissionPolicyStore();
    private final PermissionGate gate = PermissionGates.withoutPersonExtensions(new PermissionSnapshotCache(store, Clock.systemUTC()));

    PermissionGateGrantedToTest() {
        store.replace(new PermissionSnapshot(Map.of(
                "DOCENTE", Set.of("announcement.create", "attendance.take"),
                "ADMINISTRATIVO", Set.of("billing.read", "announcement.create"))));
    }

    private static UsernamePasswordAuthenticationToken personWith(String... authorities) {
        return new UsernamePasswordAuthenticationToken("7", "n/a", AuthorityUtils.createAuthorityList(authorities));
    }

    @Test
    void grantedToIsTheSortedUnionOfTheGrantsOfEveryRoleOfThePerson() {
        assertThat(gate.grantedTo(personWith("ROLE_DOCENTE", "ROLE_ADMINISTRATIVO")))
                .containsExactly("announcement.create", "attendance.take", "billing.read");
    }

    @Test
    void grantedToMatchesWhatAllowsDecidesForEachPermission() {
        var person = personWith("ROLE_DOCENTE");

        assertThat(gate.grantedTo(person)).allMatch(code -> gate.allows(person, code));
        assertThat(gate.allows(person, "billing.read")).isFalse();
        assertThat(gate.grantedTo(person)).doesNotContain("billing.read");
    }

    @Test
    void grantedToIgnoresAuthoritiesThatAreNotRoles() {
        assertThat(gate.grantedTo(personWith("SCOPE_read"))).isEmpty();
    }

    @Test
    void grantedToIsEmptyForARoleWithoutGrantsAndForAnonymousCallers() {
        assertThat(gate.grantedTo(personWith("ROLE_PRECEPTOR"))).isEmpty();
        assertThat(gate.grantedTo(null)).isEmpty();
        assertThat(gate.grantedTo(new AnonymousAuthenticationToken("key", "anon", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")))).isEmpty();
    }

    @Test
    void grantsTakenFromTheGridAfterAChangeAreVisibleOnceTheCacheIsFresh() {
        var person = personWith("ROLE_DOCENTE");
        assertThat(gate.grantedTo(person)).contains("attendance.take");

        store.replace(new PermissionSnapshot(Map.of("DOCENTE", Set.of("announcement.create"))));
        PermissionGate fresh = PermissionGates.withoutPersonExtensions(new PermissionSnapshotCache(store, Clock.systemUTC()));

        assertThat(fresh.grantedTo(person)).containsExactly("announcement.create");
    }
}

package com.red_escuela.backend.identity.infrastructure;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class ActiveRoleTokenTest {

    private final JwtService jwtService = new JwtService("a-test-secret-that-is-long-enough-for-hs256-0123456789", 15,
            "issuer", "audience", false);

    @Test
    void defaultActiveRoleFollowsDisplayOrder() {
        assertThat(activeRoleOf(personWith(role("DOCENTE", 5), role("PRECEPTOR", 4)), null)).isEqualTo("PRECEPTOR");
    }

    @Test
    void platformRoleIsNotTheDefaultWhenAnInstituteRoleExists() {
        assertThat(activeRoleOf(personWith(role("PLATFORM_ADMIN", 7), role("DOCENTE", 5)), null)).isEqualTo("DOCENTE");
    }

    @Test
    void requestedHeldRoleBecomesActive() {
        assertThat(activeRoleOf(personWith(role("DOCENTE", 5), role("PRECEPTOR", 4)), "DOCENTE")).isEqualTo("DOCENTE");
    }

    @Test
    void requestedRoleNotHeldFallsBackToDefault() {
        assertThat(activeRoleOf(personWith(role("DOCENTE", 5)), "DIRECTOR")).isEqualTo("DOCENTE");
    }

    private String activeRoleOf(Person person, String requestedRole) {
        return jwtService.validateAndParse(jwtService.generateAccessToken(person, requestedRole))
                .get(JwtService.ACTIVE_ROLE_CLAIM, String.class);
    }

    private static Person personWith(Role... roles) {
        Person person = new Person();
        person.setId(1L);
        person.getRoles().addAll(Arrays.asList(roles));
        return person;
    }

    private static Role role(String name, int displayOrder) {
        Role role = new Role();
        role.setName(name);
        role.setDisplayOrder(displayOrder);
        return role;
    }
}

package com.red_escuela.backend.identity.entity;

import com.red_escuela.backend.identity.api.SeededRoles;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class RoleTraitsTest {

    @ParameterizedTest
    @CsvSource({
            "DOCENTE,true", "PRECEPTOR,true", "ADMINISTRATIVO,true", "SUBDIRECTOR,true",
            "DIRECTOR,false", "ALUMNO,false", "PLATFORM_ADMIN,false"
    })
    void givenSeededRole_whenAskingIfAssignableStaff_thenItIsStaffAndNotSystem(String name, boolean expected) {
        assertThat(SeededRoles.role(name).isAssignableStaff()).isEqualTo(expected);
    }

    @Test
    void givenNewStaffRoleThatAdmitsPreceptorAssignment_whenPersonHoldsIt_thenPersonAdmitsAssignment() {
        Role coordinator = SeededRoles.role("COORDINADOR");
        coordinator.setStaff(true);
        coordinator.setAdmitsPreceptorAssignment(true);
        Person person = new Person();
        person.getRoles().add(coordinator);

        assertThat(coordinator.isAssignableStaff()).isTrue();
        assertThat(person.admitsPreceptorAssignment()).isTrue();
    }

    @Test
    void givenPersonWithTeacherRoleOnly_whenAskingPreceptorAssignment_thenNo() {
        Person person = new Person();
        person.getRoles().add(SeededRoles.role("DOCENTE"));

        assertThat(person.admitsPreceptorAssignment()).isFalse();
    }
}

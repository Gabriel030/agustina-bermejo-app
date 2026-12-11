package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.repository.PersonRepository;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PersonRecipientFinderTest {

    private final PersonRepository personRepository = mock(PersonRepository.class);
    private final PersonRecipientFinder finder = new PersonRecipientFinder(personRepository);

    @Test
    void findsPeopleHoldingTheRequestedRole() {
        Person director = personWithId(1L);
        when(personRepository.findByRolesNameIn(List.of("DIRECTOR"))).thenReturn(List.of(director));
        when(personRepository.findByRolesNameIn(List.of("TEACHER"))).thenReturn(List.of());

        assertThat(finder.findByRoleName("DIRECTOR")).containsExactly(director);
        assertThat(finder.findByRoleName("TEACHER")).isEmpty();
    }

    @Test
    void findsSubdirectorsWhenTheRequestedRoleIsAdministrative() {
        Person administrative = personWithId(1L);
        Person subdirector = personWithId(2L);
        when(personRepository.findByRolesNameIn(List.of("ADMINISTRATIVO", "SUBDIRECTOR"))).thenReturn(List.of(administrative, subdirector));

        assertThat(finder.findByRoleName("ADMINISTRATIVO")).containsExactlyInAnyOrder(administrative, subdirector);
    }

    @Test
    void findsPersonHoldingBothAdministrativeAndSubdirectorRolesOnce() {
        Person both = personWithId(3L);
        when(personRepository.findByRolesNameIn(List.of("ADMINISTRATIVO", "SUBDIRECTOR"))).thenReturn(List.of(both, both));

        assertThat(finder.findByRoleName("ADMINISTRATIVO")).containsExactly(both);
    }

    @Test
    void doesNotSearchAdministrativesWhenTheRequestedRoleIsSubdirector() {
        Person subdirector = personWithId(2L);
        when(personRepository.findByRolesNameIn(List.of("SUBDIRECTOR"))).thenReturn(List.of(subdirector));

        assertThat(finder.findByRoleName("SUBDIRECTOR")).containsExactly(subdirector);
    }

    @Test
    void exactRoleSearchDoesNotAddInheritingRoles() {
        Person administrative = personWithId(1L);
        when(personRepository.findByRolesNameIn(List.of("ADMINISTRATIVO"))).thenReturn(List.of(administrative, administrative));

        assertThat(finder.findByExactRoleName("ADMINISTRATIVO")).containsExactly(administrative);
    }

    private static Person personWithId(Long id) {
        Person person = new Person();
        person.setId(id);
        return person;
    }
}

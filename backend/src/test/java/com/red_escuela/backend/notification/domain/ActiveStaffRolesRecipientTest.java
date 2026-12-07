package com.red_escuela.backend.notification.domain;

import com.red_escuela.backend.identity.api.PersonRecipientFinder;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.StatusType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ActiveStaffRolesRecipientTest {

    private final PersonRecipientFinder finder = mock(PersonRecipientFinder.class);

    private static Person person(long id, StatusType status) {
        Person person = new Person();
        person.setId(id);
        person.setStatus(status);
        return person;
    }

    @Test
    void resolvesOnlyActivePeopleOfTheGivenRolesWithoutDuplicates() {
        Person director = person(1L, StatusType.ACTIVE);
        Person inactiveDirector = person(2L, StatusType.INACTIVE);
        Person administrative = person(3L, StatusType.ACTIVE);
        Person subdirector = person(4L, StatusType.ACTIVE);
        Person inactiveSubdirector = person(5L, StatusType.INACTIVE);
        when(finder.findByRoleName("DIRECTOR")).thenReturn(List.of(director, inactiveDirector, administrative));
        when(finder.findByRoleName("ADMINISTRATIVO")).thenReturn(List.of(administrative, subdirector, inactiveSubdirector));

        List<Person> resolved = new ActiveStaffRolesRecipient("DIRECTOR", "ADMINISTRATIVO").resolve(finder);

        assertThat(resolved).containsExactlyInAnyOrder(director, administrative, subdirector);
    }
}

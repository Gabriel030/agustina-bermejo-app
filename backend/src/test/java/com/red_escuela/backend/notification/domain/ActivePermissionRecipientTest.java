package com.red_escuela.backend.notification.domain;

import com.red_escuela.backend.identity.api.PersonRecipientFinder;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.StatusType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ActivePermissionRecipientTest {

    private final PersonRecipientFinder finder = mock(PersonRecipientFinder.class);

    private static Person person(long id, StatusType status) {
        Person person = new Person();
        person.setId(id);
        person.setStatus(status);
        return person;
    }

    @Test
    void resolvesOnlyActiveHoldersOfThePermission() {
        Person active = person(1L, StatusType.ACTIVE);
        Person inactive = person(2L, StatusType.INACTIVE);
        when(finder.findByPermission("notice.preceptor_withdrawn")).thenReturn(List.of(active, inactive));

        List<Person> resolved = new ActivePermissionRecipient("notice.preceptor_withdrawn").resolve(finder);

        assertThat(resolved).containsExactly(active);
    }
}

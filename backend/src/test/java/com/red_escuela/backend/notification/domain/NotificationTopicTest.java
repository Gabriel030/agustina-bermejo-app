package com.red_escuela.backend.notification.domain;

import com.red_escuela.backend.identity.api.PersonRecipientFinder;
import com.red_escuela.backend.identity.entity.Person;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NotificationTopicTest {

    private final PersonRecipientFinder finder = mock(PersonRecipientFinder.class);

    private static Person person(long id) {
        Person person = new Person();
        person.setId(id);
        return person;
    }

    @Test
    void collectionSupervisionReachesOnlyHoldersOfItsNoticePermission() {
        Person holder = person(1L);
        when(finder.findByPermission("notice.collection_supervision")).thenReturn(List.of(holder));

        assertThat(NotificationTopic.COLLECTION_SUPERVISION.resolve(finder)).containsExactly(holder);
    }

    @Test
    void billingConfigurationSupervisionReachesOnlyHoldersOfTheReadPricesPermission() {
        Person holder = person(4L);
        when(finder.findByPermission("billing.read_prices")).thenReturn(List.of(holder));

        assertThat(NotificationTopic.BILLING_CONFIGURATION_SUPERVISION.resolve(finder)).containsExactly(holder);
    }

    @Test
    void requesterRecipientReachesOnlyThePersonWhoAskedForTheChange() {
        Person requester = person(5L);
        when(finder.findById(5L)).thenReturn(Optional.of(requester));

        assertThat(new RequesterRecipient(5L).resolve(finder)).containsExactly(requester);
    }

    @Test
    void requesterRecipientWithoutPersonReachesNobody() {
        assertThat(new RequesterRecipient(null).resolve(finder)).isEmpty();
    }
}

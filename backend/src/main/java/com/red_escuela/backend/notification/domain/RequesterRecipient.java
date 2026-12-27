package com.red_escuela.backend.notification.domain;

import com.red_escuela.backend.identity.api.PersonRecipientFinder;
import com.red_escuela.backend.identity.entity.Person;

import java.util.List;

public record RequesterRecipient(Long personId) implements NotificationRecipient {
    @Override
    public List<Person> resolve(PersonRecipientFinder personRecipientFinder) {
        if (personId == null) {
            return List.of();
        }
        return personRecipientFinder.findById(personId).stream().toList();
    }
}

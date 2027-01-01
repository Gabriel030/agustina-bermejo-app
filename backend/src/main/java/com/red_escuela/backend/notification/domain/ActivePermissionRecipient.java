package com.red_escuela.backend.notification.domain;

import com.red_escuela.backend.identity.api.PersonRecipientFinder;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.StatusType;

import java.util.List;

public record ActivePermissionRecipient(String permission) implements NotificationRecipient {

    @Override
    public List<Person> resolve(PersonRecipientFinder personRecipientFinder) {
        return personRecipientFinder.findByPermission(permission).stream()
                .filter(person -> person.getStatus() == StatusType.ACTIVE)
                .toList();
    }
}

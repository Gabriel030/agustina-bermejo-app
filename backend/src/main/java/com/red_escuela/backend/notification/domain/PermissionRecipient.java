package com.red_escuela.backend.notification.domain;

import com.red_escuela.backend.identity.api.PersonRecipientFinder;
import com.red_escuela.backend.identity.entity.Person;

import java.util.List;

public record PermissionRecipient(String permission) implements NotificationRecipient {
    @Override
    public List<Person> resolve(PersonRecipientFinder personRecipientFinder) {
        return personRecipientFinder.findByPermission(permission);
    }
}

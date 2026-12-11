package com.red_escuela.backend.notification.domain;

import com.red_escuela.backend.identity.api.PersonRecipientFinder;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.StatusType;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record ActiveStaffRolesRecipient(List<String> roles) implements NotificationRecipient {

    public ActiveStaffRolesRecipient(String... roles) {
        this(List.of(roles));
    }

    @Override
    public List<Person> resolve(PersonRecipientFinder personRecipientFinder) {
        Map<Long, Person> activeById = new LinkedHashMap<>();
        for (String role : roles) {
            personRecipientFinder.findByExactRoleName(role).stream()
                    .filter(person -> person.getStatus() == StatusType.ACTIVE)
                    .forEach(person -> activeById.putIfAbsent(person.getId(), person));
        }
        return List.copyOf(activeById.values());
    }
}

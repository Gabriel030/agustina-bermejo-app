package com.red_escuela.backend.notification.domain;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.api.PersonRecipientFinder;

import java.util.List;

public enum NotificationTopic implements NotificationRecipient {
    DIRECTOR_APPROVALS(new RoleRecipient("DIRECTOR")),
    EVALUATION_CONFIG_SUPERVISION(new RoleRecipient("DIRECTOR"), new RoleRecipient("ADMINISTRATIVO")),
    BILLING_CONFIGURATION_SUPERVISION(new RoleRecipient("DIRECTOR"), new RoleRecipient("ADMINISTRATIVO")),
    DISCOUNT_SUPERVISION(new RoleRecipient("DIRECTOR")),
    GRADUATION_SUPERVISION(new RoleRecipient("ADMINISTRATIVO"), new RoleRecipient("DIRECTOR")),
    ENROLLMENT_SECRETARIAT(new RoleRecipient("ADMINISTRATIVO"), new RoleRecipient("PRECEPTOR")),
    COLLECTION_SUPERVISION(new RoleRecipient("DIRECTOR"), new RoleRecipient("ADMINISTRATIVO")),
    PAYMENT_REVERSAL_SUPERVISION(new RoleRecipient("DIRECTOR"), new RoleRecipient("ADMINISTRATIVO")),
    BILLING_RUN_SUPERVISION(new RoleRecipient("DIRECTOR"), new RoleRecipient("ADMINISTRATIVO")),
    HOLIDAY_CALENDAR_ADMINISTRATION(new RoleRecipient("ADMINISTRATIVO")),
    CLOSURE_SECRETARIAT(new RoleRecipient("ADMINISTRATIVO")),
    TERM_CLOSURE_SUPERVISION(new RoleRecipient("DIRECTOR"), new RoleRecipient("ADMINISTRATIVO")),
    GRADE_PUBLICATION_AUTHORIZATION(new RoleRecipient("DIRECTOR"), new RoleRecipient("SUBDIRECTOR"));

    private final List<NotificationRecipient> members;

    NotificationTopic(NotificationRecipient... members) {
        this.members = List.of(members);
    }

    @Override
    public List<Person> resolve(PersonRecipientFinder personRecipientFinder) {
        return members.stream()
                .flatMap(member -> member.resolve(personRecipientFinder).stream())
                .distinct()
                .toList();
    }
}

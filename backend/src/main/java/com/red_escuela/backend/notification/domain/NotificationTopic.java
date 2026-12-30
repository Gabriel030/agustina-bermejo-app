package com.red_escuela.backend.notification.domain;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.api.PersonRecipientFinder;

import java.util.List;

public enum NotificationTopic implements NotificationRecipient {
    DIRECTOR_APPROVALS(new RoleRecipient("DIRECTOR")),
    EVALUATION_CONFIG_SUPERVISION(new RoleRecipient("DIRECTOR"), new RoleRecipient("ADMINISTRATIVO"), new RoleRecipient("SUBDIRECTOR")),
    BILLING_CONFIGURATION_SUPERVISION(new PermissionRecipient("billing.read_prices")),
    DISCOUNT_SUPERVISION(new RoleRecipient("DIRECTOR")),
    PAYMENT_PROOF_SECRETARIAT(new RoleRecipient("ADMINISTRATIVO")),
    GRADUATION_SUPERVISION(new RoleRecipient("ADMINISTRATIVO"), new RoleRecipient("SUBDIRECTOR"), new RoleRecipient("DIRECTOR")),
    ENROLLMENT_SECRETARIAT(new RoleRecipient("ADMINISTRATIVO"), new RoleRecipient("SUBDIRECTOR"), new RoleRecipient("PRECEPTOR")),
    COLLECTION_SUPERVISION(new RoleRecipient("DIRECTOR"), new RoleRecipient("ADMINISTRATIVO"), new RoleRecipient("SUBDIRECTOR")),
    PAYMENT_REVERSAL_SUPERVISION(new RoleRecipient("DIRECTOR"), new RoleRecipient("ADMINISTRATIVO"), new RoleRecipient("SUBDIRECTOR")),
    BILLING_RUN_SUPERVISION(new RoleRecipient("DIRECTOR"), new RoleRecipient("ADMINISTRATIVO"), new RoleRecipient("SUBDIRECTOR")),
    HOLIDAY_CALENDAR_ADMINISTRATION(new RoleRecipient("ADMINISTRATIVO"), new RoleRecipient("SUBDIRECTOR")),
    CLOSURE_SECRETARIAT(new RoleRecipient("ADMINISTRATIVO"), new RoleRecipient("SUBDIRECTOR")),
    TERM_CLOSURE_SUPERVISION(new RoleRecipient("DIRECTOR"), new RoleRecipient("ADMINISTRATIVO"), new RoleRecipient("SUBDIRECTOR")),
    CERTIFICATE_EXCEPTION_SECRETARIAT(new RoleRecipient("ADMINISTRATIVO"), new RoleRecipient("SUBDIRECTOR")),
    GRADE_PUBLICATION_AUTHORIZATION(new RoleRecipient("DIRECTOR"), new RoleRecipient("SUBDIRECTOR")),
    PLAN_TRANSITION_SUPERVISION(new RoleRecipient("DIRECTOR"), new RoleRecipient("ADMINISTRATIVO"));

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

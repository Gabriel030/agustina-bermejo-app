package com.red_escuela.backend.notification.domain;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.api.PersonRecipientFinder;

import java.util.List;

public enum NotificationTopic implements NotificationRecipient {
    DIRECTOR_APPROVALS("notice.director_approvals"),
    EVALUATION_CONFIG_SUPERVISION("notice.evaluation_config_supervision"),
    BILLING_CONFIGURATION_SUPERVISION("billing.read_prices"),
    DISCOUNT_SUPERVISION("notice.discount_supervision"),
    PAYMENT_PROOF_SECRETARIAT("notice.payment_proof_secretariat"),
    GRADUATION_SUPERVISION("notice.graduation_supervision"),
    ENROLLMENT_SECRETARIAT("notice.enrollment_secretariat"),
    COLLECTION_SUPERVISION("notice.collection_supervision"),
    PAYMENT_REVERSAL_SUPERVISION("notice.payment_reversal_supervision"),
    BILLING_RUN_SUPERVISION("notice.billing_run_supervision"),
    HOLIDAY_CALENDAR_ADMINISTRATION("notice.holiday_calendar_administration"),
    CLOSURE_SECRETARIAT("notice.closure_secretariat"),
    TERM_CLOSURE_SUPERVISION("notice.term_closure_supervision"),
    CERTIFICATE_EXCEPTION_SECRETARIAT("notice.certificate_exception_secretariat"),
    GRADE_PUBLICATION_AUTHORIZATION("notice.grade_publication_authorization"),
    PLAN_TRANSITION_SUPERVISION("notice.plan_transition_supervision");

    private final String permission;

    NotificationTopic(String permission) {
        this.permission = permission;
    }

    @Override
    public List<Person> resolve(PersonRecipientFinder personRecipientFinder) {
        return personRecipientFinder.findByPermission(permission);
    }
}

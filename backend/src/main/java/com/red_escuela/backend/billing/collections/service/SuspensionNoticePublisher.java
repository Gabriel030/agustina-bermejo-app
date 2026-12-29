package com.red_escuela.backend.billing.collections.service;

import com.red_escuela.backend.billing.collections.domain.EnrollmentKind;
import com.red_escuela.backend.billing.collections.repository.EnrollmentDebtFactsQuery;
import com.red_escuela.backend.billing.configuration.domain.CollectionReminderSettings;
import com.red_escuela.backend.billing.configuration.service.BillingConfigurationReader;
import com.red_escuela.backend.billing.events.EnrollmentSuspendedEvent;
import com.red_escuela.backend.billing.events.SuspensionLiftedEvent.EnrollmentType;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Optional;

@Component
public class SuspensionNoticePublisher {
    private final BillingConfigurationReader configurationReader;
    private final EnrollmentDebtFactsQuery factsQuery;
    private final ApplicationEventPublisher eventPublisher;

    public SuspensionNoticePublisher(BillingConfigurationReader configurationReader, EnrollmentDebtFactsQuery factsQuery,
                                     ApplicationEventPublisher eventPublisher) {
        this.configurationReader = configurationReader;
        this.factsQuery = factsQuery;
        this.eventPublisher = eventPublisher;
    }

    public void announce(EnrollmentKind kind, Long enrollmentId, Optional<Long> studentPersonId, LocalDate suspendedOn) {
        boolean enabled = configurationReader.findCollectionReminderSettingsEffectiveOn(suspendedOn)
                .orElse(CollectionReminderSettings.initial())
                .suspensionNoticeEnabled();
        if (!enabled) {
            return;
        }
        EnrollmentType type = kind == EnrollmentKind.PROGRAM ? EnrollmentType.PROGRAM : EnrollmentType.COURSE;
        studentPersonId.ifPresent(personId -> eventPublisher.publishEvent(EnrollmentSuspendedEvent.suspended(type, enrollmentId, personId,
                factsQuery.findEnrollmentNameOf(kind, enrollmentId), factsQuery.findOverdueAmountsOf(kind, enrollmentId, suspendedOn))));
    }
}

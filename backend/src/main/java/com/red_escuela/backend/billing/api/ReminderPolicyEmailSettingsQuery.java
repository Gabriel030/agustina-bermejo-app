package com.red_escuela.backend.billing.api;

import com.red_escuela.backend.billing.collections.service.ReminderPolicyResolver;
import com.red_escuela.backend.billing.configuration.domain.CollectionReminderSettings;
import com.red_escuela.backend.billing.configuration.domain.ReminderSendingOverrides;
import com.red_escuela.backend.billing.configuration.domain.TeachingGroup;
import com.red_escuela.backend.billing.configuration.service.BillingConfigurationReader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class ReminderPolicyEmailSettingsQuery {

    private final ReminderPolicyResolver policyResolver;
    private final BillingConfigurationReader configurationReader;

    public ReminderPolicyEmailSettingsQuery(ReminderPolicyResolver policyResolver, BillingConfigurationReader configurationReader) {
        this.policyResolver = policyResolver;
        this.configurationReader = configurationReader;
    }

    @Transactional(readOnly = true)
    public Optional<ReminderPolicyEmailSettings> settingsForInvoices(List<Long> invoiceIdsByPrecedence, LocalDate date) {
        return policyResolver.findTargetOfInvoices(invoiceIdsByPrecedence).map(target -> {
            CollectionReminderSettings settings = configurationReader.reminderScheduleFor(target, date).settings();
            return new ReminderPolicyEmailSettings(settings.emailWindowStart(), settings.emailWindowEnd(), settings.dailyEmailCap(),
                    configurationReader.findDailyEmailCapScope(target, date).orElse(null));
        });
    }

    @Transactional(readOnly = true)
    public List<ReminderPolicyWindow> policyWindowsEffectiveOn(LocalDate date) {
        return Arrays.stream(TeachingGroup.values())
                .flatMap(group -> configurationReader.listReminderScheduleTopicsEffectiveOn(group, date).stream())
                .filter(topic -> topic.schedule() != null && !topic.schedule().followsGroupSchedule())
                .map(topic -> topic.schedule().sendingOverrides())
                .filter(ReminderPolicyEmailSettingsQuery::definesWindow)
                .map(overrides -> new ReminderPolicyWindow(overrides.emailWindowStart(), overrides.emailWindowEnd()))
                .distinct().toList();
    }

    private static boolean definesWindow(ReminderSendingOverrides overrides) {
        return Objects.nonNull(overrides.emailWindowStart()) && Objects.nonNull(overrides.emailWindowEnd());
    }
}

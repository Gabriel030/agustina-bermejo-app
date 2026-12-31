package com.red_escuela.backend.billing.collections.service;

import com.red_escuela.backend.billing.collections.repository.ReminderFactsQuery;
import com.red_escuela.backend.billing.configuration.domain.CollectionReminderSettings;
import com.red_escuela.backend.billing.configuration.domain.ReminderScheduleTarget;
import com.red_escuela.backend.billing.configuration.domain.TeachingGroup;
import com.red_escuela.backend.billing.configuration.service.BillingConfigurationReader;
import com.red_escuela.backend.enrollment.api.EnrollmentReminderTarget;
import com.red_escuela.backend.enrollment.api.EnrollmentReminderTargetFinder;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

@Component
public class ReminderPolicyResolver {

    private final ReminderFactsQuery factsQuery;
    private final EnrollmentReminderTargetFinder enrollmentTargets;
    private final BillingConfigurationReader configurationReader;

    public ReminderPolicyResolver(ReminderFactsQuery factsQuery, EnrollmentReminderTargetFinder enrollmentTargets,
                                  BillingConfigurationReader configurationReader) {
        this.factsQuery = factsQuery;
        this.enrollmentTargets = enrollmentTargets;
        this.configurationReader = configurationReader;
    }

    public Map<Long, ReminderScheduleTarget> findTargetsOfInvoices(Collection<Long> invoiceIds) {
        if (invoiceIds.isEmpty()) {
            return Map.of();
        }
        List<ReminderFactsQuery.InvoiceEnrollmentRow> rows = factsQuery.findEnrollmentsOfInvoices(invoiceIds);
        Map<Long, EnrollmentReminderTarget> programs = enrollmentTargets.findProgramEnrollmentTargets(
                rows.stream().map(ReminderFactsQuery.InvoiceEnrollmentRow::programEnrollmentId).filter(Objects::nonNull).distinct().toList());
        Map<Long, EnrollmentReminderTarget> courses = enrollmentTargets.findCourseEnrollmentTargets(
                rows.stream().map(ReminderFactsQuery.InvoiceEnrollmentRow::courseEnrollmentId).filter(Objects::nonNull).distinct().toList());
        Map<Long, ReminderScheduleTarget> targets = new HashMap<>();
        rows.forEach(row -> targetOf(programs.get(row.programEnrollmentId()), courses.get(row.courseEnrollmentId()))
                .ifPresent(target -> targets.putIfAbsent(row.invoiceId(), target)));
        return targets;
    }

    public Optional<ReminderScheduleTarget> findTargetOfInvoices(List<Long> invoiceIdsByPrecedence) {
        Map<Long, ReminderScheduleTarget> targets = findTargetsOfInvoices(invoiceIdsByPrecedence);
        return invoiceIdsByPrecedence.stream().map(targets::get).filter(Objects::nonNull).findFirst();
    }

    public Optional<ReminderScheduleTarget> findTargetOfEnrollment(Long programEnrollmentId, Long courseEnrollmentId) {
        if (programEnrollmentId != null) {
            return targetOf(enrollmentTargets.findProgramEnrollmentTargets(List.of(programEnrollmentId)).get(programEnrollmentId), null);
        }
        return targetOf(null, enrollmentTargets.findCourseEnrollmentTargets(List.of(courseEnrollmentId)).get(courseEnrollmentId));
    }

    public CollectionReminderSettings settingsFor(Optional<ReminderScheduleTarget> target, LocalDate date) {
        return target.map(found -> configurationReader.reminderScheduleFor(found, date).settings())
                .orElseGet(() -> configurationReader.collectionReminderSettingsEffectiveOn(date));
    }

    private static Optional<ReminderScheduleTarget> targetOf(EnrollmentReminderTarget program, EnrollmentReminderTarget course) {
        if (program != null && program.programId() != null) {
            return Optional.of(new ReminderScheduleTarget(TeachingGroup.PROGRAMS, program.programId()));
        }
        if (course != null && course.courseId() != null) {
            return Optional.of(new ReminderScheduleTarget(TeachingGroup.MONTHLY_COURSES, course.courseId()));
        }
        return Optional.empty();
    }
}

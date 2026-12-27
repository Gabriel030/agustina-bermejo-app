package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.enrollment.api.SectionEnrollmentFinder;
import com.red_escuela.backend.identity.api.InstitutionAcademicSettings;
import com.red_escuela.backend.identity.api.InstitutionAcademicSettingsReader;
import com.red_escuela.backend.shared.scheduling.ScheduledJobItemCounter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ExpireApprovalPendingPromotionsJobTest {

    private static final LocalDate TODAY = LocalDate.of(2027, 3, 1);

    private final SectionEnrollmentFinder finder = mock(SectionEnrollmentFinder.class);
    private final InstitutionAcademicSettingsReader settingsReader = mock(InstitutionAcademicSettingsReader.class);
    private final ApprovalPendingPromotionExpirer expirer = mock(ApprovalPendingPromotionExpirer.class);
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();
    private final Clock clock = Clock.fixed(Instant.parse("2027-03-01T12:00:00Z"), ZoneOffset.UTC);
    private final ExpireApprovalPendingPromotionsJob job =
            new ExpireApprovalPendingPromotionsJob(finder, settingsReader, expirer, clock, new ScheduledJobItemCounter(registry));

    private double itemCount(String result) {
        return registry.get(ScheduledJobItemCounter.METER_NAME).tag("job", "ExpireApprovalPendingPromotionsJob").tag("result", result).counter().count();
    }

    @Test
    void aPromotionThatFailsToExpireCountsAsItemFailureAndTheOthersAsSuccess() {
        InstitutionAcademicSettings settings = mock(InstitutionAcademicSettings.class);
        when(settings.approvalPendingValidityYears()).thenReturn(2);
        when(settingsReader.read()).thenReturn(settings);
        when(finder.findPendingPromotionIdsGradedBefore(any())).thenReturn(List.of(1L, 2L, 3L));
        when(expirer.expire(1L, TODAY)).thenReturn(true);
        when(expirer.expire(2L, TODAY)).thenThrow(new IllegalStateException("boom"));
        when(expirer.expire(3L, TODAY)).thenReturn(true);

        int expired = job.expireDuePromotionsOn(TODAY);

        assertThat(expired).isEqualTo(2);
        assertThat(itemCount("success")).isEqualTo(2.0);
        assertThat(itemCount("failure")).isEqualTo(1.0);
    }
}

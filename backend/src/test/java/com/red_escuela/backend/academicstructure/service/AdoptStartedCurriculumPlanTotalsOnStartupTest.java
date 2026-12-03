package com.red_escuela.backend.academicstructure.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdoptStartedCurriculumPlanTotalsOnStartupTest {

    @Mock
    private CurriculumPlanService curriculumPlanService;

    private final Clock clock = Clock.fixed(Instant.parse("2027-01-01T12:00:00Z"), ZoneOffset.UTC);

    @Test
    void startupRunsTheJobAndAnUnchangedSecondRunAdoptsNothing() {
        when(curriculumPlanService.adoptTotalsOfStartedPlans(LocalDate.of(2027, 1, 1))).thenReturn(2, 0);
        AdoptStartedCurriculumPlanTotalsJob job = new AdoptStartedCurriculumPlanTotalsJob(curriculumPlanService, clock);
        AdoptStartedCurriculumPlanTotalsOnStartup startup = new AdoptStartedCurriculumPlanTotalsOnStartup(job);

        startup.adoptTotalsOnStartup();
        startup.adoptTotalsOnStartup();

        verify(curriculumPlanService, times(2)).adoptTotalsOfStartedPlans(LocalDate.of(2027, 1, 1));
    }

    @Test
    void failureOfTheJobIsLoggedAndDoesNotStopTheStartup() {
        AdoptStartedCurriculumPlanTotalsJob job = mock(AdoptStartedCurriculumPlanTotalsJob.class);
        doThrow(new IllegalStateException("boom")).when(job).adoptTotalsOfStartedPlans();
        AdoptStartedCurriculumPlanTotalsOnStartup startup = new AdoptStartedCurriculumPlanTotalsOnStartup(job);

        assertThatCode(startup::adoptTotalsOnStartup).doesNotThrowAnyException();

        verify(job).adoptTotalsOfStartedPlans();
    }
}

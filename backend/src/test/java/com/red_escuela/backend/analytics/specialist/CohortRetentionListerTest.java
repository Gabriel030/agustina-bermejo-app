package com.red_escuela.backend.analytics.specialist;

import com.red_escuela.backend.analytics.dto.CohortRetentionItemResponse;
import com.red_escuela.backend.enrollment.api.CohortRetentionReader;
import com.red_escuela.backend.enrollment.api.CohortRetentionRowView;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class CohortRetentionListerTest {

    private final CohortRetentionReader reader = mock(CohortRetentionReader.class);
    private final Clock clock = Clock.fixed(Instant.parse("2026-12-18T12:00:00Z"), ZoneOffset.UTC);
    private final CohortRetentionLister lister = new CohortRetentionLister(reader, clock);

    @Test
    void retentionIsTheShareOfTheCohortThatDidNotDropOut() {
        when(reader.readCohortRetention(eq(7L), any(LocalDateTime.class)))
                .thenReturn(List.of(new CohortRetentionRowView(1, "2025-1C", 7, "Programación", 40, 30, 0, 4, 6, null, null, null, null, null, 0, 0, false)));

        CohortRetentionItemResponse item = lister.list(7L).cohorts().get(0);

        assertThat(item.retentionPercent().points()).isEqualByComparingTo("90");
        assertThat(item.droppedOut()).isEqualTo(4);
    }

    @Test
    void aCohortWithoutEnrollmentsHasNoRetention() {
        when(reader.readCohortRetention(eq(null), any(LocalDateTime.class)))
                .thenReturn(List.of(new CohortRetentionRowView(1, "2025-1C", 7, "Programación", 0, 0, 0, 0, 0, null, null, null, null, null, 0, 0, false)));

        assertThat(lister.list(null).cohorts().get(0).retentionPercent()).isNull();
    }

    @Test
    void aCohortBelowTheMinimumSizeHasInsufficientData() {
        when(reader.readCohortRetention(eq(null), any(LocalDateTime.class))).thenReturn(List.of(
                new CohortRetentionRowView(1, "2025-1C", 7, "Programación", CohortRetentionLister.MINIMUM_ENROLLED_FOR_RATES - 1, 0, 0, 0, 0, null, null, null, null, null, 0, 0, false),
                new CohortRetentionRowView(2, "2025-2C", 7, "Programación", CohortRetentionLister.MINIMUM_ENROLLED_FOR_RATES, 0, 0, 0, 0, null, null, null, null, null, 0, 0, false)));

        assertThat(lister.list(null).cohorts()).extracting(CohortRetentionItemResponse::insufficientData).containsExactly(true, false);
    }

    @Test
    void theImportedDataFlagTravelsFromTheReaderToTheResponse() {
        when(reader.readCohortRetention(eq(null), any(LocalDateTime.class)))
                .thenReturn(List.of(new CohortRetentionRowView(1, "2025-1C", 7, "Programación", 40, 40, 0, 0, 0, null, null, null, null, null, 0, 0, true)));

        assertThat(lister.list(null).cohorts().get(0).includesImportedData()).isTrue();
    }

    @Test
    void theReaderReceivesTheCurrentInstantOfTheClock() {
        lister.list(null);

        org.mockito.Mockito.verify(reader).readCohortRetention(null, LocalDateTime.of(2026, 12, 18, 12, 0));
    }

    @Test
    void aMissingRetentionIsOmittedFromTheJsonInsteadOfSentAsNull() throws Exception {
        CohortRetentionItemResponse item = new CohortRetentionItemResponse(1, "2025-1C", 7, "Programación", 0, 0, 0, 0, 0, null, null, null, null, null, null, 0, 0, false, false);

        assertThat(new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(item)).doesNotContain("retentionPercent");
    }
}

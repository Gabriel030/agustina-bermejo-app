package com.red_escuela.backend.billing.run.service;

import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRun;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRunItem;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRunItemResult;
import com.red_escuela.backend.billing.run.domain.MonthlyInvoiceRunMode;
import com.red_escuela.backend.billing.run.repository.MonthlyInvoiceRunItemRepository;
import com.red_escuela.backend.billing.run.repository.MonthlyInvoiceRunRepository;
import com.red_escuela.backend.billing.run.repository.NightlyBillingRunRepository;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class BillingRunAlertReaderTest {
    private static final LocalDate MARCH = LocalDate.of(2027, 3, 1);
    private static final LocalDate APRIL = LocalDate.of(2027, 4, 1);

    private final MonthlyInvoiceRunRepository monthlyRuns = mock(MonthlyInvoiceRunRepository.class);
    private final MonthlyInvoiceRunItemRepository monthlyItems = mock(MonthlyInvoiceRunItemRepository.class);
    private final BillingRunAlertReader reader = new BillingRunAlertReader(mock(NightlyBillingRunRepository.class), monthlyRuns, monthlyItems,
            Clock.fixed(APRIL.plusDays(10).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC));

    private MonthlyInvoiceRun runOf(long id, LocalDate period) {
        MonthlyInvoiceRun run = mock(MonthlyInvoiceRun.class);
        when(run.getId()).thenReturn(id);
        when(run.getPeriod()).thenReturn(period);
        when(run.getBusinessDate()).thenReturn(period);
        return run;
    }

    @Test
    void listsTheMissedMonthAndTheRunWithExhaustedRetries() {
        MonthlyInvoiceRun march = runOf(5, MARCH);
        MonthlyInvoiceRunItem item = mock(MonthlyInvoiceRunItem.class);
        when(item.getMonthlyInvoiceRunId()).thenReturn(5L);
        when(monthlyRuns.findFirstByModeOrderByPeriodAsc(MonthlyInvoiceRunMode.REAL)).thenReturn(Optional.of(march));
        when(monthlyRuns.findByModeAndStatusNotAndPeriodBetween(any(), any(), any(), any())).thenReturn(List.of(march));
        when(monthlyRuns.findByBusinessDateBetween(any(), any())).thenReturn(List.of(march));
        when(monthlyItems.findByResultAndMonthlyInvoiceRunIdIn(eq(MonthlyInvoiceRunItemResult.RETRIES_EXHAUSTED), any())).thenReturn(List.of(item, item));

        assertThat(reader.listBillingRunAlerts(MARCH.minusMonths(1), APRIL.plusDays(5)))
                .extracting(alert -> alert.type().name(), alert -> alert.businessDate(), alert -> alert.monthlyInvoiceRunId())
                .containsExactly(tuple("MONTHLY_INVOICE_RUN_MISSED", APRIL, null), tuple("MONTHLY_INVOICE_ITEM_RETRIES_EXHAUSTED", MARCH, 5L));
    }
}

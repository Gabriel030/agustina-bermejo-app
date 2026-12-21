package com.red_escuela.backend.billing.invoice.service;

import org.junit.jupiter.api.Tag;
import com.red_escuela.backend.billing.configuration.service.BillingConfigurationReader;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.InvoiceIssuingReason;
import com.red_escuela.backend.billing.invoice.domain.StudentSnapshot;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingContext;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingRequest;
import com.red_escuela.backend.billing.invoice.operation.IssuingTestData;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.billing.pricing.domain.PriceVersionResolution;
import com.red_escuela.backend.billing.pricing.service.PriceReader;
import com.red_escuela.backend.billing.repository.ProgramYearBillingTemplateRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@Tag("D-566")
class EnrollmentBackedInvoiceIssuingContextLoaderLockingTest {
    private static final LocalDate CLOCK_TODAY = LocalDate.of(2026, 12, 21);

    private final JdbcTemplate jdbcTemplate = mock(JdbcTemplate.class);
    private final PriceReader priceReader = mock(PriceReader.class);
    private final ProgramYearBillingTemplateRepository templateRepository = mock(ProgramYearBillingTemplateRepository.class);
    private final InvoiceRepository invoiceRepository = mock(InvoiceRepository.class);
    private final BillingConfigurationReader configurationReader = mock(BillingConfigurationReader.class);
    private final StudentSnapshotFinder snapshotFinder = mock(StudentSnapshotFinder.class);
    private final EnrollmentBackedInvoiceIssuingContextLoader loader = new EnrollmentBackedInvoiceIssuingContextLoader(jdbcTemplate, priceReader, templateRepository,
            invoiceRepository, configurationReader, Clock.fixed(CLOCK_TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC), snapshotFinder);
    private final InvoiceIssuingRequest request = IssuingTestData.request(FeeType.MONTHLY_INSTALLMENT, InvoiceIssuingReason.MONTHLY_RUN, IssuingTestData.TODAY, 3L, null);

    @BeforeEach
    void stubCollaborators() {
        when(jdbcTemplate.query(anyString(), any(RowMapper.class), anyLong())).thenReturn(List.of(true));
        when(jdbcTemplate.queryForObject(anyString(), eq(String.class), anyLong())).thenReturn("ARS");
        when(priceReader.findPriceVersionEffectiveOn(any(), any(), any())).thenReturn(Optional.of(new PriceVersionResolution(7L, IssuingTestData.ars("100.00"),
                IssuingTestData.ars("0.00"), IssuingTestData.ars("100.00"))));
        when(snapshotFinder.findSnapshotOfStudent(anyLong())).thenReturn(new StudentSnapshot("Ana Perez", "123", null));
        when(templateRepository.lockForShare(3L)).thenReturn(Optional.of(3L));
        when(templateRepository.existsById(3L)).thenReturn(true);
        when(templateRepository.findProgramIdById(3L)).thenReturn(5L);
        when(templateRepository.findTermIdById(3L)).thenReturn(9L);
        when(configurationReader.requireYearTermsEffectiveOn(anyLong(), anyLong(), any())).thenReturn(mock(com.red_escuela.backend.billing.configuration.domain.YearBillingTerms.class));
    }

    @Test
    void loadingWithoutLocksNeverRunsForUpdateNorLocksTheTemplate() {
        LocalDate projectedIssueDate = LocalDate.of(2027, 2, 1);

        InvoiceIssuingContext context = loader.loadContextWithoutLocks(request, projectedIssueDate);

        ArgumentCaptor<String> queries = ArgumentCaptor.forClass(String.class);
        verify(jdbcTemplate).query(queries.capture(), any(RowMapper.class), anyLong());
        assertThat(queries.getValue()).doesNotContainIgnoringCase("for update").contains("program_enrollment");
        verify(templateRepository, never()).lockForShare(anyLong());
        assertThat(context.facts().issueDate()).isEqualTo(projectedIssueDate);
        assertThat(context.facts().enrollmentMatchesRecipient()).isTrue();
    }

    @Test
    void loadingLockingTheRecipientStillRunsForUpdateAndLocksTheTemplateWithTheClockDate() {
        InvoiceIssuingContext context = loader.loadContextLockingRecipient(request);

        ArgumentCaptor<String> queries = ArgumentCaptor.forClass(String.class);
        verify(jdbcTemplate).query(queries.capture(), any(RowMapper.class), anyLong());
        assertThat(queries.getValue()).containsIgnoringCase("for update");
        verify(templateRepository).lockForShare(3L);
        verify(templateRepository, never()).existsById(anyLong());
        assertThat(context.facts().issueDate()).isEqualTo(CLOCK_TODAY);
    }

    @Test
    void loadingWithoutLocksStillResolvesTheSamePriceVersionForTheRequestPricingDate() {
        loader.loadContextWithoutLocks(request, LocalDate.of(2027, 2, 1));

        verify(priceReader).findPriceVersionEffectiveOn(any(), eq(FeeType.MONTHLY_INSTALLMENT), eq(request.pricingDate()));
    }
}

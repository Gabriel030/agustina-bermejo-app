package com.red_escuela.backend.billing.invoice.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.red_escuela.backend.academicstructure.api.ProgramCohortFinder;
import com.red_escuela.backend.academicstructure.api.ProgramCohortView;
import com.red_escuela.backend.billing.configuration.service.BillingConfigurationReader;
import com.red_escuela.backend.billing.service.ProgramYearBillingTemplateService;
import java.time.Clock;
import org.junit.jupiter.api.Test;

class ProgramAdmissionInvoiceIssuerTest {

    private final InvoiceIssuingService issuingService = mock(InvoiceIssuingService.class);
    private final BillingConfigurationReader configurationReader = mock(BillingConfigurationReader.class);
    private final ProgramYearBillingTemplateService templateService = mock(ProgramYearBillingTemplateService.class);
    private final ProgramCohortFinder cohortFinder = mock(ProgramCohortFinder.class);
    private final ProgramAdmissionInvoiceIssuer issuer = new ProgramAdmissionInvoiceIssuer(issuingService, configurationReader, templateService, cohortFinder, Clock.systemUTC());

    @Test
    void cohortWithoutTemplateIssuesNoAdmissionInvoice() {
        when(cohortFinder.findViewOrThrow(3L)).thenReturn(new ProgramCohortView(3L, null, 2L, null, null, null, null, null, null, null, null, null, null, null, null));

        assertThat(issuer.issueAdmissionInvoice(1L, 2L, 3L)).isNull();

        verifyNoInteractions(issuingService, configurationReader, templateService);
    }
}

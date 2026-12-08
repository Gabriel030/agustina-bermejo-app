package com.red_escuela.backend.billing.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.service.ProgramAdmissionInvoiceIssuer;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class BillingProgramAdmissionInvoiceAdapterTest {

    private final ProgramAdmissionInvoiceIssuer issuer = mock(ProgramAdmissionInvoiceIssuer.class);
    private final CurrentBillingModePort billingMode = mock(CurrentBillingModePort.class);
    private final BillingProgramAdmissionInvoiceAdapter adapter = new BillingProgramAdmissionInvoiceAdapter(issuer, billingMode);
    private final Program program = mock(Program.class);
    private final ProgramCohort cohort = mock(ProgramCohort.class);

    @Test
    void returnsNoInvoiceWhenBillingIsOff() {
        when(billingMode.currentMode()).thenReturn(BillingMode.OFF);

        assertThat(adapter.issueAdmissionInvoice(1L, program, cohort)).isEmpty();
        verifyNoInteractions(issuer);
    }

    @ParameterizedTest
    @EnumSource(value = BillingMode.class, names = {"MIRROR", "FULL"})
    void delegatesToTheIssuerWhenBillingIsMirrorOrFull(BillingMode mode) {
        when(billingMode.currentMode()).thenReturn(mode);
        Invoice invoice = mock(Invoice.class);
        when(invoice.getId()).thenReturn(55L);
        when(issuer.issueAdmissionInvoice(1L, program, cohort)).thenReturn(invoice);

        assertThat(adapter.issueAdmissionInvoice(1L, program, cohort)).contains(55L);
    }
}

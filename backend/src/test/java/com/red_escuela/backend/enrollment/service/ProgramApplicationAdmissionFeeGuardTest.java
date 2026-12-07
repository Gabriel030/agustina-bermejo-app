package com.red_escuela.backend.enrollment.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.red_escuela.backend.enrollment.api.AdmissionInvoiceViewPort;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentApplicationRepository;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProgramApplicationAdmissionFeeGuardTest {

    private final ProgramEnrollmentApplicationRepository applicationRepository = mock(ProgramEnrollmentApplicationRepository.class);
    private final AdmissionInvoiceViewPort viewPort = mock(AdmissionInvoiceViewPort.class);
    private final ProgramApplicationAdmissionFeeGuard guard = new ProgramApplicationAdmissionFeeGuard(applicationRepository, viewPort);

    @Test
    void reportsUnpaidWhenThePortSaysSoForTheApprovedInvoiceIds() {
        when(applicationRepository.findAdmissionInvoiceIdsOfApproved(7L, 9L)).thenReturn(List.of(11L, 12L));
        when(viewPort.anyInvoiceUnpaid(List.of(11L, 12L))).thenReturn(true);

        assertThat(guard.hasApprovedWithUnpaidAdmissionInvoice(7L, 9L)).isTrue();
    }

    @Test
    void reportsNotUnpaidWhenThePortSaysAllArePaid() {
        when(applicationRepository.findAdmissionInvoiceIdsOfApproved(7L, 9L)).thenReturn(List.of(11L));
        when(viewPort.anyInvoiceUnpaid(List.of(11L))).thenReturn(false);

        assertThat(guard.hasApprovedWithUnpaidAdmissionInvoice(7L, 9L)).isFalse();
    }

    @Test
    void reportsNotUnpaidWithoutApprovedInvoices() {
        when(applicationRepository.findAdmissionInvoiceIdsOfApproved(7L, 9L)).thenReturn(List.of());

        assertThat(guard.hasApprovedWithUnpaidAdmissionInvoice(7L, 9L)).isFalse();
    }
}

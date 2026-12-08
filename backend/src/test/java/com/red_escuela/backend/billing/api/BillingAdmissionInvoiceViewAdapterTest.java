package com.red_escuela.backend.billing.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.InvoicePaymentStatus;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class BillingAdmissionInvoiceViewAdapterTest {

    private final InvoiceRepository invoiceRepository = mock(InvoiceRepository.class);
    private final BillingAdmissionInvoiceViewAdapter adapter = new BillingAdmissionInvoiceViewAdapter(invoiceRepository);

    private Invoice invoiceWith(InvoicePaymentStatus status) {
        Invoice invoice = mock(Invoice.class);
        when(invoice.getPaymentStatus()).thenReturn(status);
        return invoice;
    }

    @ParameterizedTest
    @EnumSource(value = InvoicePaymentStatus.class, names = {"PENDING", "PAYMENT_UNDER_REVIEW", "OVERDUE", "CANCELLED"})
    void everyStatusExceptPaidCountsAsUnpaid(InvoicePaymentStatus status) {
        Invoice invoice = invoiceWith(status);
        when(invoiceRepository.findByIdIn(List.of(1L))).thenReturn(List.of(invoice));

        assertThat(adapter.anyInvoiceUnpaid(List.of(1L))).isTrue();
    }

    @Test
    void aPaidInvoiceIsNotUnpaid() {
        Invoice invoice = invoiceWith(InvoicePaymentStatus.PAID);
        when(invoiceRepository.findByIdIn(List.of(1L))).thenReturn(List.of(invoice));

        assertThat(adapter.anyInvoiceUnpaid(List.of(1L))).isFalse();
    }

    @Test
    void aNullPaymentStatusIsNotUnpaid() {
        Invoice invoice = invoiceWith(null);
        when(invoiceRepository.findByIdIn(List.of(1L))).thenReturn(List.of(invoice));

        assertThat(adapter.anyInvoiceUnpaid(List.of(1L))).isFalse();
    }

    @Test
    void anEmptyIdListIsNotUnpaidAndSkipsTheQuery() {
        assertThat(adapter.anyInvoiceUnpaid(List.of())).isFalse();
        verifyNoInteractions(invoiceRepository);
    }

    @Test
    void oneUnpaidInvoiceAmongPaidOnesIsEnough() {
        List<Invoice> invoices = List.of(invoiceWith(InvoicePaymentStatus.PAID), invoiceWith(InvoicePaymentStatus.PENDING), invoiceWith(InvoicePaymentStatus.PAID));
        when(invoiceRepository.findByIdIn(List.of(1L, 2L, 3L))).thenReturn(invoices);

        assertThat(adapter.anyInvoiceUnpaid(List.of(1L, 2L, 3L))).isTrue();
    }

    @Test
    void onlyPaidInvoicesAreNotUnpaid() {
        List<Invoice> invoices = List.of(invoiceWith(InvoicePaymentStatus.PAID), invoiceWith(InvoicePaymentStatus.PAID));
        when(invoiceRepository.findByIdIn(List.of(1L, 2L))).thenReturn(invoices);

        assertThat(adapter.anyInvoiceUnpaid(List.of(1L, 2L))).isFalse();
    }
}

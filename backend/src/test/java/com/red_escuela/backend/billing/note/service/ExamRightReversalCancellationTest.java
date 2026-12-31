package com.red_escuela.backend.billing.note.service;

import com.red_escuela.backend.billing.account.service.StudentCurrentAccountService;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.service.InvoiceCreditAccessService;
import com.red_escuela.backend.billing.operation.BillingOperationPipeline;
import com.red_escuela.backend.billing.operation.SystemActorExecution;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Optional;

import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@Tag("D-579")
class ExamRightReversalCancellationTest {

    private final InvoiceCreditAccessService invoices = mock(InvoiceCreditAccessService.class);
    private final CancelInvoiceOperation cancelInvoiceOperation = mock(CancelInvoiceOperation.class);
    private final ExamRightSettlementListener settlement = new ExamRightSettlementListener(invoices, mock(StudentCurrentAccountService.class),
            mock(BillingOperationPipeline.class), cancelInvoiceOperation, mock(IssueCreditNoteOperation.class), mock(SystemActorExecution.class),
            mock(ApplicationEventPublisher.class));

    @Test
    void aReopenedExamRightThatOwesNothingIsLeftAsItIs() {
        Invoice invoice = mock(Invoice.class, RETURNS_DEEP_STUBS);
        when(invoice.isExamRightReleased()).thenReturn(true);
        when(invoice.isPayable()).thenReturn(true);
        when(invoice.getAmounts().outstandingAmount()).thenReturn(NonNegativeMoney.zero(Currency.ARS));
        when(invoices.findInvoice(1L)).thenReturn(Optional.of(invoice));

        settlement.cancelReleasedExamRightsReopenedByTheReversal(List.of(1L));

        verifyNoInteractions(cancelInvoiceOperation);
    }
}

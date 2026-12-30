package com.red_escuela.backend.billing.payment.operation;

import com.red_escuela.backend.billing.invoice.domain.ExamRightRelease;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.billing.operation.PaymentVerification;
import com.red_escuela.backend.billing.payment.domain.BankTransferReceiptSubmissionResult;
import com.red_escuela.backend.billing.usecase.paymentreceipt.ApprovePaymentReceiptUseCase;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("D-578")
@Tag("D-579")
class ExamRightPaymentReversalIT extends AbstractBankTransferReceiptHttpIT {

    @Autowired
    ApprovePaymentReceiptUseCase approveReceipt;
    @Autowired
    InvoiceRepository invoiceRepository;

    private long approvedTransfer(Debtor debtor, Long invoiceId) {
        BankTransferReceiptSubmissionResult submitted = submit(command(debtor, List.of(invoiceId), "15000.00", TODAY, nextOperationNumber()));
        approveReceipt.approve(submitted.receiptId(), staff.getId(), PaymentVerification.none());
        return submitted.paymentId();
    }

    private void release(Long invoiceId, ExamRightRelease release) {
        inTransaction(() -> {
            invoiceRepository.findById(invoiceId).orElseThrow().markExamRightReleased(release);
            return null;
        });
    }

    private void revoke(long paymentId) throws Exception {
        mockMvc.perform(post("/payments/{id}/approval-revocation", paymentId).header("Authorization", "Bearer " + staffToken("DIRECTOR"))
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Aprobada por error\"}")).andExpect(status().isOk());
    }

    @ParameterizedTest
    @EnumSource(ExamRightRelease.class)
    @Tag("D-206")
    void revokingThePaymentOfAReleasedExamRightCancelsTheCharge(ExamRightRelease release) throws Exception {
        Debtor debtor = debtor();
        Long fee = invoiceOf(debtor, "15000.00", MARCH_DUE);
        long paymentId = approvedTransfer(debtor, fee);
        release(fee, release);

        revoke(paymentId);

        assertThat(paymentStatusOfInvoice(fee)).isEqualTo("CANCELLED");
    }

    @Test
    @Tag("D-206")
    void aChargebackOfThePaymentOfAReleasedExamRightCancelsTheCharge() throws Exception {
        Debtor debtor = debtor();
        Long fee = invoiceOf(debtor, "15000.00", MARCH_DUE);
        long paymentId = approvedTransfer(debtor, fee);
        release(fee, ExamRightRelease.STUDENT_WITHDRAWAL);

        mockMvc.perform(post("/payments/{id}/chargebacks", paymentId).header("Authorization", "Bearer " + staffToken("ADMINISTRATIVO"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"amount\":{\"amount\":15000.00,\"currency\":\"ARS\"},\"chargedBackOn\":\"" + TODAY + "\",\"reference\":\"CB-EXAM-1\"}"))
                .andExpect(status().isCreated());

        assertThat(paymentStatusOfInvoice(fee)).isEqualTo("CANCELLED");
    }

    @Test
    void revokingThePaymentOfAnExamRightStillInForceReopensTheCharge() throws Exception {
        Debtor debtor = debtor();
        Long fee = invoiceOf(debtor, "15000.00", MARCH_DUE);
        long paymentId = approvedTransfer(debtor, fee);

        revoke(paymentId);

        assertThat(paymentStatusOfInvoice(fee)).isEqualTo("PENDING");
    }
}

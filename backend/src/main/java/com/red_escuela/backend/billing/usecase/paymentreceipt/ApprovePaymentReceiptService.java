package com.red_escuela.backend.billing.usecase.paymentreceipt;

import com.red_escuela.backend.billing.entity.BankTransferReceipt;
import com.red_escuela.backend.billing.operation.PaymentVerification;
import com.red_escuela.backend.billing.operation.BankTransferReceiptReviewPort;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ApprovePaymentReceiptService implements ApprovePaymentReceiptUseCase {
    private final BankTransferReceiptReviewPort reviewer;

    public ApprovePaymentReceiptService(BankTransferReceiptReviewPort reviewer) {
        this.reviewer = reviewer;
    }

    @Override
    public BankTransferReceipt approve(Long id, Long decidedByPersonId, PaymentVerification verification) {
        return reviewer.approveReceipt(id, decidedByPersonId, verification);
    }
}

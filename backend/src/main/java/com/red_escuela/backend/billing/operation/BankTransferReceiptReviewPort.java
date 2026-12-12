package com.red_escuela.backend.billing.operation;

import com.red_escuela.backend.billing.entity.BankTransferReceipt;

public interface BankTransferReceiptReviewPort {

    BankTransferReceipt approveReceipt(Long id, Long decidedByPersonId, PaymentVerification verification);

    BankTransferReceipt rejectReceipt(Long id, String reason, Long decidedByPersonId);
}

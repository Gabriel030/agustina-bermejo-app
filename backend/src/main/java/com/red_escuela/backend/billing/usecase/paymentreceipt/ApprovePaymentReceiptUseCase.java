package com.red_escuela.backend.billing.usecase.paymentreceipt;

import com.red_escuela.backend.billing.entity.BankTransferReceipt;
import com.red_escuela.backend.billing.operation.PaymentVerification;

public interface ApprovePaymentReceiptUseCase {

    BankTransferReceipt approve(Long id, Long decidedByPersonId, PaymentVerification verification);
}

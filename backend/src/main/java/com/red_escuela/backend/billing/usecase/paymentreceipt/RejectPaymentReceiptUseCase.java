package com.red_escuela.backend.billing.usecase.paymentreceipt;

import com.red_escuela.backend.billing.entity.BankTransferReceipt;

public interface RejectPaymentReceiptUseCase {
    BankTransferReceipt reject(Long id, String motivo, Long decidedByPersonId);
}

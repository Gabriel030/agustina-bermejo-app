package com.red_escuela.backend.billing.service;

import com.red_escuela.backend.billing.authorization.domain.PendingInvoiceAuthorization;
import com.red_escuela.backend.billing.entity.BankTransferReceipt;
import com.red_escuela.backend.billing.invoice.service.InvoiceView;

import java.util.List;
import java.util.Map;

public record InvoiceWithReceipts(InvoiceView view, List<BankTransferReceipt> receipts, Map<Long, String> uploaderNamesByPersonId,
                                  List<PendingInvoiceAuthorization> pendingAuthorizations) {
}

package com.red_escuela.backend.billing.dto;

import com.red_escuela.backend.billing.entity.BankTransferReceipt;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Map;

public record AdminInvoiceReceiptResponse(
        Long id, String status, String fileName, LocalDateTime uploadedAt, String uploadedByName,
        String reviewedByName, LocalDateTime reviewedAt, String rejectionReason, String rejectionCode) {

    public static AdminInvoiceReceiptResponse from(BankTransferReceipt receipt, Map<Long, String> namesByPersonId) {
        return new AdminInvoiceReceiptResponse(
                receipt.getId(), receipt.getStatus().name(), Path.of(receipt.getFilePath()).getFileName().toString(),
                receipt.getUploadedAt(), receipt.getUploadedByPersonId() == null ? null : namesByPersonId.get(receipt.getUploadedByPersonId()),
                receipt.getReviewedByPersonId() == null ? null : namesByPersonId.get(receipt.getReviewedByPersonId()),
                receipt.getReviewedAt(), receipt.getRejectionReason(),
                receipt.getRejectionCode() == null ? null : receipt.getRejectionCode().name());
    }
}

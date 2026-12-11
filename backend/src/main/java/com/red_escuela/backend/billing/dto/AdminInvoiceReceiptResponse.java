package com.red_escuela.backend.billing.dto;

import com.red_escuela.backend.billing.entity.BankTransferReceipt;
import com.red_escuela.backend.identity.entity.Person;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Map;

public record AdminInvoiceReceiptResponse(
        Long id, String status, String fileName, LocalDateTime uploadedAt, String uploadedByName,
        String reviewedByName, LocalDateTime reviewedAt, String rejectionReason, String rejectionCode) {

    public static AdminInvoiceReceiptResponse from(BankTransferReceipt receipt, Map<Long, String> uploaderNamesByPersonId) {
        return new AdminInvoiceReceiptResponse(
                receipt.getId(), receipt.getStatus().name(), Path.of(receipt.getFilePath()).getFileName().toString(),
                receipt.getUploadedAt(), receipt.getUploadedByPersonId() == null ? null : uploaderNamesByPersonId.get(receipt.getUploadedByPersonId()),
                nameOf(receipt.getReviewedBy()),
                receipt.getReviewedAt(), receipt.getRejectionReason(),
                receipt.getRejectionCode() == null ? null : receipt.getRejectionCode().name());
    }

    private static String nameOf(Person person) {
        return person == null ? null : person.getName() + " " + person.getLastname();
    }
}

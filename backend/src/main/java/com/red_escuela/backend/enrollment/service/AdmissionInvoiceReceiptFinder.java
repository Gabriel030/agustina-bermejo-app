package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.api.AdmissionReceiptPort;
import com.red_escuela.backend.enrollment.api.AdmissionReceiptView;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class AdmissionInvoiceReceiptFinder {

    private final AdmissionReceiptPort receiptPort;

    public AdmissionInvoiceReceiptFinder(AdmissionReceiptPort receiptPort) {
        this.receiptPort = receiptPort;
    }

    public AdmissionReceiptView findLatestReceiptByAdmissionInvoiceId(Long admissionInvoiceId) {
        return receiptPort.findLatestReceiptByInvoiceIds(List.of(admissionInvoiceId)).get(admissionInvoiceId);
    }

    public boolean isLatestReceiptApproved(Long admissionInvoiceId) {
        AdmissionReceiptView latest = findLatestReceiptByAdmissionInvoiceId(admissionInvoiceId);
        return latest != null && latest.isApproved();
    }

    public boolean isLatestReceiptPendingReview(Long admissionInvoiceId) {
        AdmissionReceiptView latest = findLatestReceiptByAdmissionInvoiceId(admissionInvoiceId);
        return latest != null && "PENDING_REVIEW".equals(latest.status());
    }

    public boolean isLatestReceiptPendingReviewOrApproved(Long admissionInvoiceId) {
        AdmissionReceiptView latest = findLatestReceiptByAdmissionInvoiceId(admissionInvoiceId);
        return latest != null && ("PENDING_REVIEW".equals(latest.status()) || latest.isApproved());
    }
}

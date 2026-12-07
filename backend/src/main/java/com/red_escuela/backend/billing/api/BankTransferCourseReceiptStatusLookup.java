package com.red_escuela.backend.billing.api;

import com.red_escuela.backend.billing.entity.BankTransferReceipt;
import com.red_escuela.backend.billing.repository.BankTransferReceiptRepository;
import com.red_escuela.backend.enrollment.api.CourseReceiptStatusPort;
import com.red_escuela.backend.enrollment.api.CourseReceiptStatusView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

@Service
public class BankTransferCourseReceiptStatusLookup implements CourseReceiptStatusPort {

    private final BankTransferReceiptRepository receiptRepository;

    public BankTransferCourseReceiptStatusLookup(BankTransferReceiptRepository receiptRepository) {
        this.receiptRepository = receiptRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, CourseReceiptStatusView> findByReceiptIds(Collection<Long> receiptIds) {
        Map<Long, CourseReceiptStatusView> statusByReceiptId = new HashMap<>();
        if (receiptIds.isEmpty()) {
            return statusByReceiptId;
        }
        for (BankTransferReceipt receipt : receiptRepository.findAllById(receiptIds)) {
            statusByReceiptId.put(receipt.getId(), new CourseReceiptStatusView(receipt.getStatus().name(), receipt.getRejectionReason()));
        }
        return statusByReceiptId;
    }
}

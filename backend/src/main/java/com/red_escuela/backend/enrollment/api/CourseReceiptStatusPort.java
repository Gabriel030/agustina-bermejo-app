package com.red_escuela.backend.enrollment.api;

import java.util.Collection;
import java.util.Map;

public interface CourseReceiptStatusPort {
    Map<Long, CourseReceiptStatusView> findByReceiptIds(Collection<Long> receiptIds);
}

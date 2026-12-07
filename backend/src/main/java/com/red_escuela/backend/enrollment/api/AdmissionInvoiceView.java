package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.shared.domain.Money;
import java.time.LocalDate;

public record AdmissionInvoiceView(Long id, Money total, LocalDate dueDate, String paymentStatus) {
}

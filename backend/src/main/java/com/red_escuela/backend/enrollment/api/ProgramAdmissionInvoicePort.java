package com.red_escuela.backend.enrollment.api;

import java.util.Optional;

public interface ProgramAdmissionInvoicePort {

    Optional<Long> issueAdmissionInvoice(Long studentId, Long programId, Long programCohortId);
}

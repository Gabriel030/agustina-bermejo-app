package com.red_escuela.backend.enrollment.usecase.programenrollmentapplication;

import com.red_escuela.backend.enrollment.api.AdmissionInvoiceView;

import java.util.Collection;
import java.util.Map;

public interface ListAdmissionInvoiceViewsUseCase {
    Map<Long, AdmissionInvoiceView> list(Collection<Long> admissionInvoiceIds);
}

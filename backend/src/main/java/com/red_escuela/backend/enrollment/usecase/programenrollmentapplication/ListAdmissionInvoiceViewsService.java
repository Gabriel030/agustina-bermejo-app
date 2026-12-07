package com.red_escuela.backend.enrollment.usecase.programenrollmentapplication;

import com.red_escuela.backend.enrollment.api.AdmissionInvoiceView;
import com.red_escuela.backend.enrollment.api.AdmissionInvoiceViewPort;
import com.red_escuela.backend.shared.UseCase;

import java.util.Collection;
import java.util.Map;

@UseCase
public class ListAdmissionInvoiceViewsService implements ListAdmissionInvoiceViewsUseCase {

    private final AdmissionInvoiceViewPort viewPort;

    public ListAdmissionInvoiceViewsService(AdmissionInvoiceViewPort viewPort) {
        this.viewPort = viewPort;
    }

    @Override
    public Map<Long, AdmissionInvoiceView> list(Collection<Long> admissionInvoiceIds) {
        return viewPort.findViewsByInvoiceIds(admissionInvoiceIds);
    }
}

package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.api.AdmissionInvoiceView;
import com.red_escuela.backend.enrollment.api.AdmissionInvoiceViewPort;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;

@Service
public class AdmissionInvoiceViewFinder {

    private final AdmissionInvoiceViewPort viewPort;

    public AdmissionInvoiceViewFinder(AdmissionInvoiceViewPort viewPort) {
        this.viewPort = viewPort;
    }

    public AdmissionInvoiceView findByAdmissionInvoiceId(Long admissionInvoiceId) {
        if (admissionInvoiceId == null) {
            return null;
        }
        return viewPort.findViewsByInvoiceIds(List.of(admissionInvoiceId)).get(admissionInvoiceId);
    }

    public Map<Long, AdmissionInvoiceView> findByAdmissionInvoiceIds(Collection<Long> admissionInvoiceIds) {
        return viewPort.findViewsByInvoiceIds(admissionInvoiceIds);
    }
}

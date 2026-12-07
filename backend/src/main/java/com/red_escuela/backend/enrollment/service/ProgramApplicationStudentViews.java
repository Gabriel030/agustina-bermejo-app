package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.ProgramEnrollmentApplicationResponse;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplication;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentApplicationRepository;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProgramApplicationStudentViews {

    private final ProgramEnrollmentApplicationRepository applicationRepository;
    private final ProgramEnrollmentApplicationFinder applicationFinder;
    private final ProgramEnrollmentRepository programEnrollmentRepository;
    private final AdmissionInvoiceViewFinder admissionInvoiceViewFinder;
    private final AdmissionInvoiceReceiptFinder admissionInvoiceReceiptFinder;

    public ProgramApplicationStudentViews(ProgramEnrollmentApplicationRepository applicationRepository,
                                          ProgramEnrollmentApplicationFinder applicationFinder,
                                          ProgramEnrollmentRepository programEnrollmentRepository,
                                          AdmissionInvoiceViewFinder admissionInvoiceViewFinder,
                                          AdmissionInvoiceReceiptFinder admissionInvoiceReceiptFinder) {
        this.applicationRepository = applicationRepository;
        this.applicationFinder = applicationFinder;
        this.programEnrollmentRepository = programEnrollmentRepository;
        this.admissionInvoiceViewFinder = admissionInvoiceViewFinder;
        this.admissionInvoiceReceiptFinder = admissionInvoiceReceiptFinder;
    }

    @Transactional(readOnly = true)
    public List<ProgramEnrollmentApplicationResponse> viewsOfStudent(Long studentId) {
        List<ProgramEnrollmentApplication> applications = applicationRepository.findByStudentIdOrderByRequestedAtDesc(studentId);
        var invoiceViewById = admissionInvoiceViewFinder.findByAdmissionInvoiceIds(applications.stream()
                .map(ProgramEnrollmentApplication::getAdmissionInvoiceId).filter(Objects::nonNull).collect(Collectors.toSet()));
        return applications.stream()
                .map(application -> ProgramEnrollmentApplicationResponse.from(application,
                        invoiceViewById::get,
                        admissionInvoiceReceiptFinder::findLatestReceiptByAdmissionInvoiceId,
                        applicationId -> programEnrollmentRepository.findIdByAdmissionApplicationId(applicationId).orElse(null)))
                .toList();
    }

    @Transactional(readOnly = true)
    public ProgramEnrollmentApplicationResponse viewOfApplication(Long applicationId) {
        return ProgramEnrollmentApplicationResponse.from(applicationFinder.findOrThrow(applicationId), admissionInvoiceViewFinder::findByAdmissionInvoiceId);
    }
}

package com.red_escuela.backend.enrollment.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.enrollment.api.AdmissionInvoiceView;
import com.red_escuela.backend.enrollment.api.AdmissionReceiptView;
import com.red_escuela.backend.enrollment.entity.DocumentType;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentApplication;
import com.red_escuela.backend.identity.entity.Person;

import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.module.CatalogPriced;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.function.Function;

public record ProgramEnrollmentApplicationResponse(
        Long id,
        Long studentId,
        Long programId,
        String programName,
        Long programCohortId,
        String status,
        LocalDateTime requestedAt,
        @Schema(nullable = true) LocalDateTime decidedAt,
        @Schema(nullable = true) String rejectionReason,
        @Schema(nullable = true) AdmissionInvoiceSummary admissionInvoice,
        Long programEnrollmentId,
        @Schema(nullable = true) String studentFullName,
        @Schema(nullable = true) String studentEmail,
        @Schema(nullable = true) String studentDni,
        @Schema(nullable = true) String programCohortName,
        @Schema(nullable = true) String decidedByName,
        @Schema(nullable = true) DocumentationSummary documentation)
        implements CatalogPriced<ProgramEnrollmentApplicationResponse> {

    @Override
    public ProgramEnrollmentApplicationResponse withoutPrices() {
        AdmissionInvoiceSummary invoiceWithoutAmount = admissionInvoice == null ? null
                : new AdmissionInvoiceSummary(admissionInvoice.id(), null, admissionInvoice.dueDate(), admissionInvoice.paymentStatus(),
                        admissionInvoice.receiptStatus(), admissionInvoice.receiptUploadedAt());
        return new ProgramEnrollmentApplicationResponse(id, studentId, programId, programName, programCohortId, status, requestedAt, decidedAt,
                rejectionReason, invoiceWithoutAmount, programEnrollmentId, studentFullName, studentEmail, studentDni, programCohortName,
                decidedByName, documentation);
    }

    public record AdmissionInvoiceSummary(Long id, @Schema(nullable = true) Money total, LocalDate dueDate, String paymentStatus, String receiptStatus,
                                          LocalDateTime receiptUploadedAt) {
        static AdmissionInvoiceSummary from(AdmissionInvoiceView invoice, AdmissionReceiptView latestReceipt) {
            return new AdmissionInvoiceSummary(invoice.id(), invoice.total(), invoice.dueDate(), invoice.paymentStatus(),
                    latestReceipt == null ? null : latestReceipt.status(),
                    latestReceipt == null ? null : latestReceipt.uploadedAt());
        }
    }

    public record DocumentationSummary(boolean complete, List<DocumentType> missingTypes, List<StudentDocumentResponse> documents) {
    }

    public static ProgramEnrollmentApplicationResponse withoutAdmissionInvoice(ProgramEnrollmentApplication application) {
        return from(application, invoiceId -> null);
    }

    public static ProgramEnrollmentApplicationResponse from(ProgramEnrollmentApplication application,
                                                            Function<Long, AdmissionInvoiceView> invoiceById) {
        return from(application, invoiceById, invoiceId -> null);
    }

    public static ProgramEnrollmentApplicationResponse from(ProgramEnrollmentApplication application,
                                                            Function<Long, AdmissionInvoiceView> invoiceById,
                                                            Function<Long, AdmissionReceiptView> latestReceiptByInvoiceId) {
        return from(application, invoiceById, latestReceiptByInvoiceId, applicationId -> null);
    }

    public static ProgramEnrollmentApplicationResponse from(ProgramEnrollmentApplication application,
                                                            Function<Long, AdmissionInvoiceView> invoiceById,
                                                            Function<Long, AdmissionReceiptView> latestReceiptByInvoiceId,
                                                            Function<Long, Long> enrollmentIdByApplicationId) {
        return build(application, invoiceById, latestReceiptByInvoiceId, enrollmentIdByApplicationId, null, null);
    }

    public static ProgramEnrollmentApplicationResponse forReview(ProgramEnrollmentApplication application, Function<Long, AdmissionInvoiceView> invoiceById,
                                                                 DocumentationSummary documentation, String cohortName) {
        return build(application, invoiceById, invoiceId -> null, applicationId -> null, documentation, cohortName);
    }

    private static ProgramEnrollmentApplicationResponse build(ProgramEnrollmentApplication application,
                                                              Function<Long, AdmissionInvoiceView> invoiceById,
                                                              Function<Long, AdmissionReceiptView> latestReceiptByInvoiceId,
                                                              Function<Long, Long> enrollmentIdByApplicationId,
                                                              DocumentationSummary documentation, String cohortName) {
        boolean forReview = documentation != null;
        Person studentPerson = forReview ? application.getStudent().getPerson() : null;
        return new ProgramEnrollmentApplicationResponse(
                application.getId(),
                application.getStudent().getId(),
                application.getProgram().getId(),
                application.getProgram().getName(),
                application.getProgramCohort() == null ? null : application.getProgramCohort().getId(),
                application.getStatus().name(),
                application.getRequestedAt(),
                application.getDecidedAt(),
                application.getRejectionReason(),
                admissionInvoiceSummaryOf(application, invoiceById, latestReceiptByInvoiceId),
                enrollmentIdByApplicationId.apply(application.getId()),
                forReview ? fullNameOf(studentPerson) : null,
                forReview && studentPerson.getEmail() != null ? studentPerson.getEmail().value() : null,
                forReview ? studentPerson.getDni() : null,
                cohortName,
                forReview && application.getDecidedBy() != null ? fullNameOf(application.getDecidedBy()) : null,
                documentation);
    }

    private static AdmissionInvoiceSummary admissionInvoiceSummaryOf(ProgramEnrollmentApplication application,
                                                                     Function<Long, AdmissionInvoiceView> invoiceById,
                                                                     Function<Long, AdmissionReceiptView> latestReceiptByInvoiceId) {
        Long admissionInvoiceId = application.getAdmissionInvoiceId();
        if (admissionInvoiceId == null) {
            return null;
        }
        AdmissionInvoiceView invoice = invoiceById.apply(admissionInvoiceId);
        return invoice == null ? null : AdmissionInvoiceSummary.from(invoice, latestReceiptByInvoiceId.apply(admissionInvoiceId));
    }

    private static String fullNameOf(Person person) {
        return person.getName() + " " + person.getLastname();
    }
}

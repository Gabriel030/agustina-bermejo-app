package com.red_escuela.backend.billing.controller;

import com.red_escuela.backend.billing.courseupfront.controller.RequiresCourseUpfrontAcceptance;
import com.red_escuela.backend.billing.dto.EnrollmentPaymentStatusResponse;
import com.red_escuela.backend.billing.dto.MeEnrollmentBillingStatusResponse;
import com.red_escuela.backend.billing.usecase.invoice.GetOwnCourseEnrollmentBillingStatusUseCase;
import com.red_escuela.backend.billing.usecase.invoice.GetOwnProgramEnrollmentBillingStatusUseCase;
import com.red_escuela.backend.billing.dto.BankTransferReceiptResponse;
import com.red_escuela.backend.billing.invoice.service.BankTransferReceiptResponseAssembler;
import com.red_escuela.backend.billing.dto.PriceBreakdownResponse;
import com.red_escuela.backend.billing.api.EnrollmentPaymentStandingView;
import com.red_escuela.backend.enrollment.api.EnrollmentStudentFinder;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.billing.service.InvoiceQueryService;
import com.red_escuela.backend.billing.dto.MpPreferenceResponse;
import com.red_escuela.backend.billing.usecase.paymentgateway.CreateMpPreferenceUseCase;
import com.red_escuela.backend.billing.usecase.paymentreceipt.FindOwnPaymentReceiptsUseCase;
import com.red_escuela.backend.billing.usecase.paymentreceipt.UploadPaymentReceiptUseCase;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.RequiresModule;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.stream.Stream;

@RestController
@RequiresModule(RequiresModule.BILLING)
@RequestMapping("/me")
public class MeInvoiceController {

    private final InvoiceQueryService invoiceQueryService;
    private final BankTransferReceiptResponseAssembler receiptResponseAssembler;
    private final CurrentActorFinder currentActorFinder;
    private final UploadPaymentReceiptUseCase uploadPaymentReceiptUseCase;
    private final FindOwnPaymentReceiptsUseCase findOwnPaymentReceiptsUseCase;
    private final EnrollmentStudentFinder enrollmentStudentFinder;
    private final CreateMpPreferenceUseCase createMpPreferenceUseCase;
    private final GetOwnCourseEnrollmentBillingStatusUseCase getOwnCourseEnrollmentBillingStatusUseCase;
    private final GetOwnProgramEnrollmentBillingStatusUseCase getOwnProgramEnrollmentBillingStatusUseCase;

    public MeInvoiceController(InvoiceQueryService invoiceQueryService, CurrentActorFinder currentActorFinder,
                                UploadPaymentReceiptUseCase uploadPaymentReceiptUseCase, FindOwnPaymentReceiptsUseCase findOwnPaymentReceiptsUseCase,
                                EnrollmentStudentFinder enrollmentStudentFinder,
                                CreateMpPreferenceUseCase createMpPreferenceUseCase,
                                GetOwnCourseEnrollmentBillingStatusUseCase getOwnCourseEnrollmentBillingStatusUseCase,
                                GetOwnProgramEnrollmentBillingStatusUseCase getOwnProgramEnrollmentBillingStatusUseCase,
                                BankTransferReceiptResponseAssembler receiptResponseAssembler) {
        this.invoiceQueryService = invoiceQueryService;
        this.receiptResponseAssembler = receiptResponseAssembler;
        this.currentActorFinder = currentActorFinder;
        this.uploadPaymentReceiptUseCase = uploadPaymentReceiptUseCase;
        this.findOwnPaymentReceiptsUseCase = findOwnPaymentReceiptsUseCase;
        this.enrollmentStudentFinder = enrollmentStudentFinder;
        this.createMpPreferenceUseCase = createMpPreferenceUseCase;
        this.getOwnCourseEnrollmentBillingStatusUseCase = getOwnCourseEnrollmentBillingStatusUseCase;
        this.getOwnProgramEnrollmentBillingStatusUseCase = getOwnProgramEnrollmentBillingStatusUseCase;
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @RequiresCourseUpfrontAcceptance
    @PostMapping("/invoices/{id}/mp-preference")
    @ResponseStatus(HttpStatus.CREATED)
    public MpPreferenceResponse createMpPreference(@PathVariable Long id) {
        Long studentId = currentActorFinder.currentStudentId();
        return createMpPreferenceUseCase.create(id, studentId);
    }

    @RequiresModule(value = RequiresModule.BILLING, minMode = BillingMode.FULL)
    @RequiresCourseUpfrontAcceptance
    @PostMapping("/invoices/{id}/bank-transfer-receipts")
    @ResponseStatus(HttpStatus.CREATED)
    public BankTransferReceiptResponse uploadReceipt(@PathVariable Long id, @RequestPart MultipartFile comprobante) {
        Long studentId = currentActorFinder.currentStudentId();
        return receiptResponseAssembler.assembleBankTransferReceiptResponse(uploadPaymentReceiptUseCase.upload(id, studentId, comprobante));
    }

    @GetMapping("/bank-transfer-receipts")
    public List<BankTransferReceiptResponse> myReceipts() {
        Long studentId = currentActorFinder.currentStudentId();
        return receiptResponseAssembler.assembleOwnReceiptResponses(findOwnPaymentReceiptsUseCase.findOwn(studentId));
    }

    @GetMapping("/invoices/{id}/price-breakdown")
    public PriceBreakdownResponse priceBreakdown(@PathVariable Long id) {
        Long studentId = currentActorFinder.currentStudentId();
        return invoiceQueryService.ownPriceBreakdown(studentId, id);
    }

    @GetMapping("/course-enrollments/{id}/invoices")
    public MeEnrollmentBillingStatusResponse myCourseInstallments(@PathVariable Long id) {
        Long studentId = currentActorFinder.currentStudentId();
        return getOwnCourseEnrollmentBillingStatusUseCase.get(studentId, id);
    }

    @GetMapping("/program-enrollments/{id}/invoices")
    public MeEnrollmentBillingStatusResponse myProgramInstallments(@PathVariable Long id) {
        Long studentId = currentActorFinder.currentStudentId();
        return getOwnProgramEnrollmentBillingStatusUseCase.get(studentId, id);
    }

    @GetMapping("/enrollment-payment-status")
    public List<EnrollmentPaymentStatusResponse> myPaymentStatus() {
        Long studentId = currentActorFinder.currentStudentId();
        return paymentStatusOf(studentId);
    }

    private List<EnrollmentPaymentStatusResponse> paymentStatusOf(Long studentId) {
        return Stream.concat(
                enrollmentStudentFinder.findCourseEnrollmentIdsByStudentId(studentId).stream()
                        .map(enrollmentId -> enrollmentPaymentStatusResponse("CourseEnrollment", enrollmentId, invoiceQueryService.courseStanding(enrollmentId))),
                enrollmentStudentFinder.findProgramEnrollmentIdsByStudentId(studentId).stream()
                        .map(enrollmentId -> enrollmentPaymentStatusResponse("ProgramEnrollment", enrollmentId, invoiceQueryService.programStanding(enrollmentId))))
                .toList();
    }

    private EnrollmentPaymentStatusResponse enrollmentPaymentStatusResponse(String enrollmentType, Long enrollmentId, EnrollmentPaymentStandingView standing) {
        return new EnrollmentPaymentStatusResponse(enrollmentType, enrollmentId, EnrollmentPaymentStandingView.statusOrUpToDate(standing).name(), EnrollmentPaymentStandingView.statusChangedAtOrNull(standing));
    }

}

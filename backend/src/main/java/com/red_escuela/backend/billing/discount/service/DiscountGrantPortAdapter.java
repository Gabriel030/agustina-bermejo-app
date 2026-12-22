package com.red_escuela.backend.billing.discount.service;

import com.red_escuela.backend.billing.discount.domain.DiscountBudgetCategories;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinition;
import com.red_escuela.backend.billing.discount.domain.EnrollmentKind;
import com.red_escuela.backend.billing.discount.domain.EnrollmentReference;
import com.red_escuela.backend.billing.discount.domain.StudentDiscount;
import com.red_escuela.backend.billing.discount.domain.StudentDiscountGrantPreview;
import com.red_escuela.backend.billing.discount.domain.StudentDiscountGrantRequest;
import com.red_escuela.backend.billing.discount.domain.StudentDiscountStatus;
import com.red_escuela.backend.billing.discount.repository.DiscountDefinitionRepository;
import com.red_escuela.backend.billing.discount.repository.StudentDiscountRepository;
import com.red_escuela.backend.billing.invoice.domain.DiscountType;
import com.red_escuela.backend.billing.invoice.domain.InvoiceType;
import com.red_escuela.backend.billing.operation.BillingOperationOutcome;
import com.red_escuela.backend.shared.domain.MonetaryAdjustment;
import com.red_escuela.backend.shared.domain.policy.PolicyViolation;
import com.red_escuela.backend.shared.exception.NotFoundException;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import com.red_escuela.backend.shared.module.DiscountEnrollmentKind;
import com.red_escuela.backend.shared.module.DiscountGrantOutcome;
import com.red_escuela.backend.shared.module.DiscountGrantPort;
import com.red_escuela.backend.shared.module.DiscountGrantRequest;
import com.red_escuela.backend.shared.module.DiscountTerms;
import com.red_escuela.backend.shared.module.EnrollmentFeeDiscountGrantRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Component
public class DiscountGrantPortAdapter implements DiscountGrantPort {
    private static final String BILLING_NOT_FULL = "BILLING_MODE_NOT_FULL";
    private static final String DEFINITION_NOT_FOUND = "DISCOUNT_DEFINITION_NOT_FOUND";
    private static final String NOT_GRANTABLE = "DISCOUNT_NOT_GRANTABLE";
    private static final String TERMS_REQUIRED = "DISCOUNT_TERMS_REQUIRED";
    private static final String ENROLLMENT_NOT_FOUND = "ENROLLMENT_NOT_FOUND";

    private final StudentDiscountOperationRunner operationRunner;
    private final DiscountDefinitionRepository definitionRepository;
    private final StudentDiscountRepository repository;
    private final NextMonthlyInstallmentPeriodQuery nextInstallmentQuery;
    private final CurrentBillingModePort billingMode;
    private final Clock clock;

    public DiscountGrantPortAdapter(StudentDiscountOperationRunner operationRunner, DiscountDefinitionRepository definitionRepository, StudentDiscountRepository repository,
                                    NextMonthlyInstallmentPeriodQuery nextInstallmentQuery, CurrentBillingModePort billingMode, Clock clock) {
        this.operationRunner = operationRunner;
        this.definitionRepository = definitionRepository;
        this.repository = repository;
        this.nextInstallmentQuery = nextInstallmentQuery;
        this.billingMode = billingMode;
        this.clock = clock;
    }

    @Override
    @Transactional
    public DiscountGrantOutcome grant(DiscountGrantRequest request) {
        if (!billingMode.currentMode().isAtLeast(BillingMode.FULL)) {
            return new DiscountGrantOutcome.Rejected(BILLING_NOT_FULL, "La facturación no está en modo completo.");
        }
        Optional<DiscountDefinition> definition = definitionRepository.findById(request.discountDefinitionId());
        if (definition.isEmpty()) {
            return new DiscountGrantOutcome.Rejected(DEFINITION_NOT_FOUND, "El descuento del catálogo no existe.");
        }
        if (!DiscountBudgetCategories.isGrantableThroughPort(definition.get())) {
            return new DiscountGrantOutcome.Rejected(NOT_GRANTABLE, "Este tipo de descuento no se otorga por este circuito.");
        }
        Optional<MonetaryAdjustment> calculation = request.terms().map(DiscountTermsTranslator::toAdjustment).or(() -> Optional.ofNullable(definition.get().getCalculation()));
        if (calculation.isEmpty()) {
            return new DiscountGrantOutcome.Rejected(TERMS_REQUIRED, "Falta el porcentaje o el monto del descuento.");
        }
        EnrollmentReference enrollment = enrollmentOf(request);
        try {
            return grantThroughBilling(enrollment, request, definition.get(), calculation.get());
        } catch (NotFoundException notFound) {
            return new DiscountGrantOutcome.Rejected(ENROLLMENT_NOT_FOUND, notFound.getMessage());
        }
    }

    private DiscountGrantOutcome grantThroughBilling(EnrollmentReference enrollment, DiscountGrantRequest request, DiscountDefinition definition, MonetaryAdjustment calculation) {
        YearMonth from = request.fromPeriod().orElseGet(() -> nextInstallmentQuery.findNextMonthlyInstallmentPeriod(enrollment, LocalDate.now(clock)));
        StudentDiscountGrantRequest grantRequest = new StudentDiscountGrantRequest(DiscountType.SCHOLARSHIP, definition.getId(), calculation, InvoiceType.MONTHLY_INSTALLMENT,
                from, request.toPeriod().orElse(null), request.reason());
        return grantThroughBilling(enrollment, grantRequest);
    }

    @Override
    @Transactional
    public DiscountGrantOutcome grantEnrollmentFeeDiscount(EnrollmentFeeDiscountGrantRequest request) {
        if (!billingMode.currentMode().isAtLeast(BillingMode.FULL)) {
            return new DiscountGrantOutcome.Rejected(BILLING_NOT_FULL, "La facturación no está en modo completo.");
        }
        EnrollmentReference enrollment = request.enrollmentKind() == DiscountEnrollmentKind.PROGRAM ? EnrollmentReference.ofProgram(request.enrollmentId()) : EnrollmentReference.ofCourse(request.enrollmentId());
        StudentDiscountGrantRequest grantRequest = new StudentDiscountGrantRequest(DiscountType.INDIVIDUAL, null, DiscountTermsTranslator.toAdjustment(request.terms()),
                InvoiceType.ENROLLMENT_FEE, request.period(), request.period(), request.reason());
        try {
            return grantThroughBilling(enrollment, grantRequest);
        } catch (NotFoundException notFound) {
            return new DiscountGrantOutcome.Rejected(ENROLLMENT_NOT_FOUND, notFound.getMessage());
        }
    }

    private DiscountGrantOutcome grantThroughBilling(EnrollmentReference enrollment, StudentDiscountGrantRequest grantRequest) {
        Optional<StudentDiscount> existing = findAlreadyGranted(enrollment, grantRequest);
        if (existing.isPresent()) {
            return new DiscountGrantOutcome.AlreadyGranted(existing.get().getId());
        }
        StudentDiscountGrantPreview preview = operationRunner.previewGrant(enrollment, grantRequest);
        if (!preview.allowed()) {
            PolicyViolation first = preview.violations().get(0);
            return new DiscountGrantOutcome.Rejected(first.code(), first.message());
        }
        return switch (operationRunner.runGrant(enrollment, grantRequest)) {
            case BillingOperationOutcome.Processed<StudentDiscount> processed -> new DiscountGrantOutcome.Granted(processed.result().getId());
            case BillingOperationOutcome.AwaitingAuthorization<StudentDiscount> awaiting -> new DiscountGrantOutcome.AwaitingAuthorization(awaiting.authorizationRequestId());
        };
    }

    private Optional<StudentDiscount> findAlreadyGranted(EnrollmentReference enrollment, StudentDiscountGrantRequest request) {
        return liveDiscountsOf(enrollment).stream()
                .filter(existing -> Objects.equals(request.discountDefinitionId(), existing.getDiscountDefinitionId()) && existing.getDiscountType() == request.discountType()
                        && existing.getApplicableInvoiceType() == request.invoiceType() && Objects.equals(request.fromPeriod(), existing.getFromPeriod())
                        && request.calculation().equals(existing.getCalculation()))
                .findFirst();
    }

    private List<StudentDiscount> liveDiscountsOf(EnrollmentReference enrollment) {
        List<StudentDiscountStatus> statuses = List.of(StudentDiscountStatus.ACTIVE, StudentDiscountStatus.EXHAUSTED);
        return enrollment.kind() == EnrollmentKind.PROGRAM
                ? repository.findByProgramEnrollmentIdAndStatusInOrderByIdAsc(enrollment.id(), statuses)
                : repository.findByCourseEnrollmentIdAndStatusInOrderByIdAsc(enrollment.id(), statuses);
    }

    private static EnrollmentReference enrollmentOf(DiscountGrantRequest request) {
        return request.enrollmentKind() == DiscountEnrollmentKind.PROGRAM ? EnrollmentReference.ofProgram(request.enrollmentId()) : EnrollmentReference.ofCourse(request.enrollmentId());
    }
}

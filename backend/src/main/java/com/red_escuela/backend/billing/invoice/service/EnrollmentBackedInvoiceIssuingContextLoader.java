package com.red_escuela.backend.billing.invoice.service;

import com.red_escuela.backend.billing.invoice.domain.StudentSnapshot;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingContext;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingFacts;
import com.red_escuela.backend.billing.invoice.domain.issuing.InvoiceIssuingRequest;
import com.red_escuela.backend.billing.invoice.operation.InvoiceIssuingContextLoader;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.billing.configuration.service.BillingConfigurationReader;
import com.red_escuela.backend.billing.pricing.domain.PriceVersionResolution;
import com.red_escuela.backend.billing.pricing.exception.NoEffectivePriceException;
import com.red_escuela.backend.billing.pricing.service.PriceReader;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.InvoiceIssuingReason;
import com.red_escuela.backend.billing.repository.ProgramYearBillingTemplateRepository;
import com.red_escuela.backend.shared.pricing.OfferingReference;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Stream;

@Component
public class EnrollmentBackedInvoiceIssuingContextLoader implements InvoiceIssuingContextLoader {
    private final BillingConfigurationReader configurationReader;
    private final JdbcTemplate jdbcTemplate;
    private final PriceReader priceReader;
    private final ProgramYearBillingTemplateRepository templateRepository;
    private final InvoiceRepository invoiceRepository;
    private final Clock clock;
    private final StudentSnapshotFinder snapshotFinder;

    public EnrollmentBackedInvoiceIssuingContextLoader(JdbcTemplate jdbcTemplate, PriceReader priceReader,
                                                       ProgramYearBillingTemplateRepository templateRepository, InvoiceRepository invoiceRepository, BillingConfigurationReader configurationReader, Clock clock,
                                                       StudentSnapshotFinder snapshotFinder) {
        this.configurationReader = configurationReader;
        this.jdbcTemplate = jdbcTemplate;
        this.priceReader = priceReader;
        this.templateRepository = templateRepository;
        this.invoiceRepository = invoiceRepository;
        this.clock = clock;
        this.snapshotFinder = snapshotFinder;
    }

    @Override
    public InvoiceIssuingContext loadContextLockingRecipient(InvoiceIssuingRequest request) {
        return loadContext(request, LocalDate.now(clock), true);
    }

    @Override
    public InvoiceIssuingContext loadContextWithoutLocks(InvoiceIssuingRequest request, LocalDate issueDate) {
        return loadContext(request, issueDate, false);
    }

    private InvoiceIssuingContext loadContext(InvoiceIssuingRequest request, LocalDate issueDate, boolean locking) {
        boolean enrollmentMatches = checkEnrollmentBelongsToRecipient(request, locking);
        Currency offeringCurrency = Currency.valueOf(request.belongsToProgram()
                ? jdbcTemplate.queryForObject("select currency from program where id = ?", String.class, request.programId())
                : jdbcTemplate.queryForObject("select currency from course where id = ?", String.class, request.courseId()));
        Optional<PriceVersionResolution> resolution = request.isAdHocCharge() ? Optional.empty() : findPriceVersion(request);
        NonNegativeMoney chargeAmount = request.isAdHocCharge()
                ? request.explicitAmount()
                : resolution.orElseThrow(() -> new NoEffectivePriceException(request.feeType(), request.pricingDate())).finalAmount();
        InvoiceIssuingFacts facts = new InvoiceIssuingFacts(issueDate, offeringCurrency, chargeAmount,
                resolution.map(PriceVersionResolution::priceVersionId).orElse(null), findExistingInvoiceId(request), isTemplateReadable(request, locking) ? enrollmentFeeCountOf(request) : null,
                snapshotFinder.findSnapshotOfStudent(request.studentId()), enrollmentMatches, resolution.map(PriceVersionResolution::marketingDiscountAmount).orElse(null));
        return new InvoiceIssuingContext(request, facts);
    }

    private Long findExistingInvoiceId(InvoiceIssuingRequest request) {
        return Stream.concat(request.findChargeKey().stream(), request.findEquivalentAdmissionChargeKeys().stream())
                .map(key -> invoiceRepository.findLiveInvoiceIdByChargeKey(key.value()))
                .flatMap(Optional::stream)
                .findFirst()
                .orElse(null);
    }

    private boolean checkEnrollmentBelongsToRecipient(InvoiceIssuingRequest request, boolean locking) {
        String lockClause = locking ? " for update" : "";
        if (request.programEnrollmentId() != null) {
            return belongsToRecipient(request, "select student_id, program_id from program_enrollment where id = ?" + lockClause, request.programEnrollmentId(), request.programId());
        }
        if (request.courseEnrollmentId() != null) {
            return belongsToRecipient(request, "select student_id, course_id from course_enrollment where id = ?" + lockClause, request.courseEnrollmentId(), request.courseId());
        }
        return true;
    }

    private boolean belongsToRecipient(InvoiceIssuingRequest request, String lockQuery, Long enrollmentId, Long offeringId) {
        return jdbcTemplate.query(lockQuery, (row, index) -> request.studentId().equals(row.getLong(1)) && offeringId.equals(row.getLong(2)), enrollmentId)
                .stream().findFirst().orElse(false);
    }

    private Optional<PriceVersionResolution> findPriceVersion(InvoiceIssuingRequest request) {
        if (request.issuingReason() == InvoiceIssuingReason.ENROLLMENT_FEE_ADVANCE) {
            return findAdvancePriceVersion(request);
        }
        if (request.belongsToProgram()) {
            return priceReader.findPriceVersionEffectiveOn(OfferingReference.ofProgram(request.programId()), request.feeType(), request.pricingDate());
        }
        Optional<PriceVersionResolution> agreed = findAgreedCoursePriceVersion(request);
        if (agreed.isPresent()) {
            return agreed;
        }
        return priceReader.findCoursePriceVersionFrozenAtStart(request.courseId(), request.academicOfferingCycleId(), request.feeType(),
                request.courseStartDate(), request.pricingDate());
    }

    private Optional<PriceVersionResolution> findAgreedCoursePriceVersion(InvoiceIssuingRequest request) {
        if (request.courseEnrollmentId() == null || request.feeType() != FeeType.MONTHLY_INSTALLMENT) {
            return Optional.empty();
        }
        return jdbcTemplate.query("select agreed_price_version_id from course_enrollment where id = ?",
                        (row, index) -> row.getObject(1, Long.class), request.courseEnrollmentId())
                .stream().filter(Objects::nonNull).findFirst()
                .map(priceReader::requirePriceVersionById);
    }

    private Optional<PriceVersionResolution> findAdvancePriceVersion(InvoiceIssuingRequest request) {
        return templateRepository.findById(request.templateId()).flatMap(template -> Optional.ofNullable(template.termYear()))
                .flatMap(lectiveYear -> priceReader.findAdvanceEnrollmentFeePriceVersion(request.programId(), lectiveYear));
    }

    private boolean isTemplateReadable(InvoiceIssuingRequest request, boolean locking) {
        return request.templateId() != null && templateExists(request.templateId(), locking);
    }

    private Integer enrollmentFeeCountOf(InvoiceIssuingRequest request) {
        return configurationReader.requireYearTermsEffectiveOn(templateRepository.findProgramIdById(request.templateId()), templateRepository.findTermIdById(request.templateId()),
                request.pricingDate()).enrollmentFeeCount();
    }

    private boolean templateExists(Long templateId, boolean locking) {
        return locking ? templateRepository.lockForShare(templateId).isPresent() : templateRepository.existsById(templateId);
    }
}

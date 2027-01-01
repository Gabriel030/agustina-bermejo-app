package com.red_escuela.backend.billing.pricing.service;

import com.red_escuela.backend.billing.pricing.domain.PriceVersion;
import com.red_escuela.backend.shared.pricing.OfferingPriceApprovalReader;
import com.red_escuela.backend.shared.pricing.UnsettledOfferingPrice;
import com.red_escuela.backend.shared.pricing.UnsettledPriceStatus;
import com.red_escuela.backend.billing.configuration.service.BillingActorResolver;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.operation.BillingOperationPipeline;
import com.red_escuela.backend.billing.pricing.domain.Price;
import com.red_escuela.backend.billing.pricing.exception.PriceChangedConcurrentlyException;
import com.red_escuela.backend.billing.pricing.policy.ChangePriceCommand;
import com.red_escuela.backend.billing.pricing.policy.PriceVersionDraft;
import com.red_escuela.backend.billing.pricing.repository.PriceRepository;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import com.red_escuela.backend.shared.module.BillingMode;
import com.red_escuela.backend.shared.module.CurrentBillingModePort;
import com.red_escuela.backend.shared.pricing.OfferingFee;
import com.red_escuela.backend.shared.pricing.OfferingPriceCatalog;
import com.red_escuela.backend.shared.pricing.OfferingReference;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

@Service
public class OfferingPriceCatalogService implements OfferingPriceCatalog, OfferingPriceApprovalReader {
    private static final String PRICE_UNIQUE_INDEX_PREFIX = "uk_price_";

    private final PriceRepository priceRepository;
    private final PriceVersionPolicyEvaluator policyEvaluator;
    private final BillingOperationPipeline pipeline;
    private final ChangePriceOperation changePriceOperation;
    private final BillingActorResolver actorResolver;
    private final CurrentBillingModePort billingMode;
    private final Clock clock;

    public OfferingPriceCatalogService(PriceRepository priceRepository, PriceVersionPolicyEvaluator policyEvaluator, BillingOperationPipeline pipeline,
                                       ChangePriceOperation changePriceOperation, BillingActorResolver actorResolver,
                                       CurrentBillingModePort billingMode, Clock clock) {
        this.priceRepository = priceRepository;
        this.policyEvaluator = policyEvaluator;
        this.pipeline = pipeline;
        this.changePriceOperation = changePriceOperation;
        this.actorResolver = actorResolver;
        this.billingMode = billingMode;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void registerInitialOfferingPrice(OfferingReference offering, OfferingFee fee, Money amount, LocalDate requestedStart, Long actorPersonId) {
        Price price = findOrCreatePrice(offering, FeeType.valueOf(fee.name()), amount);
        if (publishesWithoutApproval()) {
            publishPriceVersion(price, amount, actorPersonId, initialReason(fee), true);
            return;
        }
        requestApproval(price, amount, Optional.ofNullable(requestedStart).orElseGet(() -> LocalDate.now(clock)), actorPersonId, initialReason(fee));
    }

    @Override
    @Transactional
    public void registerHistoricalOfferingPrice(OfferingReference offering, OfferingFee fee, Money amount, Long actorPersonId) {
        Price price = findOrCreatePrice(offering, FeeType.valueOf(fee.name()), amount);
        publishPriceVersion(price, amount, actorPersonId, initialReason(fee), true);
    }

    @Override
    @Transactional
    public void adjustOfferingPrice(OfferingReference offering, OfferingFee fee, Money amount, LocalDate requestedStart, Long actorPersonId) {
        Price price = findOrCreatePrice(offering, FeeType.valueOf(fee.name()), amount);
        if (!publishesWithoutApproval() && price.findVersionEffectiveOn(LocalDate.now(clock)).isEmpty()) {
            requestApproval(price, amount, Optional.ofNullable(requestedStart).orElseGet(() -> LocalDate.now(clock)), actorPersonId, adjustmentReason(fee));
            return;
        }
        publishPriceVersion(price, amount, actorPersonId, adjustmentReason(fee), false);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean requiresApproval() {
        return !publishesWithoutApproval();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UnsettledOfferingPrice> findUnsettledPrice(OfferingReference offering, OfferingFee fee) {
        LocalDate today = LocalDate.now(clock);
        return findPrice(offering, FeeType.valueOf(fee.name()))
                .filter(price -> price.findVersionEffectiveOn(today).isEmpty())
                .flatMap(price -> price.findOpenProposal()
                        .or(() -> price.findNextScheduledVersionAfter(today))
                        .or(price::findLatestProposalOutcome))
                .flatMap(OfferingPriceCatalogService::unsettled);
    }

    private static Optional<UnsettledOfferingPrice> unsettled(PriceVersion version) {
        return Optional.ofNullable(switch (version.getStatus()) {
            case PROPOSED -> UnsettledPriceStatus.PENDING_APPROVAL;
            case SCHEDULED -> UnsettledPriceStatus.SCHEDULED;
            case REJECTED -> UnsettledPriceStatus.REJECTED;
            case EXPIRED -> UnsettledPriceStatus.EXPIRED;
            default -> null;
        }).map(status -> new UnsettledOfferingPrice(status, version.getBaseAmount().value(), version.getEffectiveFrom(),
                status == UnsettledPriceStatus.REJECTED ? version.getDecisionReason() : null));
    }

    private Optional<Price> findPrice(OfferingReference offering, FeeType feeType) {
        return offering.belongsToProgram()
                ? priceRepository.findByProgramIdAndFeeType(offering.programId(), feeType)
                : priceRepository.findByCourseIdAndFeeTypeAndAcademicOfferingCycleIdIsNull(offering.courseId(), feeType);
    }

    private boolean publishesWithoutApproval() {
        return billingMode.currentMode() != BillingMode.FULL || actorResolver.currentActorAppliesPricingAndConfigurationWithoutApproval();
    }

    private void requestApproval(Price price, Money amount, LocalDate effectiveFrom, Long actorPersonId, String changeReason) {
        Price saved = priceRepository.saveAndFlush(price);
        pipeline.runOperation(changePriceOperation, new ChangePriceCommand(saved.getId(), NonNegativeMoney.of(amount), null, effectiveFrom,
                changeReason, actorPersonId, false));
    }

    private void publishPriceVersion(Price price, Money amount, Long actorPersonId, String changeReason, boolean initialVersion) {
        policyEvaluator.requireValidPriceVersion(PriceVersionDraft.withoutDiscount(price.getCurrency(), amount).forFeeType(price.getFeeType()));
        try {
            price.retireEffectiveVersions(actorPersonId, Instant.now(clock));
            priceRepository.saveAndFlush(price);
            price.publishPriceVersion(NonNegativeMoney.of(amount), null, LocalDate.now(clock), changeReason, actorPersonId, initialVersion,
                    LocalDate.now(clock), Instant.now(clock));
            priceRepository.saveAndFlush(price);
        } catch (DataIntegrityViolationException | ObjectOptimisticLockingFailureException exception) {
            if (isConcurrentPriceWrite(exception)) {
                throw new PriceChangedConcurrentlyException(price.getFeeType(), exception);
            }
            throw exception;
        }
    }

    static boolean isConcurrentPriceWrite(RuntimeException exception) {
        if (exception instanceof ObjectOptimisticLockingFailureException) {
            return true;
        }
        Throwable cause = exception;
        while (cause != null) {
            if (cause.getMessage() != null && cause.getMessage().contains(PRICE_UNIQUE_INDEX_PREFIX)) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    private Price findOrCreatePrice(OfferingReference offering, FeeType feeType, Money amount) {
        return findPrice(offering, feeType)
                .orElseGet(() -> offering.belongsToProgram()
                        ? Price.forProgram(offering.programId(), feeType, amount.currency(), descriptionOf(feeType))
                        : Price.forCourse(offering.courseId(), feeType, amount.currency(), descriptionOf(feeType)));
    }

    private static String descriptionOf(FeeType feeType) {
        return feeType == FeeType.ENROLLMENT_FEE ? "Matrícula" : "Cuota mensual";
    }

    private static String initialReason(OfferingFee fee) {
        return fee == OfferingFee.ENROLLMENT_FEE ? "Matrícula inicial" : "Precio inicial";
    }

    private static String adjustmentReason(OfferingFee fee) {
        return fee == OfferingFee.ENROLLMENT_FEE ? "Ajuste de matrícula" : "Ajuste de precio";
    }
}

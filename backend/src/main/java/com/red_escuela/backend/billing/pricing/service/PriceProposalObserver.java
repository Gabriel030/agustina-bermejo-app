package com.red_escuela.backend.billing.pricing.service;

import com.red_escuela.backend.billing.events.PriceChangeDecidedEvent;
import com.red_escuela.backend.billing.operation.AuthorizationRequestObserver;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import com.red_escuela.backend.billing.pricing.domain.Price;
import com.red_escuela.backend.billing.pricing.domain.PriceVersion;
import com.red_escuela.backend.billing.pricing.policy.ChangePriceCommand;
import com.red_escuela.backend.billing.pricing.policy.PriceProposalSlot;
import com.red_escuela.backend.billing.pricing.policy.PriceRejectionCheck;
import com.red_escuela.backend.billing.pricing.repository.PriceVersionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import com.red_escuela.backend.academicstructure.api.CourseCatalogFinder;
import com.red_escuela.backend.academicstructure.api.CourseEditionPricingView;
import com.red_escuela.backend.billing.pricing.policy.ChangeCourseEditionPricesCommand;

@Component
public class PriceProposalObserver implements AuthorizationRequestObserver {
    private static final Logger log = LoggerFactory.getLogger(PriceProposalObserver.class);
    private static final String REJECTED_ON_APPROVAL = "Rechazada al aprobar: ";

    private final PriceVersionRepository versionRepository;
    private final PriceLocker priceLocker;
    private final PriceVersionPolicyEvaluator policyEvaluator;
    private final ApplicationEventPublisher eventPublisher;
    private final CourseEditionPriceOpener priceOpener;
    private final CourseCatalogFinder courseCatalogFinder;
    private final Clock clock;

    public PriceProposalObserver(PriceVersionRepository versionRepository, PriceLocker priceLocker, PriceVersionPolicyEvaluator policyEvaluator,
                                 ApplicationEventPublisher eventPublisher, CourseEditionPriceOpener priceOpener,
                                 CourseCatalogFinder courseCatalogFinder, Clock clock) {
        this.priceOpener = priceOpener;
        this.courseCatalogFinder = courseCatalogFinder;
        this.versionRepository = versionRepository;
        this.priceLocker = priceLocker;
        this.policyEvaluator = policyEvaluator;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Override
    public void afterOpened(Long requestId, BillingOperationType type, Object context) {
        if (type == BillingOperationType.CHANGE_COURSE_EDITION_PRICES) {
            proposeCourseEditionPrices(requestId, (ChangeCourseEditionPricesCommand) context);
        }
        if (type != BillingOperationType.CHANGE_PRICE) {
            return;
        }
        ChangePriceCommand command = (ChangePriceCommand) context;
        Price price = priceLocker.lockForUpdate(command.priceId());
        policyEvaluator.requireNoOpenProposal(new PriceProposalSlot(price.getId(), price.findOpenProposal().isPresent()));
        PriceVersion proposal = price.proposePriceVersion(command.baseAmount(), command.marketingDiscount(), command.effectiveFrom(), command.changeReason(),
                command.requestedByPersonId(), requestId, price.getVersions().isEmpty(), LocalDate.now(clock), Instant.now(clock), command.appliesToLectiveYear());
        versionRepository.saveAndFlush(proposal);
        log.info("Price proposal PROPOSED: price={}, feeType={}, version={}, effectiveFrom={}, authorizationRequestId={}", price.getId(), price.getFeeType(),
                proposal.getId(), proposal.getEffectiveFrom(), requestId);
    }

    @Override
    public void afterRejected(Long requestId, BillingOperationType type, Long deciderId, String reason) {
        List<PriceVersion> proposals = findOpenProposals(requestId, type);
        if (!proposals.isEmpty()) {
            policyEvaluator.requireRejectionReason(new PriceRejectionCheck(reason));
            rejectAll(proposals, deciderId, reason);
        }
    }

    @Override
    public void afterResumeRejected(Long requestId, BillingOperationType type, Long deciderId, String reason) {
        rejectAll(findOpenProposals(requestId, type), deciderId, REJECTED_ON_APPROVAL + reason);
    }

    @Override
    public void afterWithdrawn(Long requestId, BillingOperationType type, Long requesterId) {
        findOpenProposals(requestId, type).forEach(version -> {
            Price price = priceLocker.lockForUpdate(version.getPrice().getId());
            price.withdrawProposedVersion(version, requesterId, Instant.now(clock));
            versionRepository.save(version);
            log.info("Price proposal WITHDRAWN: price={}, version={}", price.getId(), version.getId());
        });
    }

    @Override
    public void afterExpired(Long requestId, BillingOperationType type) {
        findOpenProposals(requestId, type).forEach(version -> {
            Price price = priceLocker.lockForUpdate(version.getPrice().getId());
            price.expireProposedVersion(version, Instant.now(clock));
            versionRepository.save(version);
            log.warn("Price proposal EXPIRED without decision: price={}, version={}, effectiveFrom={}", price.getId(), version.getId(), version.getEffectiveFrom());
        });
    }

    private void proposeCourseEditionPrices(Long requestId, ChangeCourseEditionPricesCommand command) {
        Map<Long, String> courseNames = courseCatalogFinder.findEditionsForPricing(command.courseId()).stream()
                .collect(Collectors.toMap(CourseEditionPricingView::editionId, CourseEditionPricingView::courseName));
        command.items().forEach(item -> {
            Price price = priceOpener.lockOrOpenEditionPrice(command.courseId(), item.editionId(), courseNames.get(item.editionId()));
            policyEvaluator.requireNoOpenProposal(new PriceProposalSlot(price.getId(), price.findOpenProposal().isPresent()));
            PriceVersion proposal = price.proposePriceVersion(item.newAmount(), null, command.effectiveFrom(), command.changeReason(),
                    command.requestedByPersonId(), requestId, price.getVersions().isEmpty(), LocalDate.now(clock), Instant.now(clock));
            versionRepository.saveAndFlush(proposal);
        });
    }

    private void rejectAll(List<PriceVersion> proposals, Long deciderId, String reason) {
        proposals.forEach(version -> reject(version, deciderId, reason));
        if (!proposals.isEmpty()) {
            PriceVersion first = proposals.getFirst();
            eventPublisher.publishEvent(PriceChangeDecidedEvent.rejectedFor(first.getId(), first.getPrice().getId(), first.getPrice().getDescription(),
                    first.getEffectiveFrom(), first.getProposedById(), reason));
        }
    }

    private void reject(PriceVersion version, Long deciderId, String reason) {
        Price price = priceLocker.lockForUpdate(version.getPrice().getId());
        price.rejectProposedVersion(version, deciderId, reason, Instant.now(clock));
        versionRepository.save(version);
        log.info("Price proposal REJECTED: price={}, version={}", price.getId(), version.getId());
    }

    private List<PriceVersion> findOpenProposals(Long requestId, BillingOperationType type) {
        if (type != BillingOperationType.CHANGE_PRICE && type != BillingOperationType.CHANGE_COURSE_EDITION_PRICES) {
            return List.of();
        }
        return versionRepository.findByAuthorizationRequestIdOrderByIdAsc(requestId).stream().filter(PriceVersion::isOpenProposal).toList();
    }
}

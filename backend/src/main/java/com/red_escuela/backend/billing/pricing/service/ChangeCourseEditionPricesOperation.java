package com.red_escuela.backend.billing.pricing.service;

import com.red_escuela.backend.academicstructure.api.CourseCatalogFinder;
import com.red_escuela.backend.academicstructure.api.CourseEditionPricingView;
import com.red_escuela.backend.academicstructure.api.OfferingCurrencyFinder;
import com.red_escuela.backend.billing.events.PriceChangeDecidedEvent;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.operation.BillingOperation;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import com.red_escuela.backend.shared.event.DomainEvent;
import com.red_escuela.backend.billing.pricing.domain.Price;
import com.red_escuela.backend.billing.pricing.domain.PriceVersion;
import com.red_escuela.backend.billing.pricing.exception.CourseEditionPriceNotChangeableException;
import com.red_escuela.backend.billing.pricing.exception.PriceChangedConcurrentlyException;
import com.red_escuela.backend.billing.pricing.exception.ProposalNoLongerOpenException;
import com.red_escuela.backend.billing.pricing.policy.ChangeCourseEditionPricesCommand;
import com.red_escuela.backend.billing.pricing.policy.CourseEditionPriceItem;
import com.red_escuela.backend.billing.pricing.policy.PriceChangeCheck;
import com.red_escuela.backend.billing.pricing.policy.PriceProposalSlot;
import com.red_escuela.backend.billing.pricing.policy.PriceVersionDraft;
import com.red_escuela.backend.billing.pricing.repository.PriceRepository;
import com.red_escuela.backend.billing.configuration.service.BillingActorResolver;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Component;

@Component
public class ChangeCourseEditionPricesOperation implements BillingOperation<ChangeCourseEditionPricesCommand, List<PriceVersion>> {

    private final PriceRepository priceRepository;
    private final PriceVersionPolicyEvaluator policyEvaluator;
    private final CourseEditionPriceOpener priceOpener;
    private final CourseCatalogFinder courseCatalogFinder;
    private final OfferingCurrencyFinder currencyFinder;
    private final BillingActorResolver actorResolver;
    private final Clock clock;

    public ChangeCourseEditionPricesOperation(PriceRepository priceRepository, PriceVersionPolicyEvaluator policyEvaluator,
                                              CourseEditionPriceOpener priceOpener, CourseCatalogFinder courseCatalogFinder,
                                              OfferingCurrencyFinder currencyFinder, BillingActorResolver actorResolver, Clock clock) {
        this.priceRepository = priceRepository;
        this.policyEvaluator = policyEvaluator;
        this.priceOpener = priceOpener;
        this.courseCatalogFinder = courseCatalogFinder;
        this.currencyFinder = currencyFinder;
        this.actorResolver = actorResolver;
        this.clock = clock;
    }

    @Override
    public BillingOperationType type() {
        return BillingOperationType.CHANGE_COURSE_EDITION_PRICES;
    }

    @Override
    public Class<ChangeCourseEditionPricesCommand> contextType() {
        return ChangeCourseEditionPricesCommand.class;
    }

    @Override
    public List<String> validationMoments() {
        return List.of("PRICE_CHANGE", "PRICE_VERSION", "PRICE_PROPOSAL", "PRICE_PROPOSAL_REJECTION");
    }

    @Override
    public List<Class<? extends DomainEvent>> publishedEventTypes() {
        return List.of(PriceChangeDecidedEvent.class);
    }

    @Override
    public void requireValidContext(ChangeCourseEditionPricesCommand command) {
        LocalDate today = LocalDate.now(clock);
        if (command.items().isEmpty()) {
            throw new CourseEditionPriceNotChangeableException("Elegí al menos una comisión.");
        }
        policyEvaluator.requireValidPriceChange(new PriceChangeCheck(today, today, command.changeReason()));
        Map<Long, CourseEditionPricingView> editions = editionsById(command.courseId());
        command.items().forEach(item -> {
            requireNotStarted(editions.get(item.editionId()), today);
            policyEvaluator.requireValidPriceVersion(PriceVersionDraft.withoutDiscount(currencyFinder.requireCourseCurrency(command.courseId()),
                    item.newAmount().value()).forFeeType(FeeType.MONTHLY_INSTALLMENT));
        });
    }

    @Override
    public List<PriceVersion> processOperation(ChangeCourseEditionPricesCommand command) {
        Map<Long, CourseEditionPricingView> editions = editionsById(command.courseId());
        try {
            return command.items().stream()
                    .map(item -> {
                        Price price = priceOpener.lockOrOpenEditionPrice(command.courseId(), item.editionId(), editions.get(item.editionId()).courseName());
                        return command.requestedByDirector() ? publishEditionPrice(price, command, item) : approveEditionProposal(price, command);
                    })
                    .toList();
        } catch (DataIntegrityViolationException | ObjectOptimisticLockingFailureException exception) {
            if (OfferingPriceCatalogService.isConcurrentPriceWrite(exception)) {
                throw new PriceChangedConcurrentlyException(FeeType.MONTHLY_INSTALLMENT, exception);
            }
            throw exception;
        }
    }

    @Override
    public List<? extends DomainEvent> domainEventsOf(ChangeCourseEditionPricesCommand command, List<PriceVersion> versions) {
        if (command.requestedByDirector()) {
            return List.of();
        }
        PriceVersion first = versions.getFirst();
        String description = versions.size() == 1 ? first.getPrice().getDescription()
                : first.getPrice().getDescription() + " y " + (versions.size() - 1) + " comisiones más";
        return List.of(PriceChangeDecidedEvent.approvedFor(first.getId(), first.getPrice().getId(), description, first.getEffectiveFrom(),
                first.getProposedById()));
    }

    private Map<Long, CourseEditionPricingView> editionsById(Long courseId) {
        return courseCatalogFinder.findEditionsForPricing(courseId).stream()
                .collect(Collectors.toMap(CourseEditionPricingView::editionId, edition -> edition));
    }

    private static void requireNotStarted(CourseEditionPricingView edition, LocalDate today) {
        if (edition == null) {
            throw new CourseEditionPriceNotChangeableException("Una de las comisiones elegidas no es de este curso.");
        }
        if (edition.hasStartedBy(today)) {
            throw new CourseEditionPriceNotChangeableException("La comisión " + edition.editionId() + " ya empezó y conserva su precio.");
        }
    }

    private PriceVersion publishEditionPrice(Price price, ChangeCourseEditionPricesCommand command, CourseEditionPriceItem item) {
        LocalDate today = LocalDate.now(clock);
        Instant now = Instant.now(clock);
        policyEvaluator.requireNoOpenProposal(new PriceProposalSlot(price.getId(), price.findOpenProposal().isPresent()));
        price.makeRoomForVersionStartingOn(today, today, command.requestedByPersonId(), now);
        priceRepository.flush();
        PriceVersion version = price.publishPriceVersion(item.newAmount(), null, today, command.changeReason(), command.requestedByPersonId(),
                price.getVersions().isEmpty(), today, now);
        priceRepository.flush();
        return version;
    }

    private PriceVersion approveEditionProposal(Price price, ChangeCourseEditionPricesCommand command) {
        LocalDate today = LocalDate.now(clock);
        Instant now = Instant.now(clock);
        PriceVersion proposal = price.findOpenProposalOfRequest(command.authorizationRequestId())
                .orElseThrow(() -> new ProposalNoLongerOpenException(command.authorizationRequestId()));
        Long deciderId = actorResolver.currentPersonId();
        price.makeRoomForVersionStartingOn(proposal.getEffectiveFrom(), today, deciderId, now);
        priceRepository.flush();
        price.approveProposedVersion(proposal, deciderId, null, today, now);
        priceRepository.flush();
        return proposal;
    }
}

package com.red_escuela.backend.billing.pricing.usecase;

import com.red_escuela.backend.billing.operation.BillingOperationOutcome;
import com.red_escuela.backend.billing.operation.BillingOperationPipeline;
import com.red_escuela.backend.billing.pricing.domain.CourseEditionPriceAdjustment;
import com.red_escuela.backend.billing.pricing.domain.CourseEditionPriceBlock;
import com.red_escuela.backend.billing.pricing.domain.CourseEditionPriceQuote;
import com.red_escuela.backend.billing.pricing.domain.PriceVersion;
import com.red_escuela.backend.billing.pricing.exception.CourseEditionPriceNotChangeableException;
import com.red_escuela.backend.billing.pricing.policy.ChangeCourseEditionPricesCommand;
import com.red_escuela.backend.billing.pricing.policy.CourseEditionPriceItem;
import com.red_escuela.backend.billing.configuration.service.BillingActorResolver;
import com.red_escuela.backend.billing.pricing.service.ChangeCourseEditionPricesOperation;
import com.red_escuela.backend.billing.pricing.service.CourseEditionPriceQuoter;
import com.red_escuela.backend.shared.UseCase;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@UseCase
public class ChangeCourseEditionPricesService implements ChangeCourseEditionPricesUseCase {

    private final BillingOperationPipeline pipeline;
    private final ChangeCourseEditionPricesOperation operation;
    private final CourseEditionPriceQuoter quoter;
    private final BillingActorResolver actorResolver;
    private final Clock clock;

    public ChangeCourseEditionPricesService(BillingOperationPipeline pipeline, ChangeCourseEditionPricesOperation operation,
                                            CourseEditionPriceQuoter quoter, BillingActorResolver actorResolver, Clock clock) {
        this.pipeline = pipeline;
        this.operation = operation;
        this.quoter = quoter;
        this.actorResolver = actorResolver;
        this.clock = clock;
    }

    @Override
    public List<CourseEditionPriceQuote> previewCourseEditionPrices(Long courseId, CourseEditionPriceAdjustment adjustment) {
        return quoter.quoteCourseEditionPrices(courseId, adjustment);
    }

    @Override
    public BillingOperationOutcome<List<PriceVersion>> changeCourseEditionPrices(Long courseId, List<Long> editionIds,
                                                                                 CourseEditionPriceAdjustment adjustment, String changeReason) {
        Map<Long, CourseEditionPriceQuote> quotes = quoter.quoteCourseEditionPrices(courseId, adjustment).stream()
                .collect(Collectors.toMap(CourseEditionPriceQuote::editionId, quote -> quote));
        List<CourseEditionPriceQuote> chosen = editionIds.stream().distinct().sorted().map(id -> requireChangeable(id, quotes.get(id))).toList();
        LocalDate decisionDeadline = chosen.stream().map(CourseEditionPriceQuote::startDate).filter(Objects::nonNull)
                .min(Comparator.naturalOrder()).orElse(null);
        List<CourseEditionPriceItem> items = chosen.stream()
                .map(quote -> new CourseEditionPriceItem(quote.editionId(), quote.currentAmount(), quote.newAmount()))
                .toList();
        return pipeline.runOperation(operation, new ChangeCourseEditionPricesCommand(courseId, items, changeReason, LocalDate.now(clock),
                decisionDeadline, actorResolver.currentPersonId(), actorResolver.currentActorAppliesPricingAndConfigurationWithoutApproval(), null));
    }

    private static CourseEditionPriceQuote requireChangeable(Long editionId, CourseEditionPriceQuote quote) {
        if (quote == null) {
            throw new CourseEditionPriceNotChangeableException("La comisión " + editionId + " no es de este curso.");
        }
        CourseEditionPriceBlock block = quote.blockedBy();
        if (block == null) {
            return quote;
        }
        throw new CourseEditionPriceNotChangeableException(switch (block) {
            case STARTED -> "La comisión " + editionId + " ya empezó y conserva su precio.";
            case PENDING_APPROVAL -> "La comisión " + editionId + " ya tiene un cambio de precio pendiente de aprobación.";
            case NO_CURRENT_PRICE -> "La comisión " + editionId + " no tiene precio vigente: usá un valor fijo.";
        });
    }
}

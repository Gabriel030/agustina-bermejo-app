package com.red_escuela.backend.billing.annualupfront.service;

import com.red_escuela.backend.billing.annualupfront.exception.NotAnAnnualUpfrontDefinitionException;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinition;
import com.red_escuela.backend.billing.discount.domain.DiscountDefinitionType;
import com.red_escuela.backend.billing.discount.service.DiscountDefinitionOperationRunner;
import com.red_escuela.backend.billing.operation.AuthorizationPendingException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnnualUpfrontDefinitionReplacer {
    private final DiscountDefinitionOperationRunner operationRunner;
    private final AnnualUpfrontTermsPublisher termsPublisher;

    public AnnualUpfrontDefinitionReplacer(DiscountDefinitionOperationRunner operationRunner,
                                           AnnualUpfrontTermsPublisher termsPublisher) {
        this.operationRunner = operationRunner;
        this.termsPublisher = termsPublisher;
    }

    @Transactional
    public ReplacedAnnualUpfrontDefinition replace(ReplaceAnnualUpfrontDefinitionCommand command) {
        requireAnnualUpfront(command.replacement().discountType());
        DiscountDefinition closed = operationRunner.runClosure(command.definitionId(), command.closeReason())
                .resultOrThrowIfAwaitingAuthorization(AuthorizationPendingException::new);
        requireAnnualUpfront(closed.getDiscountType());
        DiscountDefinition created = operationRunner.runCreation(command.replacement())
                .resultOrThrowIfAwaitingAuthorization(AuthorizationPendingException::new);
        Integer publishedTermsVersion = publishTermsIfGiven(command.termsText());
        return new ReplacedAnnualUpfrontDefinition(closed, created, publishedTermsVersion);
    }

    private Integer publishTermsIfGiven(String termsText) {
        if (termsText == null) {
            return null;
        }
        return termsPublisher.publishNewTermsVersion(termsText).versionNumber();
    }

    private static void requireAnnualUpfront(DiscountDefinitionType type) {
        if (type != DiscountDefinitionType.ANNUAL_UPFRONT) {
            throw new NotAnAnnualUpfrontDefinitionException("El reemplazo atómico solo aplica a definiciones del pago anual, no a " + type);
        }
    }
}

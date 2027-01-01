package com.red_escuela.backend.billing.pricing.service;

import com.red_escuela.backend.billing.operation.AuthorizationRequestDescriber;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import com.red_escuela.backend.billing.pricing.policy.ChangeCourseEditionPricesCommand;
import com.red_escuela.backend.billing.pricing.policy.CourseEditionPriceItem;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription.ChangeRow;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription.DescriptionLine;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription.DetailBlock;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription.EffectLine;
import com.red_escuela.backend.billing.operation.AuthorizationRequestDescription.EffectTone;
import com.red_escuela.backend.billing.operation.MoneyText;
import com.red_escuela.backend.shared.domain.Money;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class ChangeCourseEditionPricesAuthorizationRequestDescriber implements AuthorizationRequestDescriber<ChangeCourseEditionPricesCommand> {

    @Override
    public BillingOperationType type() {
        return BillingOperationType.CHANGE_COURSE_EDITION_PRICES;
    }

    @Override
    public AuthorizationRequestDescription describe(ChangeCourseEditionPricesCommand command, Long authorizationRequestId) {
        String subject = command.items().size() + " comisiones";
        List<DescriptionLine> lines = List.of(new DescriptionLine("Comisiones", String.valueOf(command.items().size())),
                new DescriptionLine("Motivo del cambio", command.changeReason().strip()));
        List<EffectLine> effects = List.of(new EffectLine(EffectTone.WARNING,
                "Quien ya pidió la inscripción conserva su precio."));
        return new AuthorizationRequestDescription("Cambio de precio: " + subject, null, null, lines, effects,
                DetailBlock.change(command.items().stream().map(ChangeCourseEditionPricesAuthorizationRequestDescriber::rowOf).toList()));
    }

    private static ChangeRow rowOf(CourseEditionPriceItem item) {
        String label = "Comisión " + item.editionId();
        String proposed = MoneyText.of(item.newAmount().value());
        if (item.currentAmount() == null) {
            return new ChangeRow(label, "—", proposed, "Nuevo");
        }
        Money difference = item.newAmount().value().minus(item.currentAmount().value());
        String differenceText = difference.isZero() ? "Sin cambio"
                : difference.isNegative() ? "-" + MoneyText.of(Money.zero(difference.currency()).minus(difference)) : "+" + MoneyText.of(difference);
        return new ChangeRow(label, MoneyText.of(item.currentAmount().value()), proposed, differenceText);
    }
}

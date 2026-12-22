package com.red_escuela.backend.crm.offer.specialist;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetEntryType;
import com.red_escuela.backend.crm.budget.specialist.DiscountBudgetLedger;
import com.red_escuela.backend.crm.budget.specialist.RecordDiscountBudgetEntryCommand;
import com.red_escuela.backend.crm.offer.entity.DiscountOffer;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DiscountOfferReservation {

    private final DiscountBudgetLedger ledger;

    public DiscountOfferReservation(DiscountBudgetLedger ledger) {
        this.ledger = ledger;
    }

    @Transactional
    public void reserve(Long budgetId, DiscountOffer offer, boolean asException, String reason, Long actorPersonId) {
        ledger.record(new RecordDiscountBudgetEntryCommand(budgetId, DiscountBudgetEntryType.RESERVATION, offer.getEstimatedCost(),
                asException, reason, actorPersonId));
    }

    @Transactional
    public void release(DiscountOffer offer, String reason, Long actorPersonId) {
        if (offer.holdsReservation()) {
            ledger.record(new RecordDiscountBudgetEntryCommand(offer.getBudgetId(), DiscountBudgetEntryType.RELEASE,
                    offer.getEstimatedCost(), offer.isReservedAsException(), reason, actorPersonId));
        }
    }

    @Transactional
    public void consume(DiscountOffer offer, String reason, Long actorPersonId) {
        ledger.record(new RecordDiscountBudgetEntryCommand(offer.getBudgetId(), DiscountBudgetEntryType.CONSUMPTION,
                offer.getEstimatedCost(), offer.isReservedAsException(), reason, actorPersonId));
    }
}

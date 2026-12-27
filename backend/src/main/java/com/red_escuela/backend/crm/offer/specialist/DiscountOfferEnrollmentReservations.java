package com.red_escuela.backend.crm.offer.specialist;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetBalance;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetEntryType;
import com.red_escuela.backend.crm.budget.specialist.DiscountBudgetBalanceFinder;
import com.red_escuela.backend.crm.budget.specialist.DiscountBudgetLedger;
import com.red_escuela.backend.crm.budget.specialist.RecordDiscountBudgetEntryCommand;
import com.red_escuela.backend.crm.offer.entity.DiscountOffer;
import com.red_escuela.backend.crm.offer.entity.DiscountOfferEnrollmentReservation;
import com.red_escuela.backend.crm.offer.exception.DiscountOfferBudgetMissingException;
import com.red_escuela.backend.crm.offer.repository.DiscountOfferEnrollmentReservationRepository;
import com.red_escuela.backend.shared.domain.Money;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
public class DiscountOfferEnrollmentReservations {

    private final DiscountBudgetBalanceFinder balanceFinder;
    private final DiscountBudgetLedger ledger;
    private final DiscountOfferReservation offerReservation;
    private final DiscountOfferEnrollmentReservationRepository reservationRepository;
    private final Clock clock;

    public DiscountOfferEnrollmentReservations(DiscountBudgetBalanceFinder balanceFinder, DiscountBudgetLedger ledger,
                                               DiscountOfferReservation offerReservation,
                                               DiscountOfferEnrollmentReservationRepository reservationRepository, Clock clock) {
        this.balanceFinder = balanceFinder;
        this.ledger = ledger;
        this.offerReservation = offerReservation;
        this.reservationRepository = reservationRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public boolean canReserveForCurrentYear(DiscountOffer offer, Money yearCost) {
        Optional<DiscountBudgetBalance> balance = balanceFinder.findCurrent(offer.getBudgetLine());
        if (balance.isEmpty()) {
            return false;
        }
        if (offer.isReservedAsException()) {
            return true;
        }
        Money freedByOfferHold = offer.getBudgetId().equals(balance.get().budgetId()) ? offer.getEstimatedCost() : Money.zero(yearCost.currency());
        return !yearCost.isGreaterThan(balance.get().remaining().plus(freedByOfferHold));
    }

    @Transactional
    public void reserveForEnrollment(DiscountOffer offer, Long programEnrollmentId, Money yearCost, String reason, Long actorPersonId) {
        offerReservation.release(offer, reason, actorPersonId);
        DiscountBudgetBalance balance = balanceFinder.findCurrent(offer.getBudgetLine()).orElseThrow(DiscountOfferBudgetMissingException::new);
        boolean asException = offer.isReservedAsException() && !balance.covers(yearCost);
        String entryReason = asException ? offer.getDecisionReason() : reason;
        ledger.record(new RecordDiscountBudgetEntryCommand(balance.budgetId(), DiscountBudgetEntryType.RESERVATION, yearCost, asException,
                entryReason, actorPersonId));
        reservationRepository.save(DiscountOfferEnrollmentReservation.hold(offer.getId(), programEnrollmentId, balance.budgetId(), yearCost,
                asException, LocalDateTime.now(clock)));
    }

    @Transactional
    public int releaseAllOf(Long programEnrollmentId, String reason, Long actorPersonId) {
        List<DiscountOfferEnrollmentReservation> held = reservationRepository.findByProgramEnrollmentIdAndReleasedAtIsNullOrderById(programEnrollmentId);
        LocalDateTime now = LocalDateTime.now(clock);
        for (DiscountOfferEnrollmentReservation reservation : held) {
            ledger.record(new RecordDiscountBudgetEntryCommand(reservation.getBudgetId(), DiscountBudgetEntryType.RELEASE, reservation.getAmount(),
                    reservation.isException(), reason, actorPersonId));
            reservation.markReleased(now);
            reservationRepository.save(reservation);
        }
        return held.size();
    }
}

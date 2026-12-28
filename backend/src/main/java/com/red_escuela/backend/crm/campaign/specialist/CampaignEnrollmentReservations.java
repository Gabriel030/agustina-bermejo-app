package com.red_escuela.backend.crm.campaign.specialist;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetBalance;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetEntryType;
import com.red_escuela.backend.crm.budget.domain.DiscountBudgetLine;
import com.red_escuela.backend.crm.budget.specialist.DiscountBudgetBalanceFinder;
import com.red_escuela.backend.crm.budget.specialist.DiscountBudgetLedger;
import com.red_escuela.backend.crm.budget.specialist.RecordDiscountBudgetEntryCommand;
import com.red_escuela.backend.crm.campaign.entity.CampaignEnrollmentReservation;
import com.red_escuela.backend.crm.campaign.repository.CampaignEnrollmentReservationRepository;
import com.red_escuela.backend.shared.domain.Money;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Component
public class CampaignEnrollmentReservations {

    private final DiscountBudgetBalanceFinder balanceFinder;
    private final DiscountBudgetLedger ledger;
    private final CampaignEnrollmentReservationRepository reservationRepository;
    private final Clock clock;

    public CampaignEnrollmentReservations(DiscountBudgetBalanceFinder balanceFinder, DiscountBudgetLedger ledger,
                                          CampaignEnrollmentReservationRepository reservationRepository, Clock clock) {
        this.balanceFinder = balanceFinder;
        this.ledger = ledger;
        this.reservationRepository = reservationRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public boolean isHeld(Long campaignId, Long programEnrollmentId) {
        return reservationRepository.existsByCampaignIdAndProgramEnrollmentIdAndReleasedAtIsNull(campaignId, programEnrollmentId);
    }

    @Transactional
    public boolean reserve(Long campaignId, Long programEnrollmentId, Money yearCost, String reason, Long actorPersonId) {
        Optional<DiscountBudgetBalance> found = balanceFinder.findCurrent(DiscountBudgetLine.CAMPAIGNS);
        if (found.isEmpty()) {
            return false;
        }
        DiscountBudgetBalance balance = found.get();
        boolean sameCurrency = balance.remaining().currency() == yearCost.currency();
        if (!sameCurrency || !balance.covers(yearCost)) {
            return false;
        }
        ledger.record(new RecordDiscountBudgetEntryCommand(balance.budgetId(), DiscountBudgetEntryType.RESERVATION, yearCost, false, reason,
                actorPersonId));
        reservationRepository.save(CampaignEnrollmentReservation.hold(campaignId, programEnrollmentId, balance.budgetId(), yearCost,
                LocalDateTime.now(clock)));
        return true;
    }

    @Transactional
    public int releaseAllOf(Long programEnrollmentId, String reason, Long actorPersonId) {
        List<CampaignEnrollmentReservation> held = reservationRepository.findByProgramEnrollmentIdAndReleasedAtIsNullOrderById(programEnrollmentId);
        LocalDateTime now = LocalDateTime.now(clock);
        for (CampaignEnrollmentReservation reservation : held) {
            ledger.record(new RecordDiscountBudgetEntryCommand(reservation.getBudgetId(), DiscountBudgetEntryType.RELEASE, reservation.getAmount(),
                    false, reason, actorPersonId));
            reservation.markReleased(now);
            reservationRepository.save(reservation);
        }
        return held.size();
    }
}

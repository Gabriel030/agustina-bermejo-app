package com.red_escuela.backend.crm.offer.specialist;

import com.red_escuela.backend.crm.budget.domain.DiscountBudgetBalance;
import com.red_escuela.backend.crm.budget.specialist.DiscountBudgetBalanceFinder;
import com.red_escuela.backend.crm.offer.domain.DiscountOfferStatus;
import com.red_escuela.backend.crm.offer.entity.DiscountOffer;
import com.red_escuela.backend.crm.offer.exception.DiscountOfferBudgetMissingException;
import com.red_escuela.backend.crm.offer.exception.DiscountOfferNotFoundException;
import com.red_escuela.backend.crm.offer.exception.DiscountOfferNotRequestedException;
import com.red_escuela.backend.crm.offer.exception.DiscountOfferOverBudgetException;
import com.red_escuela.backend.crm.offer.exception.DiscountOfferReasonRequiredException;
import com.red_escuela.backend.crm.offer.exception.DiscountOfferSelfApprovalException;
import com.red_escuela.backend.crm.offer.exception.DiscountOfferStaleException;
import com.red_escuela.backend.crm.offer.repository.DiscountOfferRepository;
import com.red_escuela.backend.identity.specialist.CurrentPersonService;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

@Component
public class DiscountOfferDecider {

    private final DiscountOfferRepository offerRepository;
    private final DiscountBudgetBalanceFinder balanceFinder;
    private final DiscountOfferReservation reservation;
    private final DiscountOfferApprovalAuthority approvalAuthority;
    private final CurrentPersonService currentPersonService;
    private final AuditTrail auditTrail;
    private final Clock clock;
    private final int validityDays;

    public DiscountOfferDecider(DiscountOfferRepository offerRepository, DiscountBudgetBalanceFinder balanceFinder,
                                DiscountOfferReservation reservation, DiscountOfferApprovalAuthority approvalAuthority, CurrentPersonService currentPersonService, AuditTrail auditTrail,
                                Clock clock, @Value("${app.crm.discount-offer.validity-days:30}") int validityDays) {
        this.offerRepository = offerRepository;
        this.balanceFinder = balanceFinder;
        this.reservation = reservation;
        this.approvalAuthority = approvalAuthority;
        this.currentPersonService = currentPersonService;
        this.auditTrail = auditTrail;
        this.clock = clock;
        this.validityDays = validityDays;
    }

    @Transactional
    public void approve(Long offerId, long version) {
        DiscountOffer offer = lockDecidable(offerId, version);
        approvalAuthority.requireCanApprove(offer);
        Long actorId = currentPersonService.resolveCurrentPerson().getId();
        DiscountBudgetBalance balance = balanceFinder.findCurrent(offer.getBudgetLine()).orElseThrow(DiscountOfferBudgetMissingException::new);
        if (!balance.covers(offer.getEstimatedCost())) {
            throw new DiscountOfferOverBudgetException();
        }
        String before = offer.auditSnapshot();
        reservation.reserve(balance.budgetId(), offer, false, null, actorId);
        LocalDateTime now = LocalDateTime.now(clock);
        offer.approve(balance.budgetId(), false, null, actorId, now, now.plusDays(validityDays));
        offerRepository.saveAndFlush(offer);
        auditTrail.record(new AuditRecord(AuditAction.DISCOUNT_OFFER_APPROVED, AuditEntityType.DISCOUNT_OFFER, offerId, before,
                offer.auditSnapshot(), null));
    }

    @Transactional
    public void approveException(Long offerId, long version, String reason) {
        requireReason(reason);
        DiscountOffer offer = lockDecidable(offerId, version);
        Long actorId = currentPersonService.resolveCurrentPerson().getId();
        DiscountBudgetBalance balance = balanceFinder.findCurrent(offer.getBudgetLine()).orElseThrow(DiscountOfferBudgetMissingException::new);
        String before = offer.auditSnapshot();
        String trimmed = reason.trim();
        reservation.reserve(balance.budgetId(), offer, true, trimmed, actorId);
        LocalDateTime now = LocalDateTime.now(clock);
        offer.approve(balance.budgetId(), true, trimmed, actorId, now, now.plusDays(validityDays));
        offerRepository.saveAndFlush(offer);
        auditTrail.record(new AuditRecord(AuditAction.DISCOUNT_OFFER_EXCEPTION_APPROVED, AuditEntityType.DISCOUNT_OFFER, offerId, before,
                offer.auditSnapshot(), trimmed));
    }

    @Transactional
    public void reject(Long offerId, long version, String reason) {
        requireReason(reason);
        DiscountOffer offer = lockDecidable(offerId, version);
        String before = offer.auditSnapshot();
        offer.reject(reason.trim(), currentPersonService.resolveCurrentPerson().getId(), LocalDateTime.now(clock));
        offerRepository.saveAndFlush(offer);
        auditTrail.record(new AuditRecord(AuditAction.DISCOUNT_OFFER_REJECTED, AuditEntityType.DISCOUNT_OFFER, offerId, before,
                offer.auditSnapshot(), reason.trim()));
    }

    private DiscountOffer lockDecidable(Long offerId, long version) {
        DiscountOffer offer = offerRepository.findLockedById(offerId).orElseThrow(() -> new DiscountOfferNotFoundException(offerId));
        if (offer.getStatus() != DiscountOfferStatus.REQUESTED) {
            throw new DiscountOfferNotRequestedException();
        }
        if (!offer.hasVersion(version)) {
            throw new DiscountOfferStaleException(offerId);
        }
        if (offer.getRequestedByPersonId().equals(currentPersonService.resolveCurrentPerson().getId())) {
            throw new DiscountOfferSelfApprovalException();
        }
        return offer;
    }

    private static void requireReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new DiscountOfferReasonRequiredException();
        }
    }
}

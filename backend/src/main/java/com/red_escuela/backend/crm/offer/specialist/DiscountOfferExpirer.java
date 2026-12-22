package com.red_escuela.backend.crm.offer.specialist;

import com.red_escuela.backend.crm.offer.domain.DiscountOfferStatus;
import com.red_escuela.backend.crm.offer.entity.DiscountOffer;
import com.red_escuela.backend.crm.offer.repository.DiscountOfferRepository;
import com.red_escuela.backend.identity.api.SystemBillingPersonFinder;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class DiscountOfferExpirer {

    private static final String RELEASE_REASON = "La oferta venció sin inscripción";

    private final DiscountOfferRepository offerRepository;
    private final DiscountOfferReservation reservation;
    private final SystemBillingPersonFinder systemPersonFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public DiscountOfferExpirer(DiscountOfferRepository offerRepository, DiscountOfferReservation reservation,
                                SystemBillingPersonFinder systemPersonFinder, AuditTrail auditTrail, Clock clock) {
        this.offerRepository = offerRepository;
        this.reservation = reservation;
        this.systemPersonFinder = systemPersonFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<Long> dueIds() {
        return offerRepository.findDueIds(DiscountOfferStatus.APPROVED, LocalDateTime.now(clock));
    }

    @Transactional
    public boolean expire(Long offerId) {
        LocalDateTime now = LocalDateTime.now(clock);
        DiscountOffer offer = offerRepository.findLockedById(offerId).orElseThrow();
        if (offer.getStatus() != DiscountOfferStatus.APPROVED || offer.getExpiresAt() == null || offer.getExpiresAt().isAfter(now)) {
            return false;
        }
        String before = offer.auditSnapshot();
        reservation.release(offer, RELEASE_REASON, systemPersonFinder.systemBillingPersonId());
        offer.expire(now);
        offerRepository.saveAndFlush(offer);
        auditTrail.record(new AuditRecord(AuditAction.DISCOUNT_OFFER_EXPIRED, AuditEntityType.DISCOUNT_OFFER, offerId, before,
                offer.auditSnapshot(), null));
        return true;
    }
}

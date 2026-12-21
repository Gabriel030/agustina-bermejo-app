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

@Component
public class DiscountOfferCanceller {

    private static final String RELEASE_REASON = "El interesado fue marcado como perdido";

    private final DiscountOfferRepository offerRepository;
    private final DiscountOfferReservation reservation;
    private final SystemBillingPersonFinder systemPersonFinder;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public DiscountOfferCanceller(DiscountOfferRepository offerRepository, DiscountOfferReservation reservation,
                                  SystemBillingPersonFinder systemPersonFinder, AuditTrail auditTrail, Clock clock) {
        this.offerRepository = offerRepository;
        this.reservation = reservation;
        this.systemPersonFinder = systemPersonFinder;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public int cancelOpenOffersOf(Long studentId) {
        int cancelled = 0;
        for (Long offerId : offerRepository.findIdsByStudentAndStatuses(studentId, DiscountOfferStatus.OPEN)) {
            DiscountOffer offer = offerRepository.findLockedById(offerId).orElseThrow();
            if (!offer.getStatus().isOpen()) {
                continue;
            }
            String before = offer.auditSnapshot();
            reservation.release(offer, RELEASE_REASON, systemPersonFinder.systemBillingPersonId());
            offer.cancel(LocalDateTime.now(clock));
            offerRepository.saveAndFlush(offer);
            auditTrail.record(new AuditRecord(AuditAction.DISCOUNT_OFFER_CANCELLED, AuditEntityType.DISCOUNT_OFFER, offerId, before,
                    offer.auditSnapshot(), RELEASE_REASON));
            cancelled++;
        }
        return cancelled;
    }
}

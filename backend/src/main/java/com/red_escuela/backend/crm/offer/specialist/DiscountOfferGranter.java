package com.red_escuela.backend.crm.offer.specialist;

import com.red_escuela.backend.crm.offer.domain.DiscountOfferStatus;
import com.red_escuela.backend.crm.offer.entity.DiscountOffer;
import com.red_escuela.backend.crm.offer.repository.DiscountOfferRepository;
import com.red_escuela.backend.enrollment.api.AdmissionFollowUpTaskWriter;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.identity.api.SystemBillingPersonFinder;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.module.DiscountEnrollmentKind;
import com.red_escuela.backend.shared.module.DiscountGrantOutcome;
import com.red_escuela.backend.shared.module.DiscountGrantPort;
import com.red_escuela.backend.shared.module.DiscountGrantRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;

@Component
public class DiscountOfferGranter {

    private static final String GRANT_REASON = "Oferta de descuento aprobada, otorgada al inscribirse";
    private static final int MAX_TASK_DESCRIPTION = 300;
    private static final String CONSUMPTION_REASON = "Descuento otorgado al inscribirse";

    private final DiscountOfferRepository offerRepository;
    private final DiscountOfferReservation reservation;
    private final DiscountGrantPort grantPort;
    private final StudentFinder studentFinder;
    private final SystemBillingPersonFinder systemPersonFinder;
    private final AdmissionFollowUpTaskWriter taskWriter;
    private final AuditTrail auditTrail;
    private final Clock clock;

    public DiscountOfferGranter(DiscountOfferRepository offerRepository, DiscountOfferReservation reservation, DiscountGrantPort grantPort,
                                StudentFinder studentFinder, SystemBillingPersonFinder systemPersonFinder,
                                AdmissionFollowUpTaskWriter taskWriter, AuditTrail auditTrail, Clock clock) {
        this.offerRepository = offerRepository;
        this.reservation = reservation;
        this.grantPort = grantPort;
        this.studentFinder = studentFinder;
        this.systemPersonFinder = systemPersonFinder;
        this.taskWriter = taskWriter;
        this.auditTrail = auditTrail;
        this.clock = clock;
    }

    @Transactional
    public int grantApprovedOffersOf(Long studentPersonId, Long programId, Long programEnrollmentId) {
        Optional<Long> studentId = studentFinder.findIdByPersonId(studentPersonId);
        if (studentId.isEmpty()) {
            return 0;
        }
        int handled = 0;
        for (Long offerId : offerRepository.findIdsByStudentAndStatuses(studentId.get(), Set.of(DiscountOfferStatus.APPROVED))) {
            DiscountOffer offer = offerRepository.findLockedById(offerId).orElseThrow();
            if (offer.getStatus() != DiscountOfferStatus.APPROVED || !offer.isForProgram(programId)) {
                continue;
            }
            grantOffer(offer, studentPersonId, programEnrollmentId);
            handled++;
        }
        return handled;
    }

    private void grantOffer(DiscountOffer offer, Long studentPersonId, Long programEnrollmentId) {
        DiscountGrantRequest request = new DiscountGrantRequest(DiscountEnrollmentKind.PROGRAM, programEnrollmentId, offer.getDiscountDefinitionId(),
                offer.terms(), Optional.empty(), Optional.empty(), Optional.of(offer.getCoveredInstallments()), GRANT_REASON);
        String before = offer.auditSnapshot();
        LocalDateTime now = LocalDateTime.now(clock);
        Long systemPersonId = systemPersonFinder.systemBillingPersonId();
        AuditAction action = switch (grantPort.grant(request)) {
            case DiscountGrantOutcome.Granted granted -> markGranted(offer, granted.studentDiscountId(), now, systemPersonId);
            case DiscountGrantOutcome.AlreadyGranted alreadyGranted -> markGranted(offer, alreadyGranted.studentDiscountId(), now, systemPersonId);
            case DiscountGrantOutcome.AwaitingAuthorization awaiting -> markAwaitingAuthorization(offer, awaiting.authorizationRequestId());
            case DiscountGrantOutcome.Rejected rejected -> markGrantFailed(offer, rejected, studentPersonId, systemPersonId, now);
        };
        offerRepository.saveAndFlush(offer);
        auditTrail.record(new AuditRecord(action, AuditEntityType.DISCOUNT_OFFER, offer.getId(), before, offer.auditSnapshot(),
                offer.getGrantFailureMessage()));
    }

    private AuditAction markGranted(DiscountOffer offer, Long studentDiscountId, LocalDateTime now, Long systemPersonId) {
        reservation.consume(offer, CONSUMPTION_REASON, systemPersonId);
        offer.markGranted(studentDiscountId, now);
        return AuditAction.DISCOUNT_OFFER_GRANTED;
    }

    private AuditAction markAwaitingAuthorization(DiscountOffer offer, Long authorizationRequestId) {
        offer.markAwaitingAuthorization(authorizationRequestId);
        return AuditAction.DISCOUNT_OFFER_AWAITING_AUTHORIZATION;
    }

    private AuditAction markGrantFailed(DiscountOffer offer, DiscountGrantOutcome.Rejected rejected, Long studentPersonId, Long systemPersonId,
                                        LocalDateTime now) {
        offer.markGrantFailed(rejected.code(), rejected.message());
        String description = "No se pudo otorgar el descuento \"" + offer.getDiscountName() + "\" al inscribirse: " + rejected.message()
                + " La reserva del presupuesto sigue retenida.";
        taskWriter.createTask(studentPersonId, description.length() > MAX_TASK_DESCRIPTION ? description.substring(0, MAX_TASK_DESCRIPTION) : description, LocalDate.now(clock), offer.getRequestedByPersonId(), systemPersonId, now);
        return AuditAction.DISCOUNT_OFFER_GRANT_FAILED;
    }
}

package com.red_escuela.backend.billing.annualupfront.service;

import com.red_escuela.backend.billing.annualupfront.domain.AnnualUpfrontRequest;
import com.red_escuela.backend.billing.annualupfront.domain.AnnualUpfrontRequestStatus;
import com.red_escuela.backend.billing.annualupfront.repository.AnnualUpfrontRequestRepository;
import com.red_escuela.backend.billing.discount.service.AnnualUpfrontDiscountReservationService;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.service.InvoiceAwaitingPaymentDiscardService;
import com.red_escuela.backend.shared.domain.statemachine.StatusChangeActor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AnnualUpfrontRequestWithdrawalDiscarder {
    private static final Logger log = LoggerFactory.getLogger(AnnualUpfrontRequestWithdrawalDiscarder.class);
    private static final String DISCARD_REASON = "Baja de la inscripción: el pago anual no llegó a pagarse";
    private static final StatusChangeActor SYSTEM_ACTOR = StatusChangeActor.ofProcess("WITHDRAWAL_DRAFT_DISCARD");

    private final InvoiceAwaitingPaymentDiscardService invoices;
    private final AnnualUpfrontRequestRepository requestRepository;
    private final AnnualUpfrontDiscountReservationService discountReservations;
    private final Clock clock;

    public AnnualUpfrontRequestWithdrawalDiscarder(InvoiceAwaitingPaymentDiscardService invoices, AnnualUpfrontRequestRepository requestRepository,
                                                   AnnualUpfrontDiscountReservationService discountReservations, Clock clock) {
        this.invoices = invoices;
        this.requestRepository = requestRepository;
        this.discountReservations = discountReservations;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void discardAwaitingPaymentOnWithdrawal(List<Long> invoiceIds) {
        invoiceIds.stream().sorted().forEach(this::discard);
    }

    private void discard(Long invoiceId) {
        Invoice invoice = invoices.lockInvoiceAwaitingPayment(invoiceId);
        AnnualUpfrontRequest request = requestRepository.findByInvoiceId(invoiceId)
                .flatMap(found -> requestRepository.findByIdForUpdate(found.getId())).orElse(null);
        if (request == null || request.getStatus() != AnnualUpfrontRequestStatus.AWAITING_PAYMENT) {
            return;
        }
        request.discardByWithdrawal(LocalDateTime.now(clock));
        invoices.discardInvoiceAwaitingPayment(invoice, DISCARD_REASON, SYSTEM_ACTOR);
        discountReservations.releaseReservationsOfInvoiceDiscardedByWithdrawal(invoiceId, SYSTEM_ACTOR);
        requestRepository.saveAndFlush(request);
        log.info("Pago anual esperando pago descartado por la baja: factura={}, pedido={}", invoiceId, request.getId());
    }
}

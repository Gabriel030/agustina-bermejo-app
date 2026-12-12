package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.billing.payment.domain.MpWebhookProcessingStatus;
import com.red_escuela.backend.billing.payment.domain.MpWebhookReceivedEvent;
import com.red_escuela.backend.billing.payment.repository.MpWebhookReceivedEventRepository;
import com.red_escuela.backend.shared.logging.LogSanitizer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class MpWebhookReceivedEventReprocessor {
    private static final Logger log = LoggerFactory.getLogger(MpWebhookReceivedEventReprocessor.class);
    static final int BATCH_SIZE = 100;
    static final Duration RETRY_MARGIN = Duration.ofHours(24);

    private final MpWebhookReceivedEventRepository receivedEventRepository;
    private final MpWebhookEventReprocessingStep reprocessingStep;
    private final Clock clock;
    private final Duration reprocessingWindow;

    public MpWebhookReceivedEventReprocessor(MpWebhookReceivedEventRepository receivedEventRepository,
                                             MpWebhookEventReprocessingStep reprocessingStep, Clock clock,
                                             @Value("${mercadopago.checkout-expiration-hours:48}") long checkoutExpirationHours) {
        this.receivedEventRepository = receivedEventRepository;
        this.reprocessingStep = reprocessingStep;
        this.clock = clock;
        this.reprocessingWindow = Duration.ofHours(checkoutExpirationHours).plus(RETRY_MARGIN);
    }

    public int reprocessReceivedEvents() {
        LocalDateTime windowStart = LocalDateTime.now(clock).minus(reprocessingWindow);
        List<MpWebhookReceivedEvent> pending = receivedEventRepository
                .findByProcessingStatusAndReceivedAtGreaterThanEqualOrderByIdAsc(
                        MpWebhookProcessingStatus.RECEIVED, windowStart, PageRequest.of(0, BATCH_SIZE));
        int processed = 0;
        for (MpWebhookReceivedEvent event : pending) {
            try {
                reprocessingStep.registerPaymentOfEvent(event.getId());
                processed++;
            } catch (RuntimeException e) {
                log.warn("Webhook de Mercado Pago guardado no se pudo reprocesar, se reintenta: pagoMp={}",
                        LogSanitizer.sanitize(event.getMpPaymentId()), e);
            }
        }
        long expired = receivedEventRepository.countByProcessingStatusAndReceivedAtLessThan(
                MpWebhookProcessingStatus.RECEIVED, windowStart);
        if (expired > 0) {
            log.error("ALERTA_PASARELA tipo=WEBHOOK_SIN_REPROCESAR cantidad={}", expired);
        }
        return processed;
    }
}

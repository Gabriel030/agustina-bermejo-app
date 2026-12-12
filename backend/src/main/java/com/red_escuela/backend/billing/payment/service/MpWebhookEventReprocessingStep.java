package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.billing.payment.domain.MpWebhookProcessingStatus;
import com.red_escuela.backend.billing.payment.repository.MpWebhookReceivedEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MpWebhookEventReprocessingStep {
    private final MpWebhookReceivedEventRepository receivedEventRepository;
    private final MercadoPagoWebhookRegistration webhookRegistration;

    public MpWebhookEventReprocessingStep(MpWebhookReceivedEventRepository receivedEventRepository,
                                          MercadoPagoWebhookRegistration webhookRegistration) {
        this.receivedEventRepository = receivedEventRepository;
        this.webhookRegistration = webhookRegistration;
    }

    @Transactional
    public void registerPaymentOfEvent(Long eventId) {
        receivedEventRepository.findById(eventId)
                .filter(event -> event.getProcessingStatus() == MpWebhookProcessingStatus.RECEIVED)
                .ifPresent(event -> {
                    webhookRegistration.registerVerified(event.getMpPaymentId());
                    event.markProcessed();
                });
    }
}

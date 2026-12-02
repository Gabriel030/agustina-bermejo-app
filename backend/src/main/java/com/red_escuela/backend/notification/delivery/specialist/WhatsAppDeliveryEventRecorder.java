package com.red_escuela.backend.notification.delivery.specialist;

import com.red_escuela.backend.notification.delivery.domain.DeliveryChannel;
import com.red_escuela.backend.notification.delivery.domain.DeliveryStatusReason;
import com.red_escuela.backend.notification.delivery.domain.WhatsAppDeliveryEvent;
import com.red_escuela.backend.notification.delivery.entity.NotificationDelivery;
import com.red_escuela.backend.notification.delivery.repository.NotificationDeliveryRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class WhatsAppDeliveryEventRecorder {

    private static final int MAX_PROVIDER_ERROR_CODE_LENGTH = 40;

    private final NotificationDeliveryRepository deliveryRepository;

    public WhatsAppDeliveryEventRecorder(NotificationDeliveryRepository deliveryRepository) {
        this.deliveryRepository = deliveryRepository;
    }

    @Transactional
    public int recordEvent(WhatsAppDeliveryEvent event) {
        int changed = 0;
        for (NotificationDelivery delivery : deliveryRepository.findByChannelAndProviderMessageId(DeliveryChannel.WHATSAPP_API, event.providerMessageId())) {
            if (applyEvent(delivery, event)) {
                changed++;
            }
        }
        return changed;
    }

    private boolean applyEvent(NotificationDelivery delivery, WhatsAppDeliveryEvent event) {
        return switch (event.type()) {
            case DELIVERED -> delivery.confirmDelivery();
            case READ -> delivery.confirmRead();
            case ERROR, SOFT_BOUNCE -> delivery.reportDeliveryFailure(DeliveryStatusReason.PROVIDER_REPORTED_FAILURE, providerErrorCodeOf(event));
            case SENT, UNSUBSCRIBE, REPLY, UNKNOWN -> false;
        };
    }

    private String providerErrorCodeOf(WhatsAppDeliveryEvent event) {
        String reason = event.reason();
        String code = reason == null || reason.isBlank() ? event.type().name() : reason.strip();
        return code.length() > MAX_PROVIDER_ERROR_CODE_LENGTH ? code.substring(0, MAX_PROVIDER_ERROR_CODE_LENGTH) : code;
    }
}

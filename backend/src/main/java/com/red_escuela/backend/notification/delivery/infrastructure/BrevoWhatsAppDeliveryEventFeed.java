package com.red_escuela.backend.notification.delivery.infrastructure;

import com.red_escuela.backend.notification.delivery.domain.WhatsAppDeliveryEvent;
import com.red_escuela.backend.notification.delivery.specialist.WhatsAppDeliveryEventFeed;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;

import java.time.LocalDate;
import java.util.List;

@Component
@ConditionalOnProperty(prefix = "app.broadcast.providers.whatsapp", name = "provider", havingValue = "brevo")
public class BrevoWhatsAppDeliveryEventFeed implements WhatsAppDeliveryEventFeed {

    private static final Logger log = LoggerFactory.getLogger(BrevoWhatsAppDeliveryEventFeed.class);

    private final BrevoWhatsAppClient client;
    private final BrevoWhatsAppTranslator translator;

    public BrevoWhatsAppDeliveryEventFeed(BrevoWhatsAppClient client, BrevoWhatsAppTranslator translator) {
        this.client = client;
        this.translator = translator;
    }

    @Override
    public List<WhatsAppDeliveryEvent> fetchEventsOldestFirst(LocalDate fromDate, LocalDate toDate, int limit, int offset) {
        BrevoRawResponse response;
        try {
            response = client.getStatisticsEvents(fromDate, toDate, limit, offset);
        } catch (ResourceAccessException failure) {
            log.warn("Brevo did not answer the WhatsApp events query cause={}", failure.getCause() == null ? "unknown" : failure.getCause().getClass().getSimpleName());
            throw translator.toUnavailable(failure);
        }
        log.info("Brevo answered the WhatsApp events query status={}", response.status());
        return translator.toDeliveryEvents(response);
    }
}

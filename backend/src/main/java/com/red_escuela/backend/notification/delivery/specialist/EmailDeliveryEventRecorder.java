package com.red_escuela.backend.notification.delivery.specialist;

import com.red_escuela.backend.notification.delivery.domain.DeliveryChannel;
import com.red_escuela.backend.notification.delivery.domain.DeliveryStatusReason;
import com.red_escuela.backend.notification.delivery.domain.EmailDeliveryEvent;
import com.red_escuela.backend.notification.delivery.domain.EmailUndeliverableEvent;
import com.red_escuela.backend.notification.delivery.domain.EmailDeliveryEventType;
import com.red_escuela.backend.notification.delivery.entity.NotificationDelivery;
import com.red_escuela.backend.notification.delivery.repository.NotificationDeliveryRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class EmailDeliveryEventRecorder {

    private static final Comparator<EmailDeliveryEvent> FAILURES_BEFORE_DELIVERY =
            Comparator.comparing((EmailDeliveryEvent event) -> !event.type().isDefinitiveFailure());

    private final NotificationDeliveryRepository deliveryRepository;

    private final ApplicationEventPublisher eventPublisher;

    public EmailDeliveryEventRecorder(NotificationDeliveryRepository deliveryRepository, ApplicationEventPublisher eventPublisher) {
        this.deliveryRepository = deliveryRepository;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public int recordEvents(List<EmailDeliveryEvent> events) {
        Set<String> messageIds = events.stream().map(EmailDeliveryEvent::providerMessageId).collect(Collectors.toSet());
        if (messageIds.isEmpty()) {
            return 0;
        }
        Map<String, List<NotificationDelivery>> deliveriesByMessageId = deliveryRepository
                .findByChannelAndProviderMessageIdIn(DeliveryChannel.EMAIL, messageIds).stream()
                .collect(Collectors.groupingBy(NotificationDelivery::getProviderMessageId));
        int changed = 0;
        for (EmailDeliveryEvent event : events.stream().sorted(FAILURES_BEFORE_DELIVERY).toList()) {
            for (NotificationDelivery delivery : deliveriesByMessageId.getOrDefault(event.providerMessageId(), List.of())) {
                if (applyEvent(delivery, event)) {
                    changed++;
                    announceUndeliverable(delivery, event);
                }
            }
        }
        return changed;
    }

    private void announceUndeliverable(NotificationDelivery delivery, EmailDeliveryEvent event) {
        Long personId = delivery.getRecipientPersonId();
        if (personId == null || !event.type().revokesConsent()) {
            return;
        }
        eventPublisher.publishEvent(EmailUndeliverableEvent.reportedFor(personId, event.type()));
    }

    private boolean applyEvent(NotificationDelivery delivery, EmailDeliveryEvent event) {
        EmailDeliveryEventType type = event.type();
        if (type == EmailDeliveryEventType.DELIVERED) {
            return delivery.confirmDelivery();
        }
        if (type == EmailDeliveryEventType.SPAM_COMPLAINT) {
            return delivery.annotateProviderIssue(type.name());
        }
        if (type.isDefinitiveFailure()) {
            return delivery.reportDeliveryFailure(DeliveryStatusReason.PROVIDER_REPORTED_FAILURE, type.name())
                    || delivery.annotateProviderIssue(type.name());
        }
        return false;
    }
}

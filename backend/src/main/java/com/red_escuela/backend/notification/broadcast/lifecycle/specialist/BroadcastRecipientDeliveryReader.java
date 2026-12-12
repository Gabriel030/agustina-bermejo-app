package com.red_escuela.backend.notification.broadcast.lifecycle.specialist;

import com.red_escuela.backend.notification.broadcast.freezer.entity.BroadcastRecipient;
import com.red_escuela.backend.notification.delivery.entity.NotificationDelivery;
import com.red_escuela.backend.notification.delivery.repository.NotificationDeliveryRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class BroadcastRecipientDeliveryReader {

    private final NotificationDeliveryRepository deliveryRepository;

    public BroadcastRecipientDeliveryReader(NotificationDeliveryRepository deliveryRepository) {
        this.deliveryRepository = deliveryRepository;
    }

    @Transactional(readOnly = true)
    public Map<Long, RecipientDeliveryOutcome> findOutcomesByRecipientId(Collection<BroadcastRecipient> recipients) {
        Set<Long> deliveryIds = recipients.stream().map(BroadcastRecipient::getDeliveryId).filter(Objects::nonNull).collect(Collectors.toSet());
        if (deliveryIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, NotificationDelivery> deliveries = deliveryRepository.findAllById(deliveryIds).stream()
                .collect(Collectors.toMap(NotificationDelivery::getId, Function.identity()));
        Map<Long, RecipientDeliveryOutcome> outcomes = new HashMap<>();
        for (BroadcastRecipient recipient : recipients) {
            Optional.ofNullable(recipient.getDeliveryId()).map(deliveries::get)
                    .ifPresent(delivery -> outcomes.put(recipient.getId(), new RecipientDeliveryOutcome(delivery.getStatus(), delivery.getProviderErrorCode())));
        }
        return outcomes;
    }
}

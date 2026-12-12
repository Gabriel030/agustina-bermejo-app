package com.red_escuela.backend.notification.broadcast.lifecycle.specialist;

import com.red_escuela.backend.notification.delivery.domain.DeliveryStatus;

public record RecipientDeliveryOutcome(DeliveryStatus status, String issue) {
}

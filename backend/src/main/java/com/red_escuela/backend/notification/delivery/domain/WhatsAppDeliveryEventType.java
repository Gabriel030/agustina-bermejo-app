package com.red_escuela.backend.notification.delivery.domain;

public enum WhatsAppDeliveryEventType {
    SENT,
    DELIVERED,
    READ,
    ERROR,
    SOFT_BOUNCE,
    UNSUBSCRIBE,
    REPLY,
    UNKNOWN
}

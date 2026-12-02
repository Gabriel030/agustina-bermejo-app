package com.red_escuela.backend.notification.delivery.specialist;

import com.red_escuela.backend.notification.delivery.domain.WhatsAppDeliveryEvent;

import java.time.LocalDate;
import java.util.List;

public interface WhatsAppDeliveryEventFeed {

    List<WhatsAppDeliveryEvent> fetchEventsOldestFirst(LocalDate fromDate, LocalDate toDate, int limit, int offset);
}

package com.red_escuela.backend.notification.delivery.specialist;

import com.red_escuela.backend.notification.delivery.domain.EmailDeliveryEvent;

import java.time.LocalDate;
import java.util.List;

public interface EmailDeliveryEventFeed {

    List<EmailDeliveryEvent> fetchNewestFirst(LocalDate fromDate, LocalDate toDate, int limit, int offset);
}

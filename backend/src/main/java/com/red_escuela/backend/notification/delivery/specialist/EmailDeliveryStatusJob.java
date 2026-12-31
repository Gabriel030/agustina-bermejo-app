package com.red_escuela.backend.notification.delivery.specialist;

import com.red_escuela.backend.notification.delivery.domain.DeliveryChannel;
import com.red_escuela.backend.notification.delivery.domain.DeliveryStatus;
import com.red_escuela.backend.notification.delivery.domain.EmailDeliveryEvent;
import com.red_escuela.backend.notification.delivery.repository.NotificationDeliveryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

@Component
@ConditionalOnProperty(prefix = "app.mail.transactional", name = "delivery-status-tracking", havingValue = "true")
public class EmailDeliveryStatusJob {

    static final int PAGE_SIZE = 500;
    static final int MAX_PAGES_PER_RUN = 20;
    static final Duration TRACKING_WINDOW = Duration.ofDays(3);

    private static final List<DeliveryStatus> TRACKED_STATUSES = List.of(DeliveryStatus.SENT, DeliveryStatus.DELIVERED);
    private static final Logger log = LoggerFactory.getLogger(EmailDeliveryStatusJob.class);

    private final EmailDeliveryEventFeed eventFeed;
    private final EmailDeliveryEventRecorder eventRecorder;
    private final NotificationDeliveryRepository deliveryRepository;
    private final Clock clock;

    public EmailDeliveryStatusJob(EmailDeliveryEventFeed eventFeed, EmailDeliveryEventRecorder eventRecorder,
                                  NotificationDeliveryRepository deliveryRepository, Clock clock) {
        this.eventFeed = eventFeed;
        this.eventRecorder = eventRecorder;
        this.deliveryRepository = deliveryRepository;
        this.clock = clock;
    }

    public int updateDeliveryStatuses() {
        Instant now = clock.instant();
        Optional<Instant> oldestTracked = findOldestTrackedSentAt(now);
        if (oldestTracked.isEmpty()) {
            return 0;
        }
        LocalDate fromDate = oldestTracked.get().atZone(ZoneOffset.UTC).toLocalDate();
        LocalDate toDate = now.atZone(ZoneOffset.UTC).toLocalDate();
        int changed = 0;
        int pages = 0;
        int offset = 0;
        List<EmailDeliveryEvent> page;
        do {
            page = eventFeed.fetchNewestFirst(fromDate, toDate, PAGE_SIZE, offset);
            changed += eventRecorder.recordEvents(page);
            offset += PAGE_SIZE;
            pages++;
        } while (page.size() == PAGE_SIZE && pages < MAX_PAGES_PER_RUN);
        if (pages == MAX_PAGES_PER_RUN && page.size() == PAGE_SIZE) {
            log.warn("Email delivery statuses run stopped at the page limit pages={}", pages);
        }
        log.info("Email delivery statuses updated changed={} from={}", changed, fromDate);
        return changed;
    }

    private Optional<Instant> findOldestTrackedSentAt(Instant now) {
        return deliveryRepository.findOldestSentAtSince(DeliveryChannel.EMAIL, TRACKED_STATUSES, now.minus(TRACKING_WINDOW));
    }
}

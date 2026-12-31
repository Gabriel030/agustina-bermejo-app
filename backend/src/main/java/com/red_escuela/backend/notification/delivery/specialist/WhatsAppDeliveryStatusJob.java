package com.red_escuela.backend.notification.delivery.specialist;

import com.red_escuela.backend.notification.delivery.domain.WhatsAppDeliveryEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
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
@ConditionalOnProperty(prefix = "app.broadcast.providers.whatsapp", name = "delivery-status-tracking", havingValue = "true")
public class WhatsAppDeliveryStatusJob {

    static final int PAGE_SIZE = 2500;
    static final int OVERLAP_DAYS = 1;
    static final int FIRST_RUN_LOOKBACK_DAYS = 2;
    static final int MAX_LOOKBACK_DAYS = 89;

    private static final Logger log = LoggerFactory.getLogger(WhatsAppDeliveryStatusJob.class);

    private final WhatsAppDeliveryEventFeed eventFeed;
    private final WhatsAppDeliveryEventRecorder eventRecorder;
    private final WhatsAppEventCursorKeeper cursorKeeper;
    private final Clock clock;
    private final Duration cursorMargin;

    public WhatsAppDeliveryStatusJob(WhatsAppDeliveryEventFeed eventFeed, WhatsAppDeliveryEventRecorder eventRecorder,
                                     WhatsAppEventCursorKeeper cursorKeeper, Clock clock,
                                     @Value("${app.broadcast.providers.whatsapp.status-cursor-margin:PT2H}") Duration cursorMargin) {
        this.cursorMargin = cursorMargin;
        this.eventFeed = eventFeed;
        this.eventRecorder = eventRecorder;
        this.cursorKeeper = cursorKeeper;
        this.clock = clock;
    }

    public int updateDeliveryStatuses() {
        LocalDate today = LocalDate.now(clock.withZone(ZoneOffset.UTC));
        LocalDate fromDate = firstDateToFetch(today);
        Optional<Instant> ignoreEventsBefore = cursorKeeper.findLastEventAt().map(lastEventAt -> lastEventAt.minus(cursorMargin));
        int changed = 0;
        Optional<Instant> newestEventAt = Optional.empty();
        int offset = 0;
        List<WhatsAppDeliveryEvent> page;
        do {
            page = eventFeed.fetchEventsOldestFirst(fromDate, today, PAGE_SIZE, offset);
            for (WhatsAppDeliveryEvent event : page) {
                newestEventAt = newerOf(newestEventAt, event.occurredAt());
                if (isOlderThanMargin(event, ignoreEventsBefore)) {
                    continue;
                }
                changed += eventRecorder.recordEvent(event);
            }
            offset += page.size();
        } while (page.size() == PAGE_SIZE);
        newestEventAt.ifPresent(cursorKeeper::advanceTo);
        log.info("WhatsApp delivery statuses updated changed={} from={}", changed, fromDate);
        return changed;
    }

    private LocalDate firstDateToFetch(LocalDate today) {
        LocalDate candidate = cursorKeeper.findLastEventAt()
                .map(lastEventAt -> lastEventAt.atZone(ZoneOffset.UTC).toLocalDate().minusDays(OVERLAP_DAYS))
                .orElse(today.minusDays(FIRST_RUN_LOOKBACK_DAYS));
        LocalDate oldestAllowed = today.minusDays(MAX_LOOKBACK_DAYS);
        return candidate.isBefore(oldestAllowed) ? oldestAllowed : candidate;
    }

    private boolean isOlderThanMargin(WhatsAppDeliveryEvent event, Optional<Instant> ignoreEventsBefore) {
        return ignoreEventsBefore.isPresent() && event.occurredAt().isBefore(ignoreEventsBefore.get());
    }

    private Optional<Instant> newerOf(Optional<Instant> newestSoFar, Instant eventAt) {
        if (newestSoFar.isPresent() && !eventAt.isAfter(newestSoFar.get())) {
            return newestSoFar;
        }
        return Optional.of(eventAt);
    }
}

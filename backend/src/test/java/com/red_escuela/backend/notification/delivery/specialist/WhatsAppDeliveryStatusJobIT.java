package com.red_escuela.backend.notification.delivery.specialist;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.notification.delivery.domain.DeliveryCategory;
import com.red_escuela.backend.notification.delivery.domain.DeliveryContent;
import com.red_escuela.backend.notification.delivery.domain.DeliveryEnvelope;
import com.red_escuela.backend.notification.delivery.domain.DeliveryStatus;
import com.red_escuela.backend.notification.delivery.domain.PricingCategory;
import com.red_escuela.backend.notification.delivery.domain.WhatsAppDeliveryEvent;
import com.red_escuela.backend.notification.delivery.domain.WhatsAppDeliveryEventType;
import com.red_escuela.backend.notification.delivery.domain.WhatsAppTemplateUse;
import com.red_escuela.backend.notification.delivery.entity.NotificationDelivery;
import com.red_escuela.backend.notification.delivery.repository.NotificationDeliveryRepository;
import com.red_escuela.backend.notification.delivery.repository.WhatsAppEventCursorRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class WhatsAppDeliveryStatusJobIT extends AbstractIntegrationTest {

    private static final Instant NOW = Instant.parse("2026-03-10T10:00:00Z");
    private static final Instant SENT_AT = Instant.parse("2026-03-10T09:00:00Z");
    private static final Instant DELIVERED_AT = Instant.parse("2026-03-10T09:00:05Z");
    private static final Instant READ_AT = Instant.parse("2026-03-10T09:30:00Z");

    @Autowired
    private WhatsAppDeliveryEventRecorder eventRecorder;
    @Autowired
    private WhatsAppEventCursorKeeper cursorKeeper;
    @Autowired
    private NotificationDeliveryRepository deliveryRepository;
    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private WhatsAppEventCursorRepository cursorRepository;
    @Autowired
    private EntityManager entityManager;

    private final List<LocalDate> requestedFromDates = new ArrayList<>();
    private final List<Integer> requestedOffsets = new ArrayList<>();
    private BiFunction<LocalDate, Integer, List<WhatsAppDeliveryEvent>> feedAnswer = (fromDate, offset) -> List.of();
    private Person recipient;

    @BeforeEach
    void persistRecipientAndClearTheCursor() {
        cursorRepository.deleteAll();
        String dni = "8" + System.nanoTime();
        recipient = transactionTemplate.execute(status -> {
            Address address = new Address();
            entityManager.persist(address);
            Person person = new Person();
            person.setName("Persona");
            person.setLastname(dni);
            person.setDni(dni);
            person.setUsername(dni);
            person.setEmail(dni + "@example.com");
            person.setEmailVerified(true);
            person.setAddress(address);
            person.setStatus(StatusType.ACTIVE);
            entityManager.persist(person);
            return person;
        });
    }

    private WhatsAppDeliveryStatusJob job() {
        WhatsAppDeliveryEventFeed feed = (fromDate, toDate, limit, offset) -> {
            requestedFromDates.add(fromDate);
            requestedOffsets.add(offset);
            return feedAnswer.apply(fromDate, offset);
        };
        return new WhatsAppDeliveryStatusJob(feed, eventRecorder, cursorKeeper, Clock.fixed(NOW, ZoneOffset.UTC), Duration.ofHours(2));
    }

    private Long sentDeliveryWithMessageId(String messageId) {
        DeliveryEnvelope envelope = new DeliveryEnvelope("wa-status:" + messageId, DeliveryCategory.BROADCAST, "BROADCAST", 3,
                recipient.getId(), null, null, LocalDate.of(2026, 3, 10));
        WhatsAppTemplateUse template = new WhatsAppTemplateUse("123", "es_AR", "[]", PricingCategory.UTILITY);
        NotificationDelivery delivery = NotificationDelivery.queuedWhatsApp(envelope, DeliveryContent.forInApp("Aviso"), template, SENT_AT);
        delivery.markSent(messageId, false, SENT_AT);
        return deliveryRepository.save(delivery).getId();
    }

    private WhatsAppDeliveryEvent event(String messageId, WhatsAppDeliveryEventType type, Instant at) {
        return new WhatsAppDeliveryEvent(messageId, type, at, null);
    }

    private NotificationDelivery reload(Long id) {
        return deliveryRepository.findById(id).orElseThrow();
    }

    @Test
    void deliveredEventMovesTheSentDeliveryToDelivered() {
        Long id = sentDeliveryWithMessageId("wamid-delivered");
        feedAnswer = (fromDate, offset) -> List.of(event("wamid-delivered", WhatsAppDeliveryEventType.SENT, SENT_AT),
                event("wamid-delivered", WhatsAppDeliveryEventType.DELIVERED, DELIVERED_AT));

        int changed = job().updateDeliveryStatuses();

        assertThat(changed).isEqualTo(1);
        assertThat(reload(id).getStatus()).isEqualTo(DeliveryStatus.DELIVERED);
    }

    @Test
    void readEventMovesTheDeliveryToRead() {
        Long id = sentDeliveryWithMessageId("wamid-read");
        feedAnswer = (fromDate, offset) -> List.of(event("wamid-read", WhatsAppDeliveryEventType.DELIVERED, DELIVERED_AT),
                event("wamid-read", WhatsAppDeliveryEventType.READ, READ_AT));

        job().updateDeliveryStatuses();

        assertThat(reload(id).getStatus()).isEqualTo(DeliveryStatus.READ);
    }

    @Test
    void deliveredEventArrivingAfterReadDoesNotMoveTheStatusBackwards() {
        Long id = sentDeliveryWithMessageId("wamid-late-delivered");
        feedAnswer = (fromDate, offset) -> List.of(event("wamid-late-delivered", WhatsAppDeliveryEventType.READ, READ_AT),
                event("wamid-late-delivered", WhatsAppDeliveryEventType.DELIVERED, DELIVERED_AT));

        job().updateDeliveryStatuses();

        assertThat(reload(id).getStatus()).isEqualTo(DeliveryStatus.READ);
    }

    @Test
    void runningTheSameEventsTwiceChangesNothingTheSecondTime() {
        Long id = sentDeliveryWithMessageId("wamid-twice");
        feedAnswer = (fromDate, offset) -> List.of(event("wamid-twice", WhatsAppDeliveryEventType.DELIVERED, DELIVERED_AT));
        WhatsAppDeliveryStatusJob job = job();

        int firstRun = job.updateDeliveryStatuses();
        int secondRun = job.updateDeliveryStatuses();

        assertThat(firstRun).isEqualTo(1);
        assertThat(secondRun).isZero();
        assertThat(reload(id).getStatus()).isEqualTo(DeliveryStatus.DELIVERED);
    }

    @Test
    void errorEventFailsTheDeliveryWithTheProviderReason() {
        Long id = sentDeliveryWithMessageId("wamid-error");
        feedAnswer = (fromDate, offset) -> List.of(new WhatsAppDeliveryEvent("wamid-error", WhatsAppDeliveryEventType.ERROR, DELIVERED_AT, "131026 undeliverable"));

        job().updateDeliveryStatuses();

        NotificationDelivery delivery = reload(id);
        assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.FAILED);
        assertThat(delivery.getStatusReason()).isEqualTo("PROVIDER_REPORTED_FAILURE");
        assertThat(delivery.getProviderErrorCode()).isEqualTo("131026 undeliverable");
    }

    @Test
    void softBounceWithoutReasonFailsTheDeliveryWithTheEventNameAsCode() {
        Long id = sentDeliveryWithMessageId("wamid-bounce");
        feedAnswer = (fromDate, offset) -> List.of(event("wamid-bounce", WhatsAppDeliveryEventType.SOFT_BOUNCE, DELIVERED_AT));

        job().updateDeliveryStatuses();

        assertThat(reload(id).getProviderErrorCode()).isEqualTo("SOFT_BOUNCE");
    }

    @Test
    void errorEventAfterDeliveryDoesNotFailAnAlreadyDeliveredMessage() {
        Long id = sentDeliveryWithMessageId("wamid-error-after");
        feedAnswer = (fromDate, offset) -> List.of(event("wamid-error-after", WhatsAppDeliveryEventType.DELIVERED, DELIVERED_AT),
                new WhatsAppDeliveryEvent("wamid-error-after", WhatsAppDeliveryEventType.ERROR, READ_AT, "late"));

        job().updateDeliveryStatuses();

        assertThat(reload(id).getStatus()).isEqualTo(DeliveryStatus.DELIVERED);
    }

    @Test
    void eventsOfUnknownMessagesAreIgnored() {
        feedAnswer = (fromDate, offset) -> List.of(event("wamid-nobody", WhatsAppDeliveryEventType.DELIVERED, DELIVERED_AT));

        assertThat(job().updateDeliveryStatuses()).isZero();
    }

    @Test
    void firstRunAsksFromTwoDaysBeforeTodayAndStoresTheNewestEventAsCursor() {
        sentDeliveryWithMessageId("wamid-cursor");
        feedAnswer = (fromDate, offset) -> List.of(event("wamid-cursor", WhatsAppDeliveryEventType.DELIVERED, DELIVERED_AT),
                event("wamid-cursor", WhatsAppDeliveryEventType.READ, READ_AT));

        job().updateDeliveryStatuses();

        assertThat(requestedFromDates).containsExactly(LocalDate.of(2026, 3, 8));
        assertThat(cursorKeeper.findLastEventAt()).contains(READ_AT);
    }

    @Test
    void nextRunAsksFromTheDayBeforeTheCursorSoLateEventsOfThatDayAreNotLost() {
        Long id = sentDeliveryWithMessageId("wamid-late");
        cursorKeeper.advanceTo(READ_AT);
        feedAnswer = (fromDate, offset) -> List.of(event("wamid-late", WhatsAppDeliveryEventType.DELIVERED, SENT_AT.minusSeconds(3600)));

        job().updateDeliveryStatuses();

        assertThat(requestedFromDates).containsExactly(LocalDate.of(2026, 3, 9));
        assertThat(reload(id).getStatus()).isEqualTo(DeliveryStatus.DELIVERED);
    }

    @Test
    void eventOfAMessageNotYetPersistedIsRecoveredOnTheNextRunThanksToTheMargin() {
        feedAnswer = (fromDate, offset) -> List.of(event("wamid-race", WhatsAppDeliveryEventType.DELIVERED, DELIVERED_AT));
        WhatsAppDeliveryStatusJob job = job();

        int firstRun = job.updateDeliveryStatuses();
        Long id = sentDeliveryWithMessageId("wamid-race");
        int secondRun = job.updateDeliveryStatuses();

        assertThat(firstRun).isZero();
        assertThat(secondRun).isEqualTo(1);
        assertThat(reload(id).getStatus()).isEqualTo(DeliveryStatus.DELIVERED);
    }

    @Test
    void eventsOlderThanTheCursorMinusTheMarginAreNotReprocessed() {
        Long id = sentDeliveryWithMessageId("wamid-too-old");
        cursorKeeper.advanceTo(READ_AT);
        feedAnswer = (fromDate, offset) -> List.of(event("wamid-too-old", WhatsAppDeliveryEventType.DELIVERED, READ_AT.minus(Duration.ofHours(2)).minusSeconds(1)));

        int changed = job().updateDeliveryStatuses();

        assertThat(changed).isZero();
        assertThat(reload(id).getStatus()).isEqualTo(DeliveryStatus.SENT);
    }

    @Test
    void eventExactlyAtTheMarginBoundaryIsStillProcessed() {
        Long id = sentDeliveryWithMessageId("wamid-boundary");
        cursorKeeper.advanceTo(READ_AT);
        feedAnswer = (fromDate, offset) -> List.of(event("wamid-boundary", WhatsAppDeliveryEventType.DELIVERED, READ_AT.minus(Duration.ofHours(2))));

        job().updateDeliveryStatuses();

        assertThat(reload(id).getStatus()).isEqualTo(DeliveryStatus.DELIVERED);
    }

    @Test
    void cursorNeverMovesBackwardsWhenOnlyOlderEventsArrive() {
        cursorKeeper.advanceTo(READ_AT);
        feedAnswer = (fromDate, offset) -> List.of(event("wamid-old", WhatsAppDeliveryEventType.SENT, SENT_AT));

        job().updateDeliveryStatuses();

        assertThat(cursorKeeper.findLastEventAt()).contains(READ_AT);
    }

    @Test
    void failureFetchingTheEventsLeavesTheCursorUntouched() {
        cursorKeeper.advanceTo(SENT_AT);
        feedAnswer = (fromDate, offset) -> {
            throw new WhatsAppProviderUnavailableException("Provider down", null);
        };

        assertThatThrownBy(() -> job().updateDeliveryStatuses()).isInstanceOf(WhatsAppProviderUnavailableException.class);

        assertThat(cursorKeeper.findLastEventAt()).contains(SENT_AT);
    }

    @Test
    void failureOnTheSecondPageLeavesTheCursorUntouchedAndRetriesFromTheSameDate() {
        cursorKeeper.advanceTo(SENT_AT);
        feedAnswer = (fromDate, offset) -> {
            if (offset > 0) {
                throw new WhatsAppProviderUnavailableException("Provider down", null);
            }
            return fullPageOfUnknownMessages(READ_AT);
        };

        assertThatThrownBy(() -> job().updateDeliveryStatuses()).isInstanceOf(WhatsAppProviderUnavailableException.class);

        assertThat(cursorKeeper.findLastEventAt()).contains(SENT_AT);
    }

    @Test
    void fullPageMakesTheJobAskForTheNextPageUntilAShorterOneArrives() {
        Long id = sentDeliveryWithMessageId("wamid-second-page");
        feedAnswer = (fromDate, offset) -> offset == 0
                ? fullPageOfUnknownMessages(SENT_AT)
                : List.of(event("wamid-second-page", WhatsAppDeliveryEventType.DELIVERED, DELIVERED_AT));

        job().updateDeliveryStatuses();

        assertThat(requestedOffsets).containsExactly(0, WhatsAppDeliveryStatusJob.PAGE_SIZE);
        assertThat(reload(id).getStatus()).isEqualTo(DeliveryStatus.DELIVERED);
    }

    @Test
    void cursorOlderThanTheMaximumRangeIsClampedToEightyNineDaysBack() {
        cursorKeeper.advanceTo(Instant.parse("2025-01-01T00:00:00Z"));

        job().updateDeliveryStatuses();

        assertThat(requestedFromDates).containsExactly(LocalDate.of(2026, 3, 10).minusDays(WhatsAppDeliveryStatusJob.MAX_LOOKBACK_DAYS));
    }

    private List<WhatsAppDeliveryEvent> fullPageOfUnknownMessages(Instant at) {
        List<WhatsAppDeliveryEvent> page = new ArrayList<>();
        for (int index = 0; index < WhatsAppDeliveryStatusJob.PAGE_SIZE; index++) {
            page.add(event("wamid-filler-" + index, WhatsAppDeliveryEventType.SENT, at));
        }
        return page;
    }
}

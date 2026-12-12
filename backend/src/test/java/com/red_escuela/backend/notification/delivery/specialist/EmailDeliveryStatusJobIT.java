package com.red_escuela.backend.notification.delivery.specialist;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.notification.delivery.domain.DeliveryCategory;
import com.red_escuela.backend.notification.delivery.domain.DeliveryContent;
import com.red_escuela.backend.notification.delivery.domain.DeliveryEnvelope;
import com.red_escuela.backend.notification.delivery.domain.DeliveryStatus;
import com.red_escuela.backend.notification.delivery.domain.EmailDeliveryEvent;
import com.red_escuela.backend.notification.delivery.domain.EmailDeliveryEventType;
import com.red_escuela.backend.notification.delivery.entity.NotificationDelivery;
import com.red_escuela.backend.notification.delivery.repository.NotificationDeliveryRepository;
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
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class EmailDeliveryStatusJobIT extends AbstractIntegrationTest {

    private static final Instant NOW = Instant.parse("2026-03-10T10:00:00Z");
    private static final Instant SENT_AT = Instant.parse("2026-03-10T09:00:00Z");
    private static final Instant EVENT_AT = Instant.parse("2026-03-10T09:00:05Z");

    @Autowired
    private EmailDeliveryEventRecorder eventRecorder;
    @Autowired
    private NotificationDeliveryRepository deliveryRepository;
    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private EntityManager entityManager;

    private final List<LocalDate> requestedFromDates = new ArrayList<>();
    private final List<Integer> requestedOffsets = new ArrayList<>();
    private BiFunction<LocalDate, Integer, List<EmailDeliveryEvent>> feedAnswer = (fromDate, offset) -> List.of();
    private Person recipient;

    @BeforeEach
    void persistRecipientAndClearPreviousDeliveries() {
        deliveryRepository.deleteAll();
        String dni = "7" + System.nanoTime();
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

    private EmailDeliveryStatusJob job() {
        EmailDeliveryEventFeed feed = (fromDate, toDate, limit, offset) -> {
            requestedFromDates.add(fromDate);
            requestedOffsets.add(offset);
            return feedAnswer.apply(fromDate, offset);
        };
        return new EmailDeliveryStatusJob(feed, eventRecorder, deliveryRepository, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    private Long sentDeliveryWithMessageId(String messageId, Instant sentAt) {
        DeliveryEnvelope envelope = new DeliveryEnvelope("email-status:" + messageId, DeliveryCategory.BROADCAST, "BROADCAST", 5,
                recipient.getId(), null, null, LocalDate.of(2026, 3, 10));
        NotificationDelivery delivery = NotificationDelivery.queuedEmail(envelope, DeliveryContent.forEmail("Asunto", "Cuerpo", null), sentAt);
        delivery.markSent(messageId, false, sentAt);
        return deliveryRepository.save(delivery).getId();
    }

    private EmailDeliveryEvent event(String messageId, EmailDeliveryEventType type) {
        return new EmailDeliveryEvent(messageId, type, EVENT_AT);
    }

    private NotificationDelivery reload(Long id) {
        return deliveryRepository.findById(id).orElseThrow();
    }

    @Test
    void deliveredEventMovesTheSentDeliveryToDelivered() {
        Long id = sentDeliveryWithMessageId("<delivered@relay>", SENT_AT);
        feedAnswer = (fromDate, offset) -> List.of(event("<delivered@relay>", EmailDeliveryEventType.DELIVERED));

        int changed = job().updateDeliveryStatuses();

        assertThat(changed).isEqualTo(1);
        assertThat(reload(id).getStatus()).isEqualTo(DeliveryStatus.DELIVERED);
    }

    @Test
    void hardBounceFailsTheDeliveryWithTheProviderReasonAndTheBounceKind() {
        Long id = sentDeliveryWithMessageId("<bounce@relay>", SENT_AT);
        feedAnswer = (fromDate, offset) -> List.of(event("<bounce@relay>", EmailDeliveryEventType.HARD_BOUNCE));

        job().updateDeliveryStatuses();

        NotificationDelivery delivery = reload(id);
        assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.FAILED);
        assertThat(delivery.getStatusReason()).isEqualTo("PROVIDER_REPORTED_FAILURE");
        assertThat(delivery.getProviderErrorCode()).isEqualTo("HARD_BOUNCE");
    }

    @Test
    void runningTheSameEventsTwiceChangesNothingTheSecondTime() {
        Long id = sentDeliveryWithMessageId("<twice@relay>", SENT_AT);
        feedAnswer = (fromDate, offset) -> List.of(event("<twice@relay>", EmailDeliveryEventType.DELIVERED));
        EmailDeliveryStatusJob job = job();

        int firstRun = job.updateDeliveryStatuses();
        int secondRun = job.updateDeliveryStatuses();

        assertThat(firstRun).isEqualTo(1);
        assertThat(secondRun).isZero();
        assertThat(reload(id).getStatus()).isEqualTo(DeliveryStatus.DELIVERED);
    }

    @Test
    void bounceAndDeliveredInTheSameBatchLeaveTheDeliveryFailedWhateverTheOrder() {
        Long id = sentDeliveryWithMessageId("<both@relay>", SENT_AT);
        feedAnswer = (fromDate, offset) -> List.of(event("<both@relay>", EmailDeliveryEventType.DELIVERED),
                event("<both@relay>", EmailDeliveryEventType.HARD_BOUNCE));

        job().updateDeliveryStatuses();

        assertThat(reload(id).getStatus()).isEqualTo(DeliveryStatus.FAILED);
    }

    @Test
    void deliveredEventArrivingAfterAFailureDoesNotMoveTheStatusBackwards() {
        Long id = sentDeliveryWithMessageId("<late-delivered@relay>", SENT_AT);
        feedAnswer = (fromDate, offset) -> List.of(event("<late-delivered@relay>", EmailDeliveryEventType.BLOCKED));
        EmailDeliveryStatusJob job = job();
        job.updateDeliveryStatuses();
        feedAnswer = (fromDate, offset) -> List.of(event("<late-delivered@relay>", EmailDeliveryEventType.DELIVERED));

        int changed = job.updateDeliveryStatuses();

        assertThat(changed).isZero();
        assertThat(reload(id).getStatus()).isEqualTo(DeliveryStatus.FAILED);
    }

    @Test
    void bounceAfterDeliveryKeepsTheStatusAndRecordsTheIssue() {
        Long id = sentDeliveryWithMessageId("<bounce-after@relay>", SENT_AT);
        EmailDeliveryStatusJob job = job();
        feedAnswer = (fromDate, offset) -> List.of(event("<bounce-after@relay>", EmailDeliveryEventType.DELIVERED));
        job.updateDeliveryStatuses();
        feedAnswer = (fromDate, offset) -> List.of(event("<bounce-after@relay>", EmailDeliveryEventType.HARD_BOUNCE));

        job.updateDeliveryStatuses();

        NotificationDelivery delivery = reload(id);
        assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.DELIVERED);
        assertThat(delivery.getProviderErrorCode()).isEqualTo("HARD_BOUNCE");
    }

    @Test
    void spamComplaintKeepsTheStatusAndRecordsTheIssueOnce() {
        Long id = sentDeliveryWithMessageId("<spam@relay>", SENT_AT);
        feedAnswer = (fromDate, offset) -> List.of(event("<spam@relay>", EmailDeliveryEventType.DELIVERED),
                event("<spam@relay>", EmailDeliveryEventType.SPAM_COMPLAINT));
        EmailDeliveryStatusJob job = job();

        int firstRun = job.updateDeliveryStatuses();
        int secondRun = job.updateDeliveryStatuses();

        NotificationDelivery delivery = reload(id);
        assertThat(firstRun).isEqualTo(2);
        assertThat(secondRun).isZero();
        assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.DELIVERED);
        assertThat(delivery.getProviderErrorCode()).isEqualTo("SPAM_COMPLAINT");
    }

    @Test
    void deliveriesSentBeforeTheTrackingStartedKeepTheirSentStatus() {
        Long id = sentDeliveryWithMessageId("<old@relay>", NOW.minusSeconds(4L * 24 * 3600));
        feedAnswer = (fromDate, offset) -> List.of(event("<old@relay>", EmailDeliveryEventType.DELIVERED));

        int changed = job().updateDeliveryStatuses();

        assertThat(changed).isZero();
        assertThat(requestedFromDates).isEmpty();
        assertThat(reload(id).getStatus()).isEqualTo(DeliveryStatus.SENT);
    }

    @Test
    void simulatedDeliveriesAreNeverQueriedAndTheProviderIsNotCalledWithoutTrackedDeliveries() {
        DeliveryEnvelope envelope = new DeliveryEnvelope("email-status:simulated", DeliveryCategory.BROADCAST, "BROADCAST", 5,
                recipient.getId(), null, null, LocalDate.of(2026, 3, 10));
        NotificationDelivery simulated = NotificationDelivery.queuedEmail(envelope, DeliveryContent.forEmail("Asunto", "Cuerpo", null), SENT_AT);
        simulated.markSent("mock-1", true, SENT_AT);
        deliveryRepository.save(simulated);

        int changed = job().updateDeliveryStatuses();

        assertThat(changed).isZero();
        assertThat(requestedFromDates).isEmpty();
    }

    @Test
    void queryStartsAtTheDayOfTheOldestTrackedDelivery() {
        sentDeliveryWithMessageId("<recent@relay>", SENT_AT);
        sentDeliveryWithMessageId("<older@relay>", NOW.minusSeconds(2L * 24 * 3600));

        job().updateDeliveryStatuses();

        assertThat(requestedFromDates).containsExactly(LocalDate.of(2026, 3, 8));
    }

    @Test
    void eventsOfUnknownMessagesAreIgnored() {
        sentDeliveryWithMessageId("<known@relay>", SENT_AT);
        feedAnswer = (fromDate, offset) -> List.of(event("<nobody@relay>", EmailDeliveryEventType.DELIVERED));

        assertThat(job().updateDeliveryStatuses()).isZero();
    }

    @Test
    void fullPagesAreFollowedUntilTheProviderRunsOutOfEvents() {
        sentDeliveryWithMessageId("<paged@relay>", SENT_AT);
        feedAnswer = (fromDate, offset) -> offset < 2 * EmailDeliveryStatusJob.PAGE_SIZE
                ? fullPageOfOtherMessages(offset)
                : List.of(event("<paged@relay>", EmailDeliveryEventType.DELIVERED));

        int changed = job().updateDeliveryStatuses();

        assertThat(changed).isEqualTo(1);
        assertThat(requestedOffsets).containsExactly(0, EmailDeliveryStatusJob.PAGE_SIZE, 2 * EmailDeliveryStatusJob.PAGE_SIZE);
    }

    @Test
    void aRunNeverReadsMorePagesThanTheLimit() {
        sentDeliveryWithMessageId("<endless@relay>", SENT_AT);
        feedAnswer = (fromDate, offset) -> fullPageOfOtherMessages(offset);

        job().updateDeliveryStatuses();

        assertThat(requestedOffsets).hasSize(EmailDeliveryStatusJob.MAX_PAGES_PER_RUN);
    }

    @Test
    void anOutageOfTheProviderPropagatesWithoutChangingAnyDelivery() {
        Long id = sentDeliveryWithMessageId("<outage@relay>", SENT_AT);
        EmailDeliveryEventFeed failingFeed = (fromDate, toDate, limit, offset) -> {
            throw new com.red_escuela.backend.shared.mail.TransactionalEmailDeliveryException("down", null);
        };
        EmailDeliveryStatusJob job = new EmailDeliveryStatusJob(failingFeed, eventRecorder, deliveryRepository, Clock.fixed(NOW, ZoneOffset.UTC));

        assertThatThrownBy(job::updateDeliveryStatuses).isInstanceOf(com.red_escuela.backend.shared.mail.TransactionalEmailDeliveryException.class);
        assertThat(reload(id).getStatus()).isEqualTo(DeliveryStatus.SENT);
    }

    private List<EmailDeliveryEvent> fullPageOfOtherMessages(int offset) {
        return IntStream.range(0, EmailDeliveryStatusJob.PAGE_SIZE)
                .mapToObj(index -> event("<other-" + offset + "-" + index + "@relay>", EmailDeliveryEventType.DELIVERED))
                .toList();
    }
}

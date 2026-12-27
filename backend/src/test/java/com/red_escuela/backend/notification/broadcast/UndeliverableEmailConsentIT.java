package com.red_escuela.backend.notification.broadcast;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.notification.broadcast.domain.BroadcastCategory;
import com.red_escuela.backend.notification.broadcast.domain.ChannelType;
import com.red_escuela.backend.notification.broadcast.domain.ConsentChannel;
import com.red_escuela.backend.notification.broadcast.domain.ConsentSource;
import com.red_escuela.backend.notification.broadcast.domain.DenialReason;
import com.red_escuela.backend.notification.broadcast.specialist.ContactConsentLedger;
import com.red_escuela.backend.notification.broadcast.specialist.UndeliverableEmailConsentListener;
import com.red_escuela.backend.notification.delivery.domain.DeliveryCategory;
import com.red_escuela.backend.notification.delivery.domain.DeliveryContent;
import com.red_escuela.backend.notification.delivery.domain.DeliveryEnvelope;
import com.red_escuela.backend.notification.delivery.domain.EmailDeliveryEvent;
import com.red_escuela.backend.notification.delivery.domain.EmailDeliveryEventType;
import com.red_escuela.backend.notification.delivery.domain.EmailUndeliverableEvent;
import com.red_escuela.backend.notification.delivery.entity.NotificationDelivery;
import com.red_escuela.backend.notification.delivery.repository.NotificationDeliveryRepository;
import com.red_escuela.backend.notification.delivery.specialist.EmailDeliveryEventRecorder;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@ActiveProfiles("test")
@RecordApplicationEvents
class UndeliverableEmailConsentIT extends AbstractIntegrationTest {

    private static final Instant SENT_AT = Instant.parse("2026-03-10T09:00:00Z");

    @Autowired
    private UndeliverableEmailConsentListener listener;
    @Autowired
    private ContactConsentLedger consentLedger;
    @Autowired
    private EmailDeliveryEventRecorder eventRecorder;
    @Autowired
    private NotificationDeliveryRepository deliveryRepository;
    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private ApplicationEvents applicationEvents;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private Person person;

    @BeforeEach
    void persistPerson() {
        String dni = "6" + System.nanoTime();
        person = transactionTemplate.execute(status -> {
            Address address = new Address();
            entityManager.persist(address);
            Person created = new Person();
            created.setName("Persona");
            created.setLastname(dni);
            created.setDni(dni);
            created.setUsername(dni);
            created.setEmail(dni + "@example.com");
            created.setEmailVerified(true);
            created.setAddress(address);
            created.setStatus(StatusType.ACTIVE);
            entityManager.persist(created);
            return created;
        });
    }

    private void sentDeliveryWithMessageId(String messageId) {
        DeliveryEnvelope envelope = new DeliveryEnvelope("undeliverable:" + messageId, DeliveryCategory.BROADCAST, "BROADCAST", 5,
                person.getId(), null, null, LocalDate.of(2026, 3, 10));
        NotificationDelivery delivery = NotificationDelivery.queuedEmail(envelope, DeliveryContent.forEmail("Asunto", "Cuerpo", null), SENT_AT);
        delivery.markSent(messageId, false, SENT_AT);
        deliveryRepository.save(delivery);
    }

    private void awaitEmailRevoked(BroadcastCategory category) {
        await().atMost(Duration.ofSeconds(15)).untilAsserted(() ->
                assertThat(consentLedger.isAllowed(person.getId(), ChannelType.EMAIL, category).denialReason()).isEqualTo(DenialReason.OPTED_OUT));
    }

    private int revocationsAudited() {
        return jdbcTemplate.queryForObject("select count(*) from audit_log where action = 'CONTACT_CONSENT_REVOKED' and entity_id = ?", Integer.class, person.getId());
    }

    @Test
    void hardBounceRevokesEmailConsentForEveryCategory() {
        listener.revokeEmailConsent(EmailUndeliverableEvent.reportedFor(person.getId(), EmailDeliveryEventType.HARD_BOUNCE));

        for (BroadcastCategory category : BroadcastCategory.values()) {
            awaitEmailRevoked(category);
        }
    }

    @Test
    void sameEventDeliveredTwiceRevokesOnce() {
        EmailUndeliverableEvent event = EmailUndeliverableEvent.reportedFor(person.getId(), EmailDeliveryEventType.SPAM_COMPLAINT);

        listener.revokeEmailConsent(event);
        awaitEmailRevoked(BroadcastCategory.PROMOTIONAL);
        listener.revokeEmailConsent(event);

        await().during(Duration.ofSeconds(2)).atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                assertThat(revocationsAudited()).isEqualTo(BroadcastCategory.values().length));
    }

    @Test
    void whatsAppConsentIsLeftUntouched() {
        consentLedger.recordConsent(person.getId(), ConsentChannel.WHATSAPP, BroadcastCategory.INSTITUTIONAL, true, ConsentSource.PROFILE, null);

        listener.revokeEmailConsent(EmailUndeliverableEvent.reportedFor(person.getId(), EmailDeliveryEventType.HARD_BOUNCE));
        awaitEmailRevoked(BroadcastCategory.INSTITUTIONAL);

        assertThat(consentLedger.isAllowed(person.getId(), ChannelType.WHATSAPP_API, BroadcastCategory.INSTITUTIONAL).allowed()).isTrue();
    }

    @Test
    void recordingAHardBounceAnnouncesTheUndeliverableEmailOnce() {
        sentDeliveryWithMessageId("<announce-bounce@relay>");
        List<EmailDeliveryEvent> events = List.of(new EmailDeliveryEvent("<announce-bounce@relay>", EmailDeliveryEventType.HARD_BOUNCE, SENT_AT));

        eventRecorder.recordEvents(events);
        eventRecorder.recordEvents(events);

        List<EmailUndeliverableEvent> announced = applicationEvents.stream(EmailUndeliverableEvent.class)
                .filter(event -> person.getId().equals(event.personId())).toList();
        assertThat(announced).hasSize(1);
        assertThat(announced.get(0).reportedAs()).isEqualTo(EmailDeliveryEventType.HARD_BOUNCE);
    }

    @Test
    void recordingADeliveredEventAnnouncesNothing() {
        sentDeliveryWithMessageId("<announce-delivered@relay>");

        eventRecorder.recordEvents(List.of(new EmailDeliveryEvent("<announce-delivered@relay>", EmailDeliveryEventType.DELIVERED, SENT_AT)));

        assertThat(applicationEvents.stream(EmailUndeliverableEvent.class)
                .filter(event -> person.getId().equals(event.personId())).count()).isZero();
    }
}

package com.red_escuela.backend.notification.broadcast;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.notification.broadcast.domain.BroadcastCategory;
import com.red_escuela.backend.notification.broadcast.domain.ChannelType;
import com.red_escuela.backend.notification.broadcast.draft.domain.BroadcastStatus;
import com.red_escuela.backend.notification.broadcast.draft.entity.Broadcast;
import com.red_escuela.backend.notification.broadcast.draft.repository.BroadcastRepository;
import com.red_escuela.backend.notification.broadcast.lifecycle.specialist.BroadcastConfirmer;
import com.red_escuela.backend.notification.delivery.domain.DeliveryCategory;
import com.red_escuela.backend.notification.delivery.domain.DeliveryContent;
import com.red_escuela.backend.notification.delivery.domain.DeliveryEnvelope;
import com.red_escuela.backend.notification.delivery.domain.EmailDeliveryEvent;
import com.red_escuela.backend.notification.delivery.domain.EmailDeliveryEventType;
import com.red_escuela.backend.notification.delivery.entity.NotificationDelivery;
import com.red_escuela.backend.notification.delivery.specialist.EmailDeliveryEventRecorder;
import com.red_escuela.backend.notification.delivery.suppression.specialist.SuppressedEmailAddressKeeper;
import com.red_escuela.backend.shared.time.MutableClock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BroadcastHardBounceSuppressionIT extends AbstractBroadcastDispatchIT {

    private static final String SPEC = "{\"version\":1,\"quantifier\":\"ALL\",\"criteria\":[{\"key\":\"STAFF_ROLE\",\"value\":\"PRECEPTOR\"}]}";
    private static final Instant SENT_AT = Instant.parse("2041-06-10T12:00:00Z");

    @Autowired
    private BroadcastRepository broadcastRepository;
    @Autowired
    private BroadcastConfirmer confirmer;
    @Autowired
    private EmailDeliveryEventRecorder eventRecorder;
    @Autowired
    private SuppressedEmailAddressKeeper keeper;

    @BeforeEach
    void startWithNoPreceptors() {
        jdbc.update("delete from person_role where role_id = (select id from role where name = 'PRECEPTOR')");
        jdbc.update("delete from suppressed_email_address");
        at(LocalDate.of(2041, 6, 10), 9, 0);
    }

    @AfterEach
    void cleanUp() {
        jdbc.update("delete from broadcast_recipient");
        jdbc.update("delete from broadcast");
        jdbc.update("delete from suppressed_email_address");
    }

    private Person eligiblePreceptor() {
        Person person = persistPerson();
        jdbc.update("insert into person_role (person_id, role_id) select ?, id from role where name = 'PRECEPTOR'", person.getId());
        grantConsent(person, BroadcastCategory.PROMOTIONAL);
        return person;
    }

    private void reportEvent(Person person, EmailDeliveryEventType type) {
        String messageId = "<bounce-" + person.getId() + "-" + type + "@relay>";
        DeliveryEnvelope envelope = new DeliveryEnvelope("bounce:" + messageId, DeliveryCategory.BROADCAST, "BROADCAST", 5,
                person.getId(), null, null, LocalDate.of(2041, 6, 10));
        NotificationDelivery delivery = NotificationDelivery.queuedEmail(envelope, DeliveryContent.forEmail("Asunto", "Cuerpo", null), SENT_AT);
        delivery.markSent(messageId, false, SENT_AT);
        deliveryRepository.save(delivery);
        eventRecorder.recordEvents(List.of(new EmailDeliveryEvent(messageId, type, SENT_AT)));
    }

    private void sameConsentAgain(Person person) {
        grantConsent(person, BroadcastCategory.PROMOTIONAL);
    }

    private Broadcast confirmBroadcast() {
        Person creator = persistPerson();
        Broadcast broadcast = broadcastRepository.saveAndFlush(Broadcast.builder().name("Aviso").category(BroadcastCategory.PROMOTIONAL)
                .channel(ChannelType.EMAIL).status(BroadcastStatus.DRAFT).segmentSpec(SPEC).subjectSnapshot("Asunto")
                .bodySnapshot("Cuerpo").createdByPersonId(creator.getId()).createdAt(MutableClock.INSTANCE.instant()).build());
        confirmer.confirmBroadcast(broadcast.getId(), creator.getId());
        return broadcast;
    }

    private String recipientStatusAndReason(Broadcast broadcast, Person person) {
        return jdbc.queryForObject("select status || ':' || coalesce(exclusion_reason, '-') from broadcast_recipient where broadcast_id = ? and person_id = ?",
                String.class, broadcast.getId(), person.getId());
    }

    @Test
    void addressWithHardBounceIsOmittedFromTheNextBroadcastEvenIfConsentIsGrantedAgain() {
        Person bounced = eligiblePreceptor();
        Person healthy = eligiblePreceptor();
        reportEvent(bounced, EmailDeliveryEventType.HARD_BOUNCE);
        sameConsentAgain(bounced);

        Broadcast broadcast = confirmBroadcast();

        assertThat(recipientStatusAndReason(broadcast, bounced)).isEqualTo("EXCLUDED:SUPPRESSED_HARD_BOUNCE");
        assertThat(recipientStatusAndReason(broadcast, healthy)).startsWith("QUEUED");
    }

    @Test
    void omittedAddressesAreCountedByReasonInTheBroadcastSummary() {
        Person bounced = eligiblePreceptor();
        eligiblePreceptor();
        reportEvent(bounced, EmailDeliveryEventType.INVALID_ADDRESS);
        sameConsentAgain(bounced);

        Broadcast broadcast = confirmBroadcast();

        assertThat(jdbc.queryForObject("select count(*) from broadcast_recipient where broadcast_id = ? and exclusion_reason = 'SUPPRESSED_HARD_BOUNCE'",
                Long.class, broadcast.getId())).isEqualTo(1);
    }

    @Test
    void addressIsMatchedIgnoringCaseAndSurroundingSpaces() {
        keeper.suppressAddress("  Mixed.Case@Example.com ", EmailDeliveryEventType.HARD_BOUNCE, SENT_AT);

        assertThat(keeper.findSuppressedAmong(List.of("MIXED.case@example.COM", "other@example.com"))).containsExactly("mixed.case@example.com");
    }

    @Test
    void spamComplaintAndTemporaryFailuresDoNotSuppressTheAddress() {
        Person complained = eligiblePreceptor();
        reportEvent(complained, EmailDeliveryEventType.SPAM_COMPLAINT);
        reportEvent(complained, EmailDeliveryEventType.BLOCKED);

        assertThat(jdbc.queryForObject("select count(*) from suppressed_email_address", Long.class)).isZero();
    }

    @Test
    void sameHardBounceReportedTwiceKeepsASingleSuppressedAddress() {
        Person bounced = eligiblePreceptor();
        reportEvent(bounced, EmailDeliveryEventType.HARD_BOUNCE);
        reportEvent(bounced, EmailDeliveryEventType.INVALID_ADDRESS);

        assertThat(jdbc.queryForObject("select count(*) from suppressed_email_address", Long.class)).isEqualTo(1);
    }
}

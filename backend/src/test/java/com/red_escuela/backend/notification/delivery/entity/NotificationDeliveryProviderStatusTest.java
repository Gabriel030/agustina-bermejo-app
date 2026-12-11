package com.red_escuela.backend.notification.delivery.entity;

import com.red_escuela.backend.notification.delivery.domain.DeliveryCategory;
import com.red_escuela.backend.notification.delivery.domain.DeliveryContent;
import com.red_escuela.backend.notification.delivery.domain.DeliveryEnvelope;
import com.red_escuela.backend.notification.delivery.domain.DeliveryStatus;
import com.red_escuela.backend.notification.delivery.domain.PricingCategory;
import com.red_escuela.backend.notification.delivery.domain.WhatsAppTemplateUse;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationDeliveryProviderStatusTest {

    private static final Instant NOW = Instant.parse("2026-03-10T09:00:00Z");
    private static final DeliveryEnvelope ENVELOPE = new DeliveryEnvelope("wa:1", DeliveryCategory.BROADCAST, "BROADCAST", 3, 7L, null, null, LocalDate.of(2026, 3, 10));
    private static final WhatsAppTemplateUse TEMPLATE = new WhatsAppTemplateUse("123", "es_AR", "[]", PricingCategory.UTILITY);

    private NotificationDelivery sentDelivery() {
        NotificationDelivery delivery = NotificationDelivery.queuedWhatsApp(ENVELOPE, DeliveryContent.forInApp("Aviso"), TEMPLATE, NOW);
        delivery.markSent("wamid-1", false, NOW);
        return delivery;
    }

    private NotificationDelivery queuedDelivery() {
        return NotificationDelivery.queuedWhatsApp(ENVELOPE, DeliveryContent.forInApp("Aviso"), TEMPLATE, NOW);
    }

    @Test
    void sentDeliveryConfirmedAsDeliveredKeepsItsSentInstant() {
        NotificationDelivery delivery = sentDelivery();

        assertThat(delivery.confirmDelivery()).isTrue();

        assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.DELIVERED);
        assertThat(delivery.getSentAt()).isEqualTo(NOW);
    }

    @Test
    void confirmingDeliveryTwiceChangesNothingTheSecondTime() {
        NotificationDelivery delivery = sentDelivery();
        delivery.confirmDelivery();

        assertThat(delivery.confirmDelivery()).isFalse();
        assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.DELIVERED);
    }

    @Test
    void readDeliveryIgnoresALateDeliveryConfirmation() {
        NotificationDelivery delivery = sentDelivery();
        delivery.confirmRead();

        assertThat(delivery.confirmDelivery()).isFalse();
        assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.READ);
    }

    @Test
    void sentDeliveryCanBeReadWithoutAPreviousDeliveryConfirmation() {
        NotificationDelivery delivery = sentDelivery();

        assertThat(delivery.confirmRead()).isTrue();
        assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.READ);
    }

    @Test
    void deliveredMessageReportedAsFailedLaterStaysDelivered() {
        NotificationDelivery delivery = sentDelivery();
        delivery.confirmDelivery();

        assertThat(delivery.reportDeliveryFailure("PROVIDER_REPORTED_FAILURE", "late")).isFalse();
        assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.DELIVERED);
        assertThat(delivery.getProviderErrorCode()).isNull();
    }

    @Test
    void sentDeliveryReportedAsFailedKeepsReasonAndProviderCode() {
        NotificationDelivery delivery = sentDelivery();

        assertThat(delivery.reportDeliveryFailure("PROVIDER_REPORTED_FAILURE", "131026")).isTrue();

        assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.FAILED);
        assertThat(delivery.getStatusReason()).isEqualTo("PROVIDER_REPORTED_FAILURE");
        assertThat(delivery.getProviderErrorCode()).isEqualTo("131026");
    }

    @Test
    void queuedDeliveryIgnoresEveryProviderConfirmation() {
        NotificationDelivery delivery = queuedDelivery();

        assertThat(delivery.confirmDelivery()).isFalse();
        assertThat(delivery.confirmRead()).isFalse();
        assertThat(delivery.reportDeliveryFailure("PROVIDER_REPORTED_FAILURE", "x")).isFalse();
        assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.QUEUED);
    }

    @Test
    void sentDeliveryRecordsAProviderIssueOnceWithoutChangingItsStatus() {
        NotificationDelivery delivery = sentDelivery();

        assertThat(delivery.annotateProviderIssue("SPAM_COMPLAINT")).isTrue();
        assertThat(delivery.annotateProviderIssue("HARD_BOUNCE")).isFalse();

        assertThat(delivery.getStatus()).isEqualTo(DeliveryStatus.SENT);
        assertThat(delivery.getProviderErrorCode()).isEqualTo("SPAM_COMPLAINT");
    }

    @Test
    void queuedDeliveryIgnoresAProviderIssue() {
        NotificationDelivery delivery = queuedDelivery();

        assertThat(delivery.annotateProviderIssue("SPAM_COMPLAINT")).isFalse();
        assertThat(delivery.getProviderErrorCode()).isNull();
    }

    @Test
    void failedDeliveryKeepsItsOwnProviderCodeWhenAnotherIssueArrives() {
        NotificationDelivery delivery = sentDelivery();
        delivery.reportDeliveryFailure("PROVIDER_REPORTED_FAILURE", "HARD_BOUNCE");

        assertThat(delivery.annotateProviderIssue("SPAM_COMPLAINT")).isFalse();
        assertThat(delivery.getProviderErrorCode()).isEqualTo("HARD_BOUNCE");
    }
}

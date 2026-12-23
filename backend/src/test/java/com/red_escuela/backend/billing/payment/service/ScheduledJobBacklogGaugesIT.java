package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.shared.scheduling.ScheduledJobBacklogMetrics;
import io.micrometer.core.instrument.MeterRegistry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.Clock;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class ScheduledJobBacklogGaugesIT extends AbstractIntegrationTest {

    @Autowired
    private MeterRegistry registry;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private Clock clock;

    @AfterEach
    void cleanEvents() {
        jdbc.update("delete from mp_webhook_received_event");
    }

    private double backlogOf(String job) {
        return registry.get(ScheduledJobBacklogMetrics.METER_NAME).tag("job", job).gauge().value();
    }

    @Test
    void everyQueueJobWithABacklogGaugeReportsZeroWhenItsQueueIsEmpty() {
        assertThat(backlogOf("MpWebhookReceivedEventReprocessingJob")).isZero();
        assertThat(backlogOf("FailedInvoiceRetryJob")).isZero();
        assertThat(backlogOf("EmailDeliveryDispatchJob")).isZero();
        assertThat(backlogOf("EventPublicationResubmissionJob")).isZero();
    }

    @Test
    void theMercadoPagoGaugeReportsTheAgeOfTheOldestReceivedWebhook() {
        LocalDateTime receivedAt = LocalDateTime.now(clock).minusHours(2);
        jdbc.update("insert into mp_webhook_received_event (received_at, x_signature, x_request_id, mp_payment_id, billing_mode_at_receipt, processing_status) values (?, 'sig', 'req-backlog', 'pay-backlog', 'FULL', 'RECEIVED')", receivedAt);

        assertThat(backlogOf("MpWebhookReceivedEventReprocessingJob")).isBetween(7200.0, 7260.0);
    }

    @Test
    void aProcessedWebhookDoesNotCountAsBacklog() {
        LocalDateTime receivedAt = LocalDateTime.now(clock).minusHours(2);
        jdbc.update("insert into mp_webhook_received_event (received_at, x_signature, x_request_id, mp_payment_id, billing_mode_at_receipt, processing_status) values (?, 'sig', 'req-done', 'pay-done', 'FULL', 'PROCESSED')", receivedAt);

        assertThat(backlogOf("MpWebhookReceivedEventReprocessingJob")).isZero();
    }
}

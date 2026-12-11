package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.billing.infrastructure.MercadoPagoApprovedPayment;
import com.red_escuela.backend.billing.infrastructure.MercadoPagoPaymentFetcher;
import com.red_escuela.backend.billing.infrastructure.MpWebhookSignatureVerifier;
import com.red_escuela.backend.billing.operation.ApprovedPaymentRegistrationPort;
import com.red_escuela.backend.billing.operation.ReportedGatewayAllocation;
import com.red_escuela.backend.billing.payment.repository.MpWebhookReceivedEventRepository;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.time.MutableClock;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Tag("D-256")
@Tag("D-554")
class MpWebhookReceivedEventReprocessingIT extends AbstractIntegrationTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 10, 12, 0);

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private ApprovedPaymentRegistrationPort registrationPort;

    @Autowired
    private MpWebhookReceivedEventRepository receivedEventRepository;

    @Autowired
    private java.time.Clock clock;

    @AfterEach
    void cleanEvents() {
        jdbc.update("delete from mp_webhook_received_event");
    }

    private void storeEvent(String mpPaymentId, String requestId, LocalDateTime receivedAt) {
        jdbc.update("insert into mp_webhook_received_event (received_at, x_signature, x_request_id, mp_payment_id, billing_mode_at_receipt, processing_status) values (?, 'sig', ?, ?, 'MIRROR', 'RECEIVED')",
                receivedAt, requestId, mpPaymentId);
    }

    private String statusOf(String mpPaymentId) {
        return jdbc.queryForObject("select processing_status from mp_webhook_received_event where mp_payment_id = ?", String.class, mpPaymentId);
    }

    private MpWebhookReceivedEventReprocessor reprocessorWith(AtomicInteger gatewayQueries) {
        MercadoPagoPaymentFetcher fetcher = mpPaymentId -> {
            gatewayQueries.incrementAndGet();
            return Optional.of(new MercadoPagoApprovedPayment(
                    new ReportedGatewayAllocation(UUID.randomUUID(), Money.of(new BigDecimal("100.00"), Currency.ARS)), 1, null));
        };
        MpWebhookSignatureVerifier verifier = new MpWebhookSignatureVerifier("", true);
        MercadoPagoWebhookRegistration registration = new MercadoPagoWebhookRegistration(registrationPort, fetcher, verifier);
        MpWebhookEventReprocessingStep step = new MpWebhookEventReprocessingStep(receivedEventRepository, registration);
        TransactionalStep transactional = new TransactionalStep(step, transactionManager);
        return new MpWebhookReceivedEventReprocessor(receivedEventRepository, transactional, clock, 48);
    }

    @Test
    void aStoredEventInsideTheCheckoutWindowIsReprocessedAndMarkedProcessed() {
        MutableClock.INSTANCE.setDateTime(NOW);
        storeEvent("9301", "req-in-window", NOW.minusHours(30));
        AtomicInteger gatewayQueries = new AtomicInteger();

        int processed = reprocessorWith(gatewayQueries).reprocessReceivedEvents();

        assertThat(processed).isEqualTo(1);
        assertThat(gatewayQueries.get()).isEqualTo(1);
        assertThat(statusOf("9301")).isEqualTo("PROCESSED");
    }

    @Test
    void aStoredEventOlderThanTheWindowIsNeverReprocessedAndStaysReceivedForTheAlert() {
        MutableClock.INSTANCE.setDateTime(NOW);
        storeEvent("9302", "req-too-old", NOW.minusHours(73));
        AtomicInteger gatewayQueries = new AtomicInteger();

        int processed = reprocessorWith(gatewayQueries).reprocessReceivedEvents();

        assertThat(processed).isZero();
        assertThat(gatewayQueries.get()).isZero();
        assertThat(statusOf("9302")).isEqualTo("RECEIVED");
    }

    @Test
    void reprocessingTwiceQueriesTheGatewayOnlyOncePerEvent() {
        MutableClock.INSTANCE.setDateTime(NOW);
        storeEvent("9303", "req-once", NOW.minusHours(1));
        AtomicInteger gatewayQueries = new AtomicInteger();
        MpWebhookReceivedEventReprocessor reprocessor = reprocessorWith(gatewayQueries);

        reprocessor.reprocessReceivedEvents();
        int secondRun = reprocessor.reprocessReceivedEvents();

        assertThat(secondRun).isZero();
        assertThat(gatewayQueries.get()).isEqualTo(1);
    }

    static class TransactionalStep extends MpWebhookEventReprocessingStep {
        private final MpWebhookEventReprocessingStep delegate;
        private final org.springframework.transaction.support.TransactionTemplate template;

        TransactionalStep(MpWebhookEventReprocessingStep delegate, PlatformTransactionManager transactionManager) {
            super(null, null);
            this.delegate = delegate;
            this.template = new org.springframework.transaction.support.TransactionTemplate(transactionManager);
        }

        @Override
        public void registerPaymentOfEvent(Long eventId) {
            template.executeWithoutResult(status -> delegate.registerPaymentOfEvent(eventId));
        }
    }
}

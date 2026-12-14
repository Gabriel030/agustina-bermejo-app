package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.billing.account.service.AbstractCurrentAccountIT;
import com.red_escuela.backend.billing.infrastructure.MercadoPagoApprovedPayment;
import com.red_escuela.backend.billing.infrastructure.MpWebhookSignatureVerifier;
import com.red_escuela.backend.billing.operation.ApprovedPaymentRegistrationPort;
import com.red_escuela.backend.billing.operation.ReportedGatewayAllocation;
import com.red_escuela.backend.billing.payment.repository.MpWebhookReceivedEventRepository;
import com.red_escuela.backend.billing.support.BillingTestFixtures;
import com.red_escuela.backend.billing.usecase.paymentgateway.ProcessMpWebhookService;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("D-558")
class MercadoPagoWebhookSystemActorIT extends AbstractCurrentAccountIT {

    private static final LocalDate DUE = LocalDate.of(2027, 3, 10);
    private static final String WEBHOOK_PROCESS = "MERCADO_PAGO_WEBHOOK";

    @Autowired
    private ApprovedPaymentRegistrationPort registrationPort;
    @Autowired
    private MpWebhookReceivedEventRepository receivedEventRepository;
    @Autowired
    private PlatformTransactionManager transactionManager;
    @Autowired
    private java.time.Clock clock;

    @AfterEach
    void removeRawEvents() {
        jdbc.update("delete from mp_webhook_received_event where x_request_id like 'system-actor-%'");
    }

    private Money pesos(String amount) {
        return Money.of(new BigDecimal(amount), Currency.ARS);
    }

    private MercadoPagoWebhookRegistration registrationReporting(UUID publicReference, Money amount) {
        return new MercadoPagoWebhookRegistration(registrationPort,
                mpPaymentId -> Optional.of(new MercadoPagoApprovedPayment(new ReportedGatewayAllocation(publicReference, amount), 1)),
                new MpWebhookSignatureVerifier("", true));
    }

    private void assertEveryRecordedActorOfThePaymentIsTheWebhookProcess(String mpPaymentId, Long invoiceId) {
        Long paymentId = jdbc.queryForObject("select id from payment where gateway = 'MERCADO_PAGO' and gateway_payment_id = ?", Long.class, mpPaymentId);
        assertThat(jdbc.queryForObject("select registered_by_process from payment where id = ?", String.class, paymentId)).isEqualTo(WEBHOOK_PROCESS);
        assertThat(jdbc.queryForObject("select registered_by_person_id from payment where id = ?", Long.class, paymentId)).isNull();
        assertThat(jdbc.queryForObject("select count(*) from payment_status_change where payment_id = ? and actor_person_id is not null", Long.class, paymentId)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from payment_status_change where payment_id = ? and actor_process = ?", Long.class, paymentId, WEBHOOK_PROCESS)).isPositive();
        assertThat(jdbc.queryForObject("select count(*) from payment_allocation where invoice_id = ? and actor_person_id is not null", Long.class, invoiceId)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from payment_allocation where invoice_id = ? and actor_process = ?", Long.class, invoiceId, WEBHOOK_PROCESS)).isPositive();
    }

    @Test
    void approvedPaymentFromTheWebhookIsRegisteredWithTheGatewayProcessAsActorNotTheStudent() {
        Long accountId = newAccountId(newStudentId(), Currency.ARS);
        Long invoiceId = issueAdministrativeFeeWithLedgerDebit(accountId, "10000.00", DUE);
        UUID publicReference = BillingTestFixtures.persistMercadoPagoCheckout(invoiceId, pesos("10000.00"));
        ProcessMpWebhookService webhook = new ProcessMpWebhookService(registrationReporting(publicReference, pesos("10000.00")));
        String mpPaymentId = "system-actor-mp-" + System.nanoTime();

        inTransaction(() -> {
            webhook.process("", "system-actor-" + mpPaymentId, mpPaymentId);
            return null;
        });

        assertEveryRecordedActorOfThePaymentIsTheWebhookProcess(mpPaymentId, invoiceId);
    }

    @Test
    void paymentRegisteredByTheReprocessingOfAStoredEventKeepsTheGatewayProcessAsActor() {
        Long accountId = newAccountId(newStudentId(), Currency.ARS);
        Long invoiceId = issueAdministrativeFeeWithLedgerDebit(accountId, "10000.00", DUE);
        UUID publicReference = BillingTestFixtures.persistMercadoPagoCheckout(invoiceId, pesos("10000.00"));
        String mpPaymentId = "system-actor-mp-" + System.nanoTime();
        jdbc.update("insert into mp_webhook_received_event (received_at, x_signature, x_request_id, mp_payment_id, billing_mode_at_receipt, processing_status) values (?, 'sig', ?, ?, 'MIRROR', 'RECEIVED')",
                LocalDateTime.now(clock).minusMinutes(5), "system-actor-" + mpPaymentId, mpPaymentId);
        MpWebhookEventReprocessingStep step = new MpWebhookEventReprocessingStep(receivedEventRepository, registrationReporting(publicReference, pesos("10000.00")));
        MpWebhookReceivedEventReprocessor reprocessor = new MpWebhookReceivedEventReprocessor(receivedEventRepository,
                new MpWebhookReceivedEventReprocessingIT.TransactionalStep(step, transactionManager), clock, 48);

        int processed = reprocessor.reprocessReceivedEvents();

        assertThat(processed).isPositive();
        assertEveryRecordedActorOfThePaymentIsTheWebhookProcess(mpPaymentId, invoiceId);
    }
}

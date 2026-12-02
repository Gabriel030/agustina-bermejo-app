package com.red_escuela.backend.billing.payment.service;

import com.red_escuela.backend.billing.account.service.AbstractCurrentAccountIT;
import com.red_escuela.backend.billing.infrastructure.MercadoPagoApprovedPayment;
import com.red_escuela.backend.billing.infrastructure.MpWebhookSignatureVerifier;
import com.red_escuela.backend.billing.invariant.BillingInvariantChecker;
import com.red_escuela.backend.billing.operation.ApprovedPaymentRegistrationPort;
import com.red_escuela.backend.billing.operation.ReportedGatewayAllocation;
import com.red_escuela.backend.billing.payment.repository.MpWebhookReceivedEventRepository;
import com.red_escuela.backend.billing.support.BillingTestFixtures;
import com.red_escuela.backend.billing.usecase.paymentgateway.ProcessMpWebhookService;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("D-144")
class MercadoPagoWebhookConcurrencyIT extends AbstractCurrentAccountIT {

    private static final LocalDate DUE = LocalDate.of(2027, 3, 10);

    @Autowired
    private ApprovedPaymentRegistrationPort registrationPort;
    @Autowired
    private MpWebhookReceivedEventRepository receivedEventRepository;

    private BillingInvariantChecker invariants;

    @BeforeEach
    void startBillingInvariantBaseline() {
        invariants = BillingInvariantChecker.startingNow(jdbc);
    }

    @AfterEach
    void removeRawEvents() {
        jdbc.update("delete from mp_webhook_received_event where x_request_id like 'concurrent-%'");
    }

    private Money pesos(String amount) {
        return Money.of(new BigDecimal(amount), Currency.ARS);
    }

    private ProcessMpWebhookService webhookReporting(UUID publicReference, Money amount) {
        return new ProcessMpWebhookService(new MercadoPagoWebhookRegistration(registrationPort,
                mpPaymentId -> Optional.of(new MercadoPagoApprovedPayment(new ReportedGatewayAllocation(publicReference, amount), 1)),
                new MpWebhookSignatureVerifier("", true)));
    }

    private <T> List<Throwable> raceTwoCalls(Callable<T> first, Callable<T> second) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            List<Future<T>> futures = new ArrayList<>();
            for (Callable<T> call : List.of(first, second)) {
                futures.add(executor.submit(() -> {
                    start.await(30, TimeUnit.SECONDS);
                    return call.call();
                }));
            }
            start.countDown();
            List<Throwable> failures = new ArrayList<>();
            for (Future<T> future : futures) {
                try {
                    future.get(60, TimeUnit.SECONDS);
                } catch (ExecutionException failure) {
                    failures.add(failure.getCause());
                }
            }
            return failures;
        } finally {
            executor.shutdownNow();
        }
    }

    private long countOf(String sql, Object... arguments) {
        return jdbc.queryForObject(sql, Long.class, arguments);
    }

    @Test
    void twoSimultaneousWebhooksForTheSameMercadoPagoPaymentCreditTheInvoiceOnlyOnce() throws Exception {
        Long accountId = newAccountId(newStudentId(), Currency.ARS);
        Long invoiceId = issueAdministrativeFeeWithLedgerDebit(accountId, "10000.00", DUE);
        UUID publicReference = BillingTestFixtures.persistMercadoPagoCheckout(invoiceId, pesos("10000.00"));
        ProcessMpWebhookService webhook = webhookReporting(publicReference, pesos("10000.00"));
        String mpPaymentId = "concurrent-mp-" + System.nanoTime();

        List<Throwable> failures = raceTwoCalls(
                () -> inTransaction(() -> {
                    webhook.process("", "concurrent-a-" + mpPaymentId, mpPaymentId);
                    return null;
                }),
                () -> inTransaction(() -> {
                    webhook.process("", "concurrent-b-" + mpPaymentId, mpPaymentId);
                    return null;
                }));

        assertThat(failures).isEmpty();
        assertThat(countOf("select count(*) from payment where gateway = 'MERCADO_PAGO' and gateway_payment_id = ?", mpPaymentId)).isEqualTo(1L);
        assertThat(countOf("select count(*) from payment_allocation where invoice_id = ? and reverses_allocation_id is null", invoiceId)).isEqualTo(1L);
        assertThat(amount("select coalesce(sum(amount), 0) from payment_allocation where invoice_id = ?", invoiceId)).isEqualByComparingTo("10000.00");
        assertThat(jdbc.queryForObject("select payment_status from invoice where id = ?", String.class, invoiceId)).isEqualTo("PAID");
        assertThat(amount("select unallocated_credit_amount from student_current_account where id = ?", accountId)).isEqualByComparingTo("0");
        invariants.assertAllBillingInvariantsHold();
    }

    @Test
    void twoSimultaneousRawEventsWithTheSameRequestIdLeaveASingleStoredEvent() throws Exception {
        String requestId = "concurrent-request-" + System.nanoTime();
        Callable<Integer> insertion = () -> inTransaction(() -> receivedEventRepository.insertIfRequestIdIsNew(
                LocalDateTime.of(2027, 3, 9, 10, 0), "ts=1,v1=abc", requestId, "mp-raw-" + System.nanoTime(), "OFF"));

        List<Throwable> failures = raceTwoCalls(insertion, insertion);

        assertThat(failures).isEmpty();
        assertThat(countOf("select count(*) from mp_webhook_received_event where x_request_id = ?", requestId)).isEqualTo(1L);
    }
}

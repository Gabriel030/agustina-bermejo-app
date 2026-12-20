package com.red_escuela.backend.shared.mail;

import com.red_escuela.backend.shared.resilience.BulkheadFactory;
import com.red_escuela.backend.shared.resilience.CircuitBreakerFactory;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.env.MockEnvironment;

import java.time.Clock;
import java.time.Instant;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SmtpMailSharedBudgetTest {

    @Test
    void identityMailsStillGoOutAtTheLimitAndCountTowardsTheBudgetBulkSees() {
        MailHourlyBudgetTest.MutableClock clock = new MailHourlyBudgetTest.MutableClock(Instant.parse("2026-12-19T12:00:00Z"));
        MockEnvironment environment = new MockEnvironment()
                .withProperty("resilience.default.enabled", "true")
                .withProperty("resilience.default.max-concurrent", "4")
                .withProperty("resilience.default.max-wait", "0ms")
                .withProperty("resilience.default.window", "2")
                .withProperty("resilience.default.failure-threshold", "2")
                .withProperty("resilience.default.wait-open", "30s");
        JavaMailSender raw = mock(JavaMailSender.class);
        when(raw.createMimeMessage()).thenAnswer(call -> new MimeMessage(Session.getInstance(new Properties())));
        MailHourlyBudget budget = new MailHourlyBudget(10, 2, clock);
        CircuitBreakingMailSender identitySender = new CircuitBreakingMailSender(raw,
                new CircuitBreakerFactory(environment, Clock.systemUTC(), new SimpleMeterRegistry()).breakerNamed(MailCircuit.NAME),
                new BulkheadFactory(environment, new SimpleMeterRegistry()).bulkheadNamed(MailCircuit.NAME), budget);
        BrevoEmailService identity = new BrevoEmailService(identitySender, "no-responder@agustinabermejo.edu.ar");
        SmtpTransactionalEmailGateway gateway = new SmtpTransactionalEmailGateway(identitySender, budget, "no-responder@agustinabermejo.edu.ar", "");

        for (int i = 0; i < 5; i++) {
            identity.sendPasswordResetCode(new MailRecipient(1L, "Ana", "ana@example.com"), "Instituto", "123456");
        }
        for (int i = 0; i < 3; i++) {
            gateway.send(new TransactionalEmail(com.red_escuela.backend.shared.domain.EmailAddress.of("b@example.com"), "Aviso", "Hola", null));
        }

        assertThatThrownBy(() -> gateway.send(new TransactionalEmail(com.red_escuela.backend.shared.domain.EmailAddress.of("b@example.com"), "Aviso", "Hola", null)))
                .isInstanceOf(MailHourlyLimitExceededException.class);
        identity.sendPasswordResetCode(new MailRecipient(1L, "Ana", "ana@example.com"), "Instituto", "654321");
        identity.sendPasswordResetCode(new MailRecipient(1L, "Ana", "ana@example.com"), "Instituto", "111111");

        verify(raw, times(10)).send(any(MimeMessage.class));
        assertThat(budget.sentInLastHour()).isEqualTo(10);
    }
}

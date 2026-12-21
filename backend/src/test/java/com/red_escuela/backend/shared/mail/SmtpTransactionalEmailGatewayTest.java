package com.red_escuela.backend.shared.mail;

import com.red_escuela.backend.shared.domain.EmailAddress;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.eclipse.angus.mail.smtp.SMTPAddressFailedException;
import org.eclipse.angus.mail.smtp.SMTPSendFailedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSender;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SmtpTransactionalEmailGatewayTest {

    private final MailHourlyBudgetTest.MutableClock clock = new MailHourlyBudgetTest.MutableClock(Instant.parse("2026-12-19T12:00:00Z"));
    private JavaMailSender mailSender;
    private MailHourlyBudget budget;
    private SmtpTransactionalEmailGateway gateway;

    @BeforeEach
    void setUp() {
        mailSender = mock(JavaMailSender.class);
        when(mailSender.createMimeMessage()).thenAnswer(call -> new MimeMessage(Session.getInstance(new Properties())));
        budget = new MailHourlyBudget(10, 2, clock);
        gateway = new SmtpTransactionalEmailGateway(mailSender, budget, "no-responder@agustinabermejo.edu.ar", "Instituto Bermejo");
    }

    private TransactionalEmail email() {
        return new TransactionalEmail(EmailAddress.of("ana@example.com"), "Aviso de cuota", "Hola Ana", "<p>Hola Ana</p>");
    }

    private MimeMessage sentMessage() {
        ArgumentCaptor<MimeMessage> captor = ArgumentCaptor.forClass(MimeMessage.class);
        verify(mailSender).send(captor.capture());
        return captor.getValue();
    }

    private String raw(MimeMessage message) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        message.writeTo(out);
        return out.toString(StandardCharsets.UTF_8);
    }

    @Test
    void sendsOneMessageWithSenderRecipientSubjectAndBothBodies() throws Exception {
        doAnswer(call -> {
            call.<MimeMessage>getArgument(0).saveChanges();
            return null;
        }).when(mailSender).send(any(MimeMessage.class));

        EmailDeliveryReceipt receipt = gateway.send(email());

        MimeMessage message = sentMessage();
        assertThat(message.getFrom()[0].toString()).contains("no-responder@agustinabermejo.edu.ar").contains("Instituto Bermejo");
        assertThat(message.getAllRecipients()).hasSize(1);
        assertThat(message.getAllRecipients()[0].toString()).isEqualTo("ana@example.com");
        assertThat(message.getSubject()).isEqualTo("Aviso de cuota");
        String raw = raw(message);
        assertThat(raw).contains("text/plain").contains("text/html").contains("Hola Ana");
        assertThat(receipt.simulated()).isFalse();
        assertThat(receipt.providerMessageId()).isNotBlank().hasSizeLessThanOrEqualTo(EmailDeliveryReceipt.MAX_PROVIDER_MESSAGE_ID_LENGTH);
    }

    @Test
    void sendsPlainTextOnlyWhenThereIsNoHtmlAndAddsListUnsubscribeWhenGiven() throws Exception {
        TransactionalEmail plain = new TransactionalEmail(EmailAddress.of("ana@example.com"), "Aviso", "Hola", null, "https://app.example.com/unsubscribe?t=1");

        gateway.send(plain);

        MimeMessage message = sentMessage();
        assertThat(message.getHeader("List-Unsubscribe", null)).isEqualTo("<https://app.example.com/unsubscribe?t=1>");
        assertThat(raw(message)).doesNotContain("text/html");
    }

    @Test
    void usesAGeneratedIdWhenTheServerGivesNoMessageId() {
        EmailDeliveryReceipt receipt = gateway.send(email());

        assertThat(receipt.providerMessageId()).isNotBlank();
    }

    @Test
    void recordsEverySentMailInTheSharedHourlyBudget() {
        gateway.send(email());
        gateway.send(email());

        assertThat(budget.sentInLastHour()).isEqualTo(2);
    }

    @Test
    void failsFastWithoutTouchingSmtpWhenTheBulkRoomOfTheHourIsSpent() {
        for (int i = 0; i < 8; i++) {
            budget.recordSent();
        }

        assertThatThrownBy(() -> gateway.send(email())).isInstanceOf(MailHourlyLimitExceededException.class);

        verify(mailSender, never()).send(any(MimeMessage.class));
        assertThat(budget.sentInLastHour()).isEqualTo(8);
    }

    @Test
    void aPermanentSmtpFailureIsARejectionWithItsStatusCode() {
        SMTPAddressFailedException address = new SMTPAddressFailedException(null, "RCPT TO", 550, "mailbox unavailable");
        SMTPSendFailedException failed = new SMTPSendFailedException("RCPT TO", 550, "mailbox unavailable", address, null, null, null);
        doThrow(new MailSendException("failed", failed)).when(mailSender).send(any(MimeMessage.class));

        assertThatThrownBy(() -> gateway.send(email()))
                .isInstanceOfSatisfying(TransactionalEmailRejectedException.class, rejection -> assertThat(rejection.statusCode()).isEqualTo(550));
        assertThat(budget.sentInLastHour()).isZero();
    }

    @Test
    void aTemporarySmtpFailureIsARetryableDeliveryFailure() {
        SMTPSendFailedException failed = new SMTPSendFailedException("RCPT TO", 451, "try again later", null, null, null, null);
        doThrow(new MailSendException("failed", failed)).when(mailSender).send(any(MimeMessage.class));

        assertThatThrownBy(() -> gateway.send(email()))
                .isInstanceOf(TransactionalEmailDeliveryException.class)
                .isNotInstanceOf(TransactionalEmailRejectedException.class);
        assertThat(budget.sentInLastHour()).isZero();
    }

    @Test
    void anUnreachableServerIsARetryableDeliveryFailure() {
        doThrow(new MailSendException("Mail server connection failed")).when(mailSender).send(any(MimeMessage.class));

        assertThatThrownBy(() -> gateway.send(email()))
                .isInstanceOf(TransactionalEmailDeliveryException.class)
                .isNotInstanceOf(TransactionalEmailRejectedException.class);
    }

    @Test
    void rejectedCredentialsAreADeliveryFailureSoTheBreakerSeesAMisconfiguredServer() {
        doThrow(new MailAuthenticationException("535 authentication failed")).when(mailSender).send(any(MimeMessage.class));

        assertThatThrownBy(() -> gateway.send(email()))
                .isInstanceOf(TransactionalEmailDeliveryException.class)
                .isNotInstanceOf(TransactionalEmailRejectedException.class);
        assertThat(MailCircuit.countsAsProviderFailure(new TransactionalEmailDeliveryException("x", null))).isTrue();
    }

    @Test
    void usesTheUnderlyingSenderSoTheMailCircuitIsNotEnteredTwice() {
        JavaMailSender raw = mock(JavaMailSender.class);
        when(raw.createMimeMessage()).thenAnswer(call -> new MimeMessage(Session.getInstance(new Properties())));
        CircuitBreakingMailSender guarded = new CircuitBreakingMailSender(raw, null, null, budget);
        SmtpTransactionalEmailGateway viaGuarded = new SmtpTransactionalEmailGateway(guarded, budget, "a@example.com", "");

        viaGuarded.send(email());

        verify(raw).send(any(MimeMessage.class));
        assertThat(budget.sentInLastHour()).isEqualTo(1);
    }
}

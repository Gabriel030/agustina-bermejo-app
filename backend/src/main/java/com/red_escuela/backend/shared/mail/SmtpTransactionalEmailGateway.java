package com.red_escuela.backend.shared.mail;

import jakarta.mail.Address;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.eclipse.angus.mail.smtp.SMTPAddressFailedException;
import org.eclipse.angus.mail.smtp.SMTPSendFailedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.MailAuthenticationException;
import org.springframework.mail.MailException;
import org.springframework.mail.MailParseException;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import java.io.UnsupportedEncodingException;
import java.util.UUID;

@Component
@ConditionalOnProperty(prefix = "app.mail.transactional", name = "provider", havingValue = "smtp")
public class SmtpTransactionalEmailGateway implements TransactionalEmailGateway {

    private static final Logger log = LoggerFactory.getLogger(SmtpTransactionalEmailGateway.class);
    private static final String LIST_UNSUBSCRIBE_HEADER = "List-Unsubscribe";
    private static final String MESSAGE_ID_PREFIX = "smtp-";
    private static final int PERMANENT_FAILURE_FROM = 500;
    private static final int PERMANENT_FAILURE_UNTIL = 600;
    private static final int UNPARSEABLE_MESSAGE_STATUS = 400;
    private static final int UNKNOWN_SMTP_STATUS = 550;
    private static final int MAX_CAUSE_DEPTH = 10;

    private final JavaMailSender mailSender;
    private final MailHourlyBudget hourlyBudget;
    private final String senderAddress;
    private final String senderName;

    @Autowired
    public SmtpTransactionalEmailGateway(JavaMailSender mailSender, MailHourlyBudget hourlyBudget,
                                         @Value("${app.mail.from-address}") String senderAddress,
                                         @Value("${app.mail.sender-name:}") String senderName) {
        this.mailSender = mailSender instanceof CircuitBreakingMailSender guarded ? guarded.delegate() : mailSender;
        this.hourlyBudget = hourlyBudget;
        this.senderAddress = senderAddress;
        this.senderName = senderName;
    }

    @Override
    public EmailDeliveryReceipt send(TransactionalEmail email) {
        String maskedRecipient = MaskedEmailAddress.of(email.recipient());
        hourlyBudget.assertRoomForBulk();
        MimeMessage message = buildMessage(email, maskedRecipient);
        try {
            mailSender.send(message);
        } catch (MailAuthenticationException failure) {
            log.error("El servidor SMTP rechazo las credenciales para {}", maskedRecipient);
            throw new TransactionalEmailDeliveryException("El servidor SMTP rechazo las credenciales", failure);
        } catch (MailParseException | MailPreparationException failure) {
            throw new TransactionalEmailRejectedException("El mail no se pudo armar", UNPARSEABLE_MESSAGE_STATUS, failure);
        } catch (MailException failure) {
            int permanentStatus = permanentSmtpStatus(failure);
            if (permanentStatus > 0) {
                log.warn("El servidor SMTP rechazo el mail para {} status={}", maskedRecipient, permanentStatus);
                throw new TransactionalEmailRejectedException("El servidor SMTP rechazo el mail con status " + permanentStatus, permanentStatus, failure);
            }
            log.warn("El servidor SMTP no pudo enviar el mail para {} causa={}", maskedRecipient, failure.getClass().getSimpleName());
            throw new TransactionalEmailDeliveryException("El servidor SMTP no pudo enviar el mail", failure);
        }
        hourlyBudget.recordSent();
        log.info("Mail enviado por SMTP a {}", maskedRecipient);
        return new EmailDeliveryReceipt(messageIdOf(message), false);
    }

    private MimeMessage buildMessage(TransactionalEmail email, String maskedRecipient) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED, "UTF-8");
            if (senderName == null || senderName.isBlank()) {
                helper.setFrom(senderAddress);
            } else {
                helper.setFrom(senderAddress, senderName);
            }
            helper.setTo(email.recipient().value());
            helper.setSubject(email.subject());
            if (email.bodyHtml() == null || email.bodyHtml().isBlank()) {
                helper.setText(email.bodyText(), false);
            } else {
                helper.setText(email.bodyText(), email.bodyHtml());
            }
            if (email.unsubscribeUrl() != null && !email.unsubscribeUrl().isBlank()) {
                message.setHeader(LIST_UNSUBSCRIBE_HEADER, "<" + email.unsubscribeUrl() + ">");
            }
            return message;
        } catch (MessagingException | UnsupportedEncodingException | RuntimeException failure) {
            log.warn("No se pudo armar el mail para {} causa={}", maskedRecipient, failure.getClass().getSimpleName());
            throw new TransactionalEmailRejectedException("El mail no se pudo armar", UNPARSEABLE_MESSAGE_STATUS, failure);
        }
    }

    private String messageIdOf(MimeMessage message) {
        try {
            String id = message.getMessageID();
            if (id != null && !id.isBlank()) {
                return id.length() > EmailDeliveryReceipt.MAX_PROVIDER_MESSAGE_ID_LENGTH
                        ? id.substring(0, EmailDeliveryReceipt.MAX_PROVIDER_MESSAGE_ID_LENGTH)
                        : id;
            }
        } catch (MessagingException unreadable) {
            log.debug("El mail enviado no expone Message-ID");
        }
        return MESSAGE_ID_PREFIX + UUID.randomUUID();
    }

    private int permanentSmtpStatus(Throwable failure) {
        int depth = 0;
        for (Throwable cause = failure; cause != null && depth < MAX_CAUSE_DEPTH; cause = nextOf(cause), depth++) {
            int status = smtpStatusOf(cause);
            if (status >= PERMANENT_FAILURE_FROM && status < PERMANENT_FAILURE_UNTIL) {
                return status;
            }
            if (cause instanceof jakarta.mail.SendFailedException rejected && hasInvalidAddresses(rejected)) {
                return UNKNOWN_SMTP_STATUS;
            }
        }
        return 0;
    }

    private boolean hasInvalidAddresses(jakarta.mail.SendFailedException failure) {
        Address[] invalid = failure.getInvalidAddresses();
        return invalid != null && invalid.length > 0;
    }

    private int smtpStatusOf(Throwable failure) {
        if (failure instanceof SMTPSendFailedException sendFailed) {
            return sendFailed.getReturnCode();
        }
        if (failure instanceof SMTPAddressFailedException addressFailed) {
            return addressFailed.getReturnCode();
        }
        return 0;
    }

    private Throwable nextOf(Throwable failure) {
        if (failure instanceof MessagingException messaging && messaging.getNextException() != null) {
            return messaging.getNextException();
        }
        return failure.getCause();
    }
}

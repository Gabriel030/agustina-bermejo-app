package com.red_escuela.backend.testsupport.system;

import com.red_escuela.backend.shared.mail.EmailService;
import com.red_escuela.backend.shared.mail.MailRecipient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Base64;

@TestConfiguration(proxyBeanMethods = false)
public class SystemTestE2eSupportConfiguration {

    private static final String MAIL_OUTBOX_VARIABLE = "SYSTEM_TEST_MAIL_OUTBOX";
    private static final String DATABASE_FILE_VARIABLE = "SYSTEM_TEST_DATABASE_FILE";
    private static final String JDBC_PREFIX = "jdbc:";

    @Bean
    @Primary
    EmailService outboxEmailService() {
        return new OutboxEmailService(System.getenv(MAIL_OUTBOX_VARIABLE));
    }

    @Bean
    ApplicationRunner databaseConnectionPublisher(
            @Value("${spring.datasource.url}") String jdbcUrl,
            @Value("${spring.datasource.username}") String username,
            @Value("${spring.datasource.password}") String password) {
        return arguments -> {
            String target = System.getenv(DATABASE_FILE_VARIABLE);
            if (target == null) {
                return;
            }
            URI uri = URI.create(jdbcUrl.substring(JDBC_PREFIX.length()));
            String connection = "postgresql://" + username + ":" + password + "@" + uri.getHost() + ":" + uri.getPort() + uri.getPath();
            write(Path.of(target), connection, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        };
    }

    private record OutboxEmailService(String outbox) implements EmailService {

        @Override
        public void sendEmailVerification(MailRecipient recipient, String institutionName, String verificationLink) {
            if (outbox == null) {
                return;
            }
            String body = Base64.getEncoder().encodeToString(verificationLink.getBytes(StandardCharsets.UTF_8));
            append(Path.of(outbox), recipient.email() + "\t" + body + System.lineSeparator());
        }

        @Override
        public void sendTemporaryCredentials(MailRecipient recipient, String institutionName, String loginLink, String temporaryPassword, long validityHours) {
        }

        @Override
        public void sendPasswordResetCode(MailRecipient recipient, String institutionName, String code) {
        }

        @Override
        public void sendEmailChangeVerification(String recipientName, String newEmail, String verificationLink) {
        }

        @Override
        public void sendPasswordResetLockoutNotice(String recipientName, String email) {
        }

        @Override
        public void sendGuardianLegalConfirmation(String guardianName, String guardianEmail, String minorFirstName, String institutionName, String confirmationLink) {
        }

        @Override
        public void sendEmailChangeOwnerApproval(String recipientName, String currentEmail, String requestedEmail, String approvalLink, String cancellationLink) {
        }

        @Override
        public void sendEmailChangeNotice(String recipientName, String previousEmail, String newEmail, String cancellationLink) {
        }

        @Override
        public void sendEmailChangedNotice(String recipientName, String previousEmail, String newEmail) {
        }

        private static synchronized void append(Path target, String line) {
            write(target, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }
    }

    private static void write(Path target, String content, StandardOpenOption... options) {
        try {
            Files.writeString(target, content, StandardCharsets.UTF_8, options);
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
    }
}

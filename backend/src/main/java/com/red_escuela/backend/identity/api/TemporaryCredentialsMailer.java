package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.repository.InstitutionRepository;
import com.red_escuela.backend.shared.mail.EmailService;
import com.red_escuela.backend.shared.mail.MailRecipient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Component
class TemporaryCredentialsMailer {
    private static final Logger log = LoggerFactory.getLogger(TemporaryCredentialsMailer.class);
    private static final String LOGIN_PATH = "/login";
    private static final String DEFAULT_INSTITUTION_NAME = "Red Escuela";

    private final EmailService emailService;
    private final InstitutionRepository institutionRepository;
    private final String loginLink;

    TemporaryCredentialsMailer(EmailService emailService, InstitutionRepository institutionRepository,
                               @Value("${app.frontend.base-url}") String frontendBaseUrl) {
        this.emailService = emailService;
        this.institutionRepository = institutionRepository;
        this.loginLink = frontendBaseUrl.replaceAll("/+$", "") + LOGIN_PATH;
    }

    void sendAfterCommit(Long personId, String recipientName, String email, String temporaryPassword,
                         long validityHours) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send(personId, recipientName, email, temporaryPassword, validityHours);
                }
            });
            return;
        }
        send(personId, recipientName, email, temporaryPassword, validityHours);
    }

    private String institutionName() {
        return institutionRepository.findAll().stream().findFirst().map(Institution::getName).orElse(DEFAULT_INSTITUTION_NAME);
    }

    private void send(Long personId, String recipientName, String email, String temporaryPassword,
                      long validityHours) {
        try {
            emailService.sendTemporaryCredentials(new MailRecipient(personId, recipientName, email),
                    institutionName(), loginLink, temporaryPassword, validityHours);
        } catch (RuntimeException e) {
            log.warn("Temporary credentials email not delivered: personId={}, errorType={}", personId, e.getClass().getSimpleName());
        }
    }
}

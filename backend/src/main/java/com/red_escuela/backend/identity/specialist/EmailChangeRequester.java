package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.ContactChangeType;
import com.red_escuela.backend.identity.entity.EmailVerificationToken;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.exception.EmailAlreadyExistsException;
import com.red_escuela.backend.identity.exception.EmailChangeNeedsOwnerEmailException;
import com.red_escuela.backend.identity.exception.EmailChangePendingByOwnerException;
import com.red_escuela.backend.identity.exception.StaffPasswordResetBlockedException;
import com.red_escuela.backend.identity.repository.EmailVerificationTokenRepository;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.util.TokenHashUtil;
import com.red_escuela.backend.shared.domain.EmailAddress;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.Base64;

@Service
public class EmailChangeRequester {

    static final long EXPIRATION_HOURS = 48;

    private final PersonRepository personRepository;
    private final EmailVerificationTokenRepository tokenRepository;
    private final ContactChangeRecorder contactChangeRecorder;
    private final ApplicationEventPublisher eventPublisher;
    private final OwnReauthenticator ownReauthenticator;
    private final CurrentPersonService currentPersonService;
    private final PublicPasswordResetBlockPolicy publicPasswordResetBlockPolicy;
    private final String frontendBaseUrl;
    private final SecureRandom secureRandom = new SecureRandom();

    public EmailChangeRequester(PersonRepository personRepository, EmailVerificationTokenRepository tokenRepository,
                                ContactChangeRecorder contactChangeRecorder, ApplicationEventPublisher eventPublisher,
                                OwnReauthenticator ownReauthenticator, CurrentPersonService currentPersonService,
                                PublicPasswordResetBlockPolicy publicPasswordResetBlockPolicy,
                                @Value("${app.frontend.base-url}") String frontendBaseUrl) {
        this.personRepository = personRepository;
        this.tokenRepository = tokenRepository;
        this.contactChangeRecorder = contactChangeRecorder;
        this.eventPublisher = eventPublisher;
        this.ownReauthenticator = ownReauthenticator;
        this.currentPersonService = currentPersonService;
        this.publicPasswordResetBlockPolicy = publicPasswordResetBlockPolicy;
        this.frontendBaseUrl = frontendBaseUrl;
    }

    public void requestOwnChange(Person person, String requestedEmail, String currentPassword, String googleIdToken) {
        if (isDifferentFromCurrent(person, requestedEmail)) {
            ownReauthenticator.requireReauthenticated(person, currentPassword, googleIdToken);
            requestChange(person, person.getId(), requestedEmail);
        }
    }

    public void requestStaffChange(Person target, String requestedEmail) {
        if (isDifferentFromCurrent(target, requestedEmail)) {
            requireNoPendingChangeStartedByOwner(target);
            requireOwnerHasCurrentEmail(target);
            requestChange(target, currentPersonService.resolveCurrentPerson().getId(), requestedEmail, true);
        }
    }

    public void requireNoEmailChangeInFlight(Person person) {
        if (publicPasswordResetBlockPolicy.emailChangeInFlight(person)) {
            throw new StaffPasswordResetBlockedException(person.getId());
        }
    }

    private void requireOwnerHasCurrentEmail(Person target) {
        if (target.getEmail() == null) {
            throw new EmailChangeNeedsOwnerEmailException(target.getId());
        }
    }

    private void requireNoPendingChangeStartedByOwner(Person target) {
        boolean pending = tokenRepository.existsByPersonAndNewEmailIsNotNullAndExpiresAtAfter(target,
                ApplicationTime.now());
        if (pending && contactChangeRecorder.lastEmailChangeRequesterId(target.getId())
                .filter(target.getId()::equals).isPresent()) {
            throw new EmailChangePendingByOwnerException(target.getId());
        }
    }

    boolean isDifferentFromCurrent(Person person, String requestedEmail) {
        return person.getEmail() == null || !person.getEmail().equals(EmailAddress.of(requestedEmail));
    }

    void requestChange(Person person, Long actorPersonId, String requestedEmail) {
        requestChange(person, actorPersonId, requestedEmail, false);
    }

    private void requestChange(Person person, Long actorPersonId, String requestedEmail, boolean awaitingOwnerApproval) {
        EmailAddress newEmail = EmailAddress.of(requestedEmail);
        personRepository.findByEmail(newEmail)
                .filter(owner -> !owner.getId().equals(person.getId()))
                .ifPresent(owner -> {
                    throw new EmailAlreadyExistsException(requestedEmail);
                });
        if (tokenRepository.existsByNewEmailAndPersonNot(newEmail.value(), person)) {
            throw new EmailAlreadyExistsException(requestedEmail);
        }

        tokenRepository.deleteByPerson(person);
        String clearToken = newClearToken();
        String clearCancelToken = newClearToken();
        EmailVerificationToken token = new EmailVerificationToken();
        token.setPerson(person);
        token.setNewEmail(newEmail.value());
        token.setTokenHash(TokenHashUtil.sha256Hex(clearToken));
        token.setCancelTokenHash(TokenHashUtil.sha256Hex(clearCancelToken));
        token.setExpiresAt(ApplicationTime.now().plusHours(EXPIRATION_HOURS));
        token.setAwaitingOwnerApproval(awaitingOwnerApproval);
        tokenRepository.save(token);

        String previousEmail = person.emailValue();
        contactChangeRecorder.recordChange(person.getId(), actorPersonId, ContactChangeType.EMAIL_CHANGE_REQUESTED,
                previousEmail, newEmail.value());
        if (awaitingOwnerApproval) {
            eventPublisher.publishEvent(EmailChangeOwnerApprovalRequestedEvent.requestedFor(person.getId(), previousEmail,
                    newEmail.value(), linkTo("/revisar-cambio-email", clearCancelToken), linkTo("/cancelar-cambio-email", clearCancelToken)));
            return;
        }
        eventPublisher.publishEvent(EmailChangeRequestedEvent.requestedFor(person.getId(), previousEmail,
                newEmail.value(), frontendBaseUrl + "/verificar-email?token=" + clearToken,
                frontendBaseUrl + "/cancelar-cambio-email?token=" + clearCancelToken));
    }

    private String linkTo(String path, String clearToken) {
        return frontendBaseUrl + path + "?token=" + clearToken;
    }

    private String newClearToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}

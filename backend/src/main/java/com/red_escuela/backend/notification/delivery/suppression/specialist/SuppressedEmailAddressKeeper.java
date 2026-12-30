package com.red_escuela.backend.notification.delivery.suppression.specialist;

import com.red_escuela.backend.notification.delivery.domain.EmailDeliveryEventType;
import com.red_escuela.backend.notification.delivery.suppression.repository.SuppressedEmailAddressRepository;
import com.red_escuela.backend.shared.domain.EmailAddress;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class SuppressedEmailAddressKeeper {

    private final SuppressedEmailAddressRepository repository;

    public SuppressedEmailAddressKeeper(SuppressedEmailAddressRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public boolean suppressAddress(String email, EmailDeliveryEventType reason, Instant suppressedAt) {
        String normalized = EmailAddress.of(email).value();
        return repository.insertIfAbsent(normalized, reason.name(), suppressedAt) > 0;
    }

    @Transactional(readOnly = true)
    public Set<String> findSuppressedAmong(Collection<String> emails) {
        Set<String> normalized = emails.stream().map(email -> email.strip().toLowerCase(Locale.ROOT)).collect(Collectors.toSet());
        if (normalized.isEmpty()) {
            return Set.of();
        }
        return repository.findSuppressedEmails(normalized);
    }
}

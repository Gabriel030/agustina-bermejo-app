package com.red_escuela.backend.billing.authorization.service;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.red_escuela.backend.billing.authorization.domain.AuthorizationRequest;
import com.red_escuela.backend.billing.authorization.repository.AuthorizationRequestRepository;
import com.red_escuela.backend.billing.events.AuthorizationRequestedEvent;
import com.red_escuela.backend.billing.operation.AuthorizationRequestPort;
import com.red_escuela.backend.billing.operation.AuthorizationRequestObservers;
import com.red_escuela.backend.billing.operation.AuthorizationPermission;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

@Component
public class AuthorizationRequestOpener implements AuthorizationRequestPort {
    private final AuthorizationRequestRepository repository;
    private final CurrentActorFinder currentActorFinder;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final AuthorizationRequestObservers observers;
    private final Clock clock;

    public AuthorizationRequestOpener(AuthorizationRequestRepository repository, CurrentActorFinder currentActorFinder,
                                      ObjectMapper objectMapper, ApplicationEventPublisher eventPublisher, AuthorizationRequestObservers observers, Clock clock) {
        this.repository = repository;
        this.currentActorFinder = currentActorFinder;
        this.objectMapper = objectMapper;
        this.eventPublisher = eventPublisher;
        this.observers = observers;
        this.clock = clock;
    }

    @Override
    @Transactional
    public Long openAuthorizationRequest(BillingOperationType type, Object context, AuthorizationPermission requiredPermission, String reason, LocalDate expiresOn) {
        AuthorizationRequest request = repository.save(AuthorizationRequest.open(type, serialize(context), requiredPermission, reason,
                currentActorFinder.currentPersonId(), expiresOn, Instant.now(clock)));
        eventPublisher.publishEvent(AuthorizationRequestedEvent.requestedFor(request.getId(), type.name(), requiredPermission.code(), reason,
                request.getRequestedByPersonId()));
        observers.afterOpened(request.getId(), type, context);
        return request.getId();
    }

    private String serialize(Object context) {
        try {
            return objectMapper.writeValueAsString(context);
        } catch (JacksonException e) {
            throw new IllegalStateException("Operation context cannot be serialized for an authorization request", e);
        }
    }
}

package com.red_escuela.backend.billing.authorization.service;

import com.red_escuela.backend.billing.authorization.domain.AuthorizationRequest;
import com.red_escuela.backend.billing.authorization.domain.FoundAuthorizationRequest;
import com.red_escuela.backend.billing.authorization.repository.AuthorizationRequestRepository;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Map;

@Component
public class AuthorizationRequestFinder {
    private final AuthorizationRequestRepository requests;
    private final ObjectMapper objectMapper;

    public AuthorizationRequestFinder(AuthorizationRequestRepository requests, ObjectMapper objectMapper) {
        this.requests = requests;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<FoundAuthorizationRequest> findNewestFirstByPayloadFields(BillingOperationType type, Map<String, Object> payloadFields) {
        return requests.findByOperationTypeAndPayloadContaining(type.name(), serialize(payloadFields)).stream().map(AuthorizationRequestFinder::toFound).toList();
    }

    private static FoundAuthorizationRequest toFound(AuthorizationRequest request) {
        return new FoundAuthorizationRequest(request.getId(), request.getStatus(), request.getRequestedAt(), request.getDecidedAt(), request.getDecisionReason());
    }

    private String serialize(Map<String, Object> payloadFields) {
        try {
            return objectMapper.writeValueAsString(payloadFields);
        } catch (JacksonException e) {
            throw new IllegalStateException("Payload fields cannot be serialized to look up authorization requests", e);
        }
    }
}

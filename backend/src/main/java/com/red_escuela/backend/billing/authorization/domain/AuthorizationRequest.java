package com.red_escuela.backend.billing.authorization.domain;

import com.red_escuela.backend.billing.operation.AuthorizationPermission;
import com.red_escuela.backend.billing.operation.BillingOperationType;
import com.red_escuela.backend.shared.domain.statemachine.StatusChangeActor;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "authorization_request")
public class AuthorizationRequest {
    private static final String EXPIRATION_PROCESS = "AuthorizationRequestExpiration";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "operation_type", nullable = false)
    private BillingOperationType operationType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "operation_payload", nullable = false, columnDefinition = "jsonb")
    private String operationPayload;

    @Column(name = "required_permission", nullable = false)
    private String requiredPermission;

    @Column(name = "reason", nullable = false)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private AuthorizationRequestStatus status;

    @Column(name = "requested_by_id", nullable = false)
    private Long requestedByPersonId;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;

    @Column(name = "decided_by_id")
    private Long decidedByPersonId;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "decision_reason")
    private String decisionReason;

    @Column(name = "expires_on")
    private LocalDate expiresOn;

    @Enumerated(EnumType.STRING)
    @Column(name = "resume_outcome")
    private AuthorizationResumeOutcome resumeOutcome;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @OneToMany(mappedBy = "authorizationRequest", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id asc")
    private List<AuthorizationRequestStatusChange> statusChanges = new ArrayList<>();

    public static AuthorizationRequest open(BillingOperationType operationType, String operationPayload, AuthorizationPermission requiredPermission,
                                            String reason, Long requestedByPersonId, LocalDate expiresOn, Instant now) {
        AuthorizationRequest request = new AuthorizationRequest();
        request.operationType = operationType;
        request.operationPayload = operationPayload;
        request.requiredPermission = requiredPermission.code();
        request.reason = reason;
        request.requestedByPersonId = requestedByPersonId;
        request.requestedAt = now;
        request.expiresOn = expiresOn;
        request.moveTo(AuthorizationRequestEvent.OPEN, StatusChangeActor.ofPerson(requestedByPersonId), now, reason);
        return request;
    }

    public void approve(Long deciderPersonId, String decisionReason, Instant now) {
        decide(AuthorizationRequestEvent.APPROVE, deciderPersonId, decisionReason, now);
    }

    public void reject(Long deciderPersonId, String decisionReason, Instant now) {
        decide(AuthorizationRequestEvent.REJECT, deciderPersonId, decisionReason, now);
    }

    public void withdraw(Long requesterPersonId, Instant now) {
        decide(AuthorizationRequestEvent.WITHDRAW, requesterPersonId, null, now);
    }

    public void expire(Instant now) {
        moveTo(AuthorizationRequestEvent.EXPIRE, StatusChangeActor.ofProcess(EXPIRATION_PROCESS), now, null);
        this.decidedAt = now;
    }

    public void recordResumeOutcome(AuthorizationResumeOutcome outcome) {
        if (status != AuthorizationRequestStatus.APPROVED || resumeOutcome != null) {
            throw new IllegalStateException("Resume outcome can be recorded once, on an approved request");
        }
        this.resumeOutcome = outcome;
    }

    public boolean isPending() {
        return status == AuthorizationRequestStatus.PENDING;
    }

    public List<AuthorizationRequestStatusChange> getStatusChanges() {
        return List.copyOf(statusChanges);
    }

    private void decide(AuthorizationRequestEvent event, Long deciderPersonId, String reason, Instant now) {
        moveTo(event, StatusChangeActor.ofPerson(deciderPersonId), now, reason);
        this.decidedByPersonId = deciderPersonId;
        this.decidedAt = now;
        this.decisionReason = reason;
    }

    private void moveTo(AuthorizationRequestEvent event, StatusChangeActor actor, Instant now, String reason) {
        AuthorizationRequestStatus target = AuthorizationRequestStateMachine.findTargetStateFor(status, event)
                .orElseThrow(() -> new IllegalAuthorizationRequestTransitionException(status, event));
        statusChanges.add(new AuthorizationRequestStatusChange(this, status, target, event, actor, now, reason));
        this.status = target;
    }
}

package com.red_escuela.backend.billing.debtblock.domain;

import com.red_escuela.backend.billing.authorization.domain.FoundAuthorizationRequest;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public record DebtBlockExceptionRequestState(DebtBlockExceptionRequestStatus status, Instant requestedAt, LocalDateTime expiresAt, String decisionReason) {

    private static final DebtBlockExceptionRequestState NONE = new DebtBlockExceptionRequestState(DebtBlockExceptionRequestStatus.NONE, null, null, null);

    public static DebtBlockExceptionRequestState resolve(List<DebtBlockException> exceptions, List<FoundAuthorizationRequest> requests, LocalDateTime now, ZoneId zone) {
        Optional<DebtBlockException> inEffect = exceptions.stream().filter(exception -> exception.isInEffectAt(now)).findFirst();
        if (inEffect.isPresent()) {
            return new DebtBlockExceptionRequestState(DebtBlockExceptionRequestStatus.APPROVED, null, inEffect.get().getExpiresAt(), null);
        }
        Optional<FoundAuthorizationRequest> pending = requests.stream().filter(FoundAuthorizationRequest::isPending).max(Comparator.comparing(FoundAuthorizationRequest::requestedAt));
        if (pending.isPresent()) {
            return new DebtBlockExceptionRequestState(DebtBlockExceptionRequestStatus.PENDING, pending.get().requestedAt(), null, null);
        }
        Optional<DebtBlockException> lapsed = exceptions.stream().filter(exception -> exception.isLapsedAt(now)).max(Comparator.comparing(DebtBlockException::getGrantedAt));
        Optional<FoundAuthorizationRequest> rejected = requests.stream().filter(FoundAuthorizationRequest::isRejected).max(Comparator.comparing(FoundAuthorizationRequest::decidedAt));
        if (rejected.isPresent() && !isLapsedAfter(lapsed, rejected.get(), zone)) {
            return new DebtBlockExceptionRequestState(DebtBlockExceptionRequestStatus.REJECTED, rejected.get().requestedAt(), null, rejected.get().decisionReason());
        }
        if (lapsed.isPresent()) {
            return new DebtBlockExceptionRequestState(DebtBlockExceptionRequestStatus.EXPIRED, null, lapsed.get().getExpiresAt(), null);
        }
        return NONE;
    }

    private static boolean isLapsedAfter(Optional<DebtBlockException> lapsed, FoundAuthorizationRequest rejected, ZoneId zone) {
        return lapsed.isPresent() && lapsed.get().getGrantedAt().atZone(zone).toInstant().isAfter(rejected.decidedAt());
    }
}

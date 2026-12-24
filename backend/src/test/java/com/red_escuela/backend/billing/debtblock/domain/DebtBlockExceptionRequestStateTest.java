package com.red_escuela.backend.billing.debtblock.domain;

import com.red_escuela.backend.billing.authorization.domain.AuthorizationRequestStatus;
import com.red_escuela.backend.billing.authorization.domain.FoundAuthorizationRequest;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("D-559")
class DebtBlockExceptionRequestStateTest {

    private static final ZoneId ZONE = ZoneOffset.UTC;
    private static final LocalDateTime NOW = LocalDateTime.of(2027, 5, 10, 12, 0);
    private static final LocalDateTime TERM_END = LocalDateTime.of(2027, 7, 31, 23, 59);
    private static final Instant REQUESTED_AT = Instant.parse("2027-05-09T10:00:00Z");

    private static DebtBlockException exceptionGrantedAt(LocalDateTime grantedAt, LocalDateTime expiresAt) {
        return DebtBlockException.grant(1L, DebtBlockContext.FINAL_EXAM, 7L, expiresAt, "Plan de pagos", grantedAt, 2L, false);
    }

    private static FoundAuthorizationRequest request(AuthorizationRequestStatus status, Instant decidedAt, String decisionReason) {
        return new FoundAuthorizationRequest(1L, status, REQUESTED_AT, decidedAt, decisionReason);
    }

    private static DebtBlockExceptionRequestState resolve(List<DebtBlockException> exceptions, List<FoundAuthorizationRequest> requests) {
        return DebtBlockExceptionRequestState.resolve(exceptions, requests, NOW, ZONE);
    }

    @Test
    void withoutRequestsNorExceptionsTheStateIsNone() {
        assertThat(resolve(List.of(), List.of()).status()).isEqualTo(DebtBlockExceptionRequestStatus.NONE);
    }

    @Test
    void pendingRequestShowsWhenItWasRequested() {
        DebtBlockExceptionRequestState state = resolve(List.of(), List.of(request(AuthorizationRequestStatus.PENDING, null, null)));

        assertThat(state.status()).isEqualTo(DebtBlockExceptionRequestStatus.PENDING);
        assertThat(state.requestedAt()).isEqualTo(REQUESTED_AT);
    }

    @Test
    void exceptionInEffectShowsApprovedWithItsExpiryEvenIfARequestIsStillPending() {
        DebtBlockException inEffect = exceptionGrantedAt(NOW.minusDays(1), TERM_END);

        DebtBlockExceptionRequestState state = resolve(List.of(inEffect), List.of(request(AuthorizationRequestStatus.PENDING, null, null)));

        assertThat(state.status()).isEqualTo(DebtBlockExceptionRequestStatus.APPROVED);
        assertThat(state.expiresAt()).isEqualTo(TERM_END);
    }

    @Test
    void rejectedRequestShowsTheDirectorsReason() {
        DebtBlockExceptionRequestState state = resolve(List.of(), List.of(request(AuthorizationRequestStatus.REJECTED, REQUESTED_AT.plusSeconds(60), "Sin plan de pagos")));

        assertThat(state.status()).isEqualTo(DebtBlockExceptionRequestStatus.REJECTED);
        assertThat(state.decisionReason()).isEqualTo("Sin plan de pagos");
    }

    @Test
    void exceptionPastItsExpiryShowsExpired() {
        DebtBlockException lapsed = exceptionGrantedAt(NOW.minusMonths(3), NOW.minusDays(1));

        assertThat(resolve(List.of(lapsed), List.of()).status()).isEqualTo(DebtBlockExceptionRequestStatus.EXPIRED);
    }

    @Test
    void exceptionMarkedAsExpiredByTheJobShowsExpired() {
        DebtBlockException lapsed = exceptionGrantedAt(NOW.minusMonths(3), TERM_END);
        lapsed.expire(NOW.minusDays(1));

        assertThat(resolve(List.of(lapsed), List.of()).status()).isEqualTo(DebtBlockExceptionRequestStatus.EXPIRED);
    }

    @Test
    void revokedExceptionShowsNone() {
        DebtBlockException revoked = exceptionGrantedAt(NOW.minusDays(3), TERM_END);
        revoked.revoke("Pagó", NOW.minusDays(1), 3L);

        assertThat(resolve(List.of(revoked), List.of()).status()).isEqualTo(DebtBlockExceptionRequestStatus.NONE);
    }

    @Test
    void rejectionNewerThanTheLapsedExceptionShowsRejected() {
        DebtBlockException lapsed = exceptionGrantedAt(NOW.minusMonths(3), NOW.minusDays(10));
        FoundAuthorizationRequest rejected = request(AuthorizationRequestStatus.REJECTED, NOW.minusDays(2).toInstant(ZoneOffset.UTC), "Todavía debe");

        assertThat(resolve(List.of(lapsed), List.of(rejected)).status()).isEqualTo(DebtBlockExceptionRequestStatus.REJECTED);
    }

    @Test
    void lapsedExceptionNewerThanTheRejectionShowsExpired() {
        DebtBlockException lapsed = exceptionGrantedAt(NOW.minusDays(5), NOW.minusDays(1));
        FoundAuthorizationRequest rejected = request(AuthorizationRequestStatus.REJECTED, NOW.minusMonths(2).toInstant(ZoneOffset.UTC), "Antes no");

        assertThat(resolve(List.of(lapsed), List.of(rejected)).status()).isEqualTo(DebtBlockExceptionRequestStatus.EXPIRED);
    }

    @Test
    void withdrawnOrApprovedRequestsWithoutAnExceptionShowNone() {
        List<FoundAuthorizationRequest> requests = List.of(request(AuthorizationRequestStatus.WITHDRAWN, REQUESTED_AT, null),
                request(AuthorizationRequestStatus.APPROVED, REQUESTED_AT, "ok"));

        assertThat(resolve(List.of(), requests).status()).isEqualTo(DebtBlockExceptionRequestStatus.NONE);
    }
}

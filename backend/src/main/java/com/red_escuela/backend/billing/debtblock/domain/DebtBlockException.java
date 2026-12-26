package com.red_escuela.backend.billing.debtblock.domain;

import com.red_escuela.backend.shared.module.DebtBlockContext;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "debt_block_exception")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DebtBlockException {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "context", nullable = false, length = 30)
    private DebtBlockContext context;

    @Column(name = "term_id")
    private Long termId;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @Column(name = "expired_at")
    private LocalDateTime expiredAt;

    @Column(name = "granted_by_director", nullable = false)
    private boolean grantedByDirector;

    @Column(name = "reason", nullable = false, length = 500)
    private String reason;

    @Column(name = "granted_at", nullable = false)
    private LocalDateTime grantedAt;

    @Column(name = "granted_by_id")
    private Long grantedById;

    @Column(name = "revoked_at")
    private LocalDateTime revokedAt;

    @Column(name = "revoked_by_id")
    private Long revokedById;

    @Column(name = "revoke_reason", length = 500)
    private String revokeReason;

    public static DebtBlockException grant(Long studentId, DebtBlockContext context, Long termId, LocalDateTime expiresAt, String reason, LocalDateTime grantedAt,
                                           Long actorPersonId, boolean grantedByDirector) {
        DebtBlockException exception = new DebtBlockException();
        exception.studentId = studentId;
        exception.context = context;
        exception.termId = termId;
        exception.expiresAt = expiresAt;
        exception.reason = reason;
        exception.grantedAt = grantedAt;
        exception.grantedById = actorPersonId;
        exception.grantedByDirector = grantedByDirector;
        return exception;
    }

    public boolean isActive() {
        return revokedAt == null && expiredAt == null;
    }

    public boolean isInEffectAt(LocalDateTime moment) {
        return isActive() && expiresAt != null && expiresAt.isAfter(moment);
    }

    public boolean isLapsedAt(LocalDateTime moment) {
        return revokedAt == null && (expiredAt != null || (expiresAt != null && !expiresAt.isAfter(moment)));
    }

    public boolean isDueToExpireAt(LocalDateTime moment) {
        return isActive() && expiresAt != null && !expiresAt.isAfter(moment);
    }

    public void expire(LocalDateTime moment) {
        this.expiredAt = moment;
    }

    public void revoke(String reason, LocalDateTime revokedAt, Long actorPersonId) {
        this.revokeReason = reason;
        this.revokedAt = revokedAt;
        this.revokedById = actorPersonId;
    }
}

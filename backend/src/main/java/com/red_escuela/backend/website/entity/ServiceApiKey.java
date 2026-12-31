package com.red_escuela.backend.website.entity;

import com.red_escuela.backend.website.domain.ServiceKeyScope;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.time.Period;

@Entity
@Table(name = "service_api_key")
@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ServiceApiKey {

    private static final Period VALIDITY = Period.ofYears(1);
    private static final Period EXPIRY_WARNING = Period.ofDays(30);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "key_id", nullable = false, unique = true, length = 32)
    private String keyId;

    @Column(name = "secret_hash", nullable = false, length = 64)
    private String secretHash;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ServiceKeyScope scope;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "created_by_id", nullable = false)
    private Long createdById;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "revoked_at")
    private LocalDateTime revokedAt;

    @Column(name = "last_used_at")
    private LocalDateTime lastUsedAt;

    public static ServiceApiKey issue(String keyId, String secretHash, String name, ServiceKeyScope scope,
                                      Long createdById, LocalDateTime now) {
        return ServiceApiKey.builder()
                .keyId(keyId)
                .secretHash(secretHash)
                .name(name)
                .scope(scope)
                .createdById(createdById)
                .createdAt(now)
                .expiresAt(now.plus(VALIDITY))
                .build();
    }

    public boolean isActiveAt(LocalDateTime moment) {
        return revokedAt == null && expiresAt.isAfter(moment);
    }

    public boolean expiresSoonAt(LocalDateTime moment) {
        return isActiveAt(moment) && !expiresAt.isAfter(moment.plus(EXPIRY_WARNING));
    }

    public void revoke(LocalDateTime moment) {
        this.revokedAt = moment;
    }
}

package com.red_escuela.backend.platform.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "platform_institute_credential")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlatformInstituteCredential {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "institute_id", nullable = false)
    private Long instituteId;

    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "created_by_id", nullable = false)
    private Long createdById;

    @Column(name = "revoked_at")
    private LocalDateTime revokedAt;

    public static PlatformInstituteCredential issue(Long instituteId, String tokenHash, LocalDateTime createdAt, Long createdById) {
        PlatformInstituteCredential credential = new PlatformInstituteCredential();
        credential.instituteId = instituteId;
        credential.tokenHash = tokenHash;
        credential.createdAt = createdAt;
        credential.createdById = createdById;
        return credential;
    }

    public void revoke(LocalDateTime revokedAt) {
        this.revokedAt = revokedAt;
    }
}

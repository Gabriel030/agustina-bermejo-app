package com.red_escuela.backend.identity.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "person_passkey_handle")
public class PersonPasskeyHandle {
    @Id
    @Column(name = "person_id")
    private Long personId;

    @Column(name = "user_handle", nullable = false, unique = true, columnDefinition = "bytea")
    private byte[] userHandle;

    @Column(name = "require_mfa_code", nullable = false)
    private boolean requireMfaCode;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "last_password_login_at", nullable = false)
    private LocalDateTime lastPasswordLoginAt;
}

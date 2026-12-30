package com.red_escuela.backend.identity.dto;

import java.util.List;
import com.red_escuela.backend.identity.entity.AccountStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import com.red_escuela.backend.identity.entity.AuthProvider;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.DocumentType;
import com.red_escuela.backend.shared.time.ApplicationTime;

import java.time.LocalDateTime;

public record StaffRecordResponse(
        Long id,
        String nombre,
        String apellido,
        String dni,
        DocumentType documentType,
        String username,
        String email,
        @Schema(nullable = true) String telefono,
        List<String> roles,
        String status,
        @Schema(nullable = true) AddressResponse domicilio,
        Boolean emailVerified,
        AuthProvider authProvider,
        @Schema(nullable = true) LocalDateTime lockedUntil,
        @Schema(nullable = true) Integer failedLoginAttempts,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) AccountStatus accountStatus
) {
    public static StaffRecordResponse from(Person person, List<String> roles, boolean includeFailedLoginAttempts) {
        return new StaffRecordResponse(
                person.getId(),
                person.getName(),
                person.getLastname(),
                person.getDni(),
                person.getDocumentType(),
                person.getUsername(),
                person.emailValue(),
                person.getPhoneNumber(),
                roles,
                person.getStatus() == null ? null : person.getStatus().name(),
                person.getAddress() == null ? null : AddressResponse.from(person.getAddress()),
                person.getEmailVerified(),
                person.getAuthProvider(),
                activeLockedUntil(person),
                includeFailedLoginAttempts ? person.getFailedLoginAttempts() : null,
                person.accountStatus(ApplicationTime.now())
        );
    }

    private static LocalDateTime activeLockedUntil(Person person) {
        LocalDateTime lockedUntil = person.getLockedUntil();
        return lockedUntil != null && lockedUntil.isAfter(ApplicationTime.now()) ? lockedUntil : null;
    }
}

package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.entity.AccountStatus;
import com.red_escuela.backend.shared.time.ApplicationTime;
import io.swagger.v3.oas.annotations.media.Schema;
import com.red_escuela.backend.identity.entity.Person;

import java.time.LocalDateTime;

public record StaffResponse(
        Long id, String nombre, String apellido, String dni,
        String username, String email, @Schema(nullable = true) String telefono, String role, String status,
        @Schema(nullable = true, description = "Fecha de alta de la cuenta; null en cuentas anteriores a que se registrara") LocalDateTime createdAt,
        @Schema(nullable = true, description = "Aproximado: creación de la sesión más reciente (renovación de sesión, no cada visita); solo se informa en GET /staff; null si nunca inició sesión") LocalDateTime lastAccessAt,
        @Schema(requiredMode = Schema.RequiredMode.NOT_REQUIRED) AccountStatus accountStatus) {
    public static StaffResponse from(Person person, String role) {
        return from(person, role, null);
    }

    public static StaffResponse from(Person person, String role, LocalDateTime lastAccessAt) {
        return new StaffResponse(
                person.getId(),
                person.getName(),
                person.getLastname(),
                person.getDni(),
                person.getUsername(),
                person.emailValue(),
                person.getPhoneNumber(),
                role,
                person.getStatus() == null ? null : person.getStatus().name(),
                person.getCreatedAt(),
                lastAccessAt,
                person.accountStatus(ApplicationTime.now()));
    }
}

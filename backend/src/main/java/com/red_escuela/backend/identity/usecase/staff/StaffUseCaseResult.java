package com.red_escuela.backend.identity.usecase.staff;

import com.red_escuela.backend.identity.entity.Person;

import java.time.LocalDateTime;

public record StaffUseCaseResult(Person person, String role, LocalDateTime lastAccessAt) {

    public StaffUseCaseResult(Person person, String role) {
        this(person, role, null);
    }
}

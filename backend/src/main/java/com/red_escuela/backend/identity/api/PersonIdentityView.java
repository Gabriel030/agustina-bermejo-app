package com.red_escuela.backend.identity.api;

public record PersonIdentityView(Long personId, Long studentId, String name, String lastname, String dni, String email) {

    public String fullName() {
        return name + " " + lastname;
    }
}

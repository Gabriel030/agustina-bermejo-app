package com.red_escuela.backend.identity.api;

import java.time.LocalDateTime;

public record IssuedStudentTemporaryCredentials(Long personId, String name, String email, String temporaryPassword,
                                                LocalDateTime expiresAt) {

    @Override
    public String toString() {
        return "IssuedStudentTemporaryCredentials[personId=" + personId + "]";
    }
}

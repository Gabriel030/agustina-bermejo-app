package com.red_escuela.backend.enrollment.dto;

import java.time.LocalDateTime;

public record InformativeSessionRegistrantResponse(Long id, String displayName, String email, LocalDateTime registeredAt,
                                                   boolean emailVerified, LocalDateTime nextResendAt) {
}

package com.red_escuela.backend.enrollment.dto;

import java.time.LocalDateTime;

public record InformativeSessionRegistrantResponse(String displayName, String email, LocalDateTime registeredAt) {
}

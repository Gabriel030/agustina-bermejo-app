package com.red_escuela.backend.identity.usecase.staff;

import java.time.LocalDateTime;

public record StaffListItem(StaffUseCaseResult staff, LocalDateTime lastAccessAt) {
}

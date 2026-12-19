package com.red_escuela.backend.attendance.dto;

import java.math.BigDecimal;

public record AbsenceTypeResponse(Long id, String name, BigDecimal weight, boolean countsAsAbsence, boolean active) {
}

package com.red_escuela.backend.attendance.usecase.absencetype;

import java.math.BigDecimal;

public record UpdateAbsenceTypeCommand(Long id, String name, BigDecimal weight) {
}

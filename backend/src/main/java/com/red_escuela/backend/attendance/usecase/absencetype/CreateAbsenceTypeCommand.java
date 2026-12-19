package com.red_escuela.backend.attendance.usecase.absencetype;

import java.math.BigDecimal;

public record CreateAbsenceTypeCommand(String name, BigDecimal weight) {
}

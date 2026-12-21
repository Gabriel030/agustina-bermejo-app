package com.red_escuela.backend.attendance.usecase.absencetype;

import com.red_escuela.backend.attendance.dto.AbsenceTypeResponse;

public interface CreateAbsenceTypeUseCase {
    AbsenceTypeResponse createAbsenceType(CreateAbsenceTypeCommand command);
}

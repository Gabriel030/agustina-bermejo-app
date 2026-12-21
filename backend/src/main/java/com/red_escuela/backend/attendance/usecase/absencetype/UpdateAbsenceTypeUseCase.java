package com.red_escuela.backend.attendance.usecase.absencetype;

import com.red_escuela.backend.attendance.dto.AbsenceTypeResponse;

public interface UpdateAbsenceTypeUseCase {
    AbsenceTypeResponse updateAbsenceType(UpdateAbsenceTypeCommand command);
}

package com.red_escuela.backend.attendance.usecase.absencetype;

import com.red_escuela.backend.attendance.dto.AbsenceTypeAssignmentResponse;

public interface AssignAbsenceTypeUseCase {
    AbsenceTypeAssignmentResponse assignAbsenceType(AssignAbsenceTypeCommand command);
}

package com.red_escuela.backend.attendance.usecase.absencetype;

import com.red_escuela.backend.attendance.dto.AbsenceTypeResponse;
import java.util.List;

public interface ListAbsenceTypesUseCase {
    List<AbsenceTypeResponse> listAbsenceTypes();
}

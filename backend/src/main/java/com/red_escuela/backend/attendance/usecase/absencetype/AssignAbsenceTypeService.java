package com.red_escuela.backend.attendance.usecase.absencetype;

import com.red_escuela.backend.attendance.dto.AbsenceTypeAssignmentResponse;
import com.red_escuela.backend.attendance.specialist.AbsenceTypeAssigner;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class AssignAbsenceTypeService implements AssignAbsenceTypeUseCase {
    private final AbsenceTypeAssigner assigner;

    public AssignAbsenceTypeService(AbsenceTypeAssigner assigner) {
        this.assigner = assigner;
    }

    @Override
    public AbsenceTypeAssignmentResponse assignAbsenceType(AssignAbsenceTypeCommand command) {
        return assigner.assign(command.attendanceId(), command.absenceTypeId());
    }
}

package com.red_escuela.backend.attendance.usecase.absencetype;

import com.red_escuela.backend.attendance.dto.AbsenceTypeResponse;
import com.red_escuela.backend.attendance.specialist.AbsenceTypeCatalog;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class SetAbsenceTypeActiveService implements SetAbsenceTypeActiveUseCase {
    private final AbsenceTypeCatalog catalog;

    public SetAbsenceTypeActiveService(AbsenceTypeCatalog catalog) {
        this.catalog = catalog;
    }

    @Override
    public AbsenceTypeResponse setAbsenceTypeActive(SetAbsenceTypeActiveCommand command) {
        return catalog.setActive(command.id(), command.active());
    }
}

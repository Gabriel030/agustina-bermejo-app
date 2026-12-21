package com.red_escuela.backend.attendance.usecase.absencetype;

import com.red_escuela.backend.attendance.dto.AbsenceTypeResponse;
import com.red_escuela.backend.attendance.specialist.AbsenceTypeCatalog;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class UpdateAbsenceTypeService implements UpdateAbsenceTypeUseCase {
    private final AbsenceTypeCatalog catalog;

    public UpdateAbsenceTypeService(AbsenceTypeCatalog catalog) {
        this.catalog = catalog;
    }

    @Override
    public AbsenceTypeResponse updateAbsenceType(UpdateAbsenceTypeCommand command) {
        return catalog.update(command.id(), command.name(), command.weight());
    }
}

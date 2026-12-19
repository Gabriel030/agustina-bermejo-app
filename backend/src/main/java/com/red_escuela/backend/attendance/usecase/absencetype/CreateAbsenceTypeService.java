package com.red_escuela.backend.attendance.usecase.absencetype;

import com.red_escuela.backend.attendance.dto.AbsenceTypeResponse;
import com.red_escuela.backend.attendance.specialist.AbsenceTypeCatalog;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CreateAbsenceTypeService implements CreateAbsenceTypeUseCase {
    private final AbsenceTypeCatalog catalog;

    public CreateAbsenceTypeService(AbsenceTypeCatalog catalog) {
        this.catalog = catalog;
    }

    @Override
    public AbsenceTypeResponse createAbsenceType(CreateAbsenceTypeCommand command) {
        return catalog.create(command.name(), command.weight());
    }
}

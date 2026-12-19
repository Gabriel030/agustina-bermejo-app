package com.red_escuela.backend.attendance.usecase.absencetype;

import com.red_escuela.backend.attendance.dto.AbsenceTypeResponse;
import java.util.List;
import com.red_escuela.backend.attendance.specialist.AbsenceTypeCatalog;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListAbsenceTypesService implements ListAbsenceTypesUseCase {
    private final AbsenceTypeCatalog catalog;

    public ListAbsenceTypesService(AbsenceTypeCatalog catalog) {
        this.catalog = catalog;
    }

    @Override
    public List<AbsenceTypeResponse> listAbsenceTypes() {
        return catalog.list();
    }
}

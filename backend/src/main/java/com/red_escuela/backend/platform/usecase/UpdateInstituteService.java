package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstituteData;
import com.red_escuela.backend.platform.domain.UpdateInstituteCommand;
import com.red_escuela.backend.platform.specialist.InstituteEditor;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class UpdateInstituteService implements UpdateInstituteUseCase {

    private final InstituteEditor instituteEditor;

    public UpdateInstituteService(InstituteEditor instituteEditor) {
        this.instituteEditor = instituteEditor;
    }

    @Override
    public InstituteData updateInstitute(UpdateInstituteCommand command) {
        return instituteEditor.edit(command);
    }
}

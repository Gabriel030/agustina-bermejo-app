package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstituteAdminsView;
import com.red_escuela.backend.platform.specialist.InstituteAdminsLister;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListInstituteAdminsService implements ListInstituteAdminsUseCase {

    private final InstituteAdminsLister adminsLister;

    public ListInstituteAdminsService(InstituteAdminsLister adminsLister) {
        this.adminsLister = adminsLister;
    }

    @Override
    public InstituteAdminsView listInstituteAdmins(Long instituteId) {
        return adminsLister.list(instituteId);
    }
}

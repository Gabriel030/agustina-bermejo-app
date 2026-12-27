package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstituteBrandingStatus;
import com.red_escuela.backend.platform.specialist.InstituteBrandingStatusLister;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListInstituteBrandingService implements ListInstituteBrandingUseCase {

    private final InstituteBrandingStatusLister statusLister;

    public ListInstituteBrandingService(InstituteBrandingStatusLister statusLister) {
        this.statusLister = statusLister;
    }

    @Override
    public List<InstituteBrandingStatus> listInstituteBranding(Long instituteId) {
        return statusLister.list(instituteId);
    }
}

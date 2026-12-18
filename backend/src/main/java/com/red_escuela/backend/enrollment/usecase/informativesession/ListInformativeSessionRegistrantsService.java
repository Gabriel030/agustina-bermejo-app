package com.red_escuela.backend.enrollment.usecase.informativesession;

import com.red_escuela.backend.enrollment.dto.InformativeSessionRegistrantResponse;
import com.red_escuela.backend.enrollment.dto.InformativeSessionRegistrantsExport;
import com.red_escuela.backend.enrollment.service.InformativeSessionRegistrantReader;
import com.red_escuela.backend.shared.UseCase;

import java.util.List;

@UseCase
public class ListInformativeSessionRegistrantsService implements ListInformativeSessionRegistrantsUseCase {

    private final InformativeSessionRegistrantReader informativeSessionRegistrantReader;

    public ListInformativeSessionRegistrantsService(InformativeSessionRegistrantReader informativeSessionRegistrantReader) {
        this.informativeSessionRegistrantReader = informativeSessionRegistrantReader;
    }

    @Override
    public List<InformativeSessionRegistrantResponse> list(Long sessionId) {
        return informativeSessionRegistrantReader.list(sessionId);
    }

    @Override
    public InformativeSessionRegistrantsExport export(Long sessionId) {
        return informativeSessionRegistrantReader.export(sessionId);
    }
}

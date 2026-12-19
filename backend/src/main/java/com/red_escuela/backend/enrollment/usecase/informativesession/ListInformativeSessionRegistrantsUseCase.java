package com.red_escuela.backend.enrollment.usecase.informativesession;

import com.red_escuela.backend.enrollment.dto.InformativeSessionRegistrantResponse;
import com.red_escuela.backend.enrollment.dto.InformativeSessionRegistrantsExport;

import java.util.List;

public interface ListInformativeSessionRegistrantsUseCase {
    List<InformativeSessionRegistrantResponse> list(Long sessionId);

    InformativeSessionRegistrantsExport export(Long sessionId);
}

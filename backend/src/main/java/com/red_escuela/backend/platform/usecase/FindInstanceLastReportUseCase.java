package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstanceLastReportView;

public interface FindInstanceLastReportUseCase {

    InstanceLastReportView findInstanceLastReport(Long instituteId);
}

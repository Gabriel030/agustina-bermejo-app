package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstanceLastReportView;
import com.red_escuela.backend.platform.specialist.InstanceLastReportReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class FindInstanceLastReportService implements FindInstanceLastReportUseCase {

    private final InstanceLastReportReader lastReportReader;

    public FindInstanceLastReportService(InstanceLastReportReader lastReportReader) {
        this.lastReportReader = lastReportReader;
    }

    @Override
    public InstanceLastReportView findInstanceLastReport(Long instituteId) {
        return lastReportReader.read(instituteId);
    }
}

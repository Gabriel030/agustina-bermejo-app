package com.red_escuela.backend.reports.usecase.signatory;

import com.red_escuela.backend.graduation.api.ReportSignatoryReader;
import com.red_escuela.backend.reports.dto.ReportSignatoriesResponse;
import com.red_escuela.backend.reports.specialist.ReportSignatoryResolver;
import com.red_escuela.backend.reports.specialist.ReportSignatorySettingWriter;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ReplaceReportSignatoriesService implements ReplaceReportSignatoriesUseCase {

    private final ReportSignatorySettingWriter settingWriter;
    private final ReportSignatoryResolver signatoryResolver;
    private final ReportSignatoryReader signatoryReader;

    public ReplaceReportSignatoriesService(ReportSignatorySettingWriter settingWriter,
                                           ReportSignatoryResolver signatoryResolver,
                                           ReportSignatoryReader signatoryReader) {
        this.settingWriter = settingWriter;
        this.signatoryResolver = signatoryResolver;
        this.signatoryReader = signatoryReader;
    }

    @Override
    public ReportSignatoriesResponse replaceReportSignatories(ReplaceReportSignatoriesCommand command) {
        settingWriter.replace(command.type(), command.firstSignatoryId(), command.secondSignatoryId());
        return ReportSignatoriesResponse.of(command.type(), signatoryResolver.isConfigured(command.type()),
                signatoryResolver.resolve(command.type()), signatoryReader.listActive());
    }
}

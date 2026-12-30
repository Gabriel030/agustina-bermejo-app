package com.red_escuela.backend.reports.specialist;

import com.red_escuela.backend.graduation.api.ReportSignatoryReader;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.repository.InstitutionRepository;
import com.red_escuela.backend.reports.domain.ReportType;
import com.red_escuela.backend.shared.export.ExportFrame;
import com.red_escuela.backend.shared.export.ExportFrameProvider;
import com.red_escuela.backend.shared.export.ExportSigner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Component
@Transactional(readOnly = true)
public class ReportFrameBuilder implements ExportFrameProvider {

    private static final DateTimeFormatter ISSUED_AT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ReportSignatoryResolver signatoryResolver;
    private final ReportSignatoryReader signatoryReader;
    private final InstitutionRepository institutionRepository;
    private final Clock clock;

    public ReportFrameBuilder(ReportSignatoryResolver signatoryResolver, ReportSignatoryReader signatoryReader,
                              InstitutionRepository institutionRepository, Clock clock) {
        this.signatoryResolver = signatoryResolver;
        this.signatoryReader = signatoryReader;
        this.institutionRepository = institutionRepository;
        this.clock = clock;
    }

    public ExportFrame build(ReportType type, String filtersDescription) {
        List<ExportSigner> signers = signatoryResolver.resolve(type).stream()
                .map(signer -> new ExportSigner(signer.name(), signer.role(), signer.signaturePng()))
                .toList();
        return frameWith(filtersDescription, signers);
    }

    @Override
    public ExportFrame frameWith(String filtersDescription, List<ExportSigner> signers) {
        String institutionName = institutionRepository.findAll().stream().findFirst()
                .map(Institution::getName).orElse("");
        return new ExportFrame(institutionName, signatoryReader.instituteLogo(), filtersDescription,
                LocalDateTime.now(clock).format(ISSUED_AT), signers);
    }
}

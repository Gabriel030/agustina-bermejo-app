package com.red_escuela.backend.reports.specialist;

import com.red_escuela.backend.graduation.api.ReportSignatoryReader;
import com.red_escuela.backend.graduation.api.ReportSignatoryView;
import com.red_escuela.backend.reports.domain.ReportType;
import com.red_escuela.backend.reports.entity.ReportSignatorySetting;
import com.red_escuela.backend.reports.repository.ReportSignatorySettingRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Component
@Transactional(readOnly = true)
public class ReportSignatoryResolver {

    private static final String LEGAL_REPRESENTATIVE_ROLE = "representante legal";
    private static final String DIRECTOR_ROLE = "director";
    private static final String DEPUTY_DIRECTOR_ROLE = "subdirector";

    private final ReportSignatorySettingRepository settingRepository;
    private final ReportSignatoryReader signatoryReader;

    public ReportSignatoryResolver(ReportSignatorySettingRepository settingRepository,
                                   ReportSignatoryReader signatoryReader) {
        this.settingRepository = settingRepository;
        this.signatoryReader = signatoryReader;
    }

    public boolean isConfigured(ReportType type) {
        return settingRepository.existsById(type.name());
    }

    public List<ReportSignatoryView> resolve(ReportType type) {
        return settingRepository.findById(type.name())
                .map(this::configured)
                .orElseGet(this::defaults);
    }

    private List<ReportSignatoryView> configured(ReportSignatorySetting setting) {
        List<ReportSignatoryView> signers = new ArrayList<>();
        for (Long id : new Long[]{setting.getFirstSignatoryId(), setting.getSecondSignatoryId()}) {
            if (id != null) {
                signatoryReader.findActive(id).ifPresent(signers::add);
            }
        }
        return signers;
    }

    private List<ReportSignatoryView> defaults() {
        List<ReportSignatoryView> active = signatoryReader.listActive();
        List<ReportSignatoryView> signers = new ArrayList<>();
        firstWithRole(active, LEGAL_REPRESENTATIVE_ROLE, null).ifPresent(signers::add);
        firstWithRole(active, DIRECTOR_ROLE, DEPUTY_DIRECTOR_ROLE).ifPresent(signers::add);
        return signers.stream()
                .map(signer -> signatoryReader.findActive(signer.id()).orElse(signer))
                .toList();
    }

    private Optional<ReportSignatoryView> firstWithRole(List<ReportSignatoryView> signatories, String role,
                                                        String excluded) {
        return signatories.stream()
                .filter(signatory -> {
                    String normalized = signatory.role().toLowerCase(Locale.ROOT);
                    return normalized.contains(role) && (excluded == null || !normalized.contains(excluded));
                })
                .findFirst();
    }
}

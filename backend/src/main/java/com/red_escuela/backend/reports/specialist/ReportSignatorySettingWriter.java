package com.red_escuela.backend.reports.specialist;

import com.red_escuela.backend.graduation.api.ReportSignatoryReader;
import com.red_escuela.backend.reports.domain.ReportType;
import com.red_escuela.backend.reports.entity.ReportSignatorySetting;
import com.red_escuela.backend.reports.exception.ReportSignatoriesDuplicatedException;
import com.red_escuela.backend.reports.exception.ReportSignatoryNotAvailableException;
import com.red_escuela.backend.reports.repository.ReportSignatorySettingRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Objects;

@Component
public class ReportSignatorySettingWriter {

    private final ReportSignatorySettingRepository settingRepository;
    private final ReportSignatoryReader signatoryReader;
    private final Clock clock;

    public ReportSignatorySettingWriter(ReportSignatorySettingRepository settingRepository,
                                        ReportSignatoryReader signatoryReader, Clock clock) {
        this.settingRepository = settingRepository;
        this.signatoryReader = signatoryReader;
        this.clock = clock;
    }

    @Transactional
    public void replace(ReportType type, Long firstSignatoryId, Long secondSignatoryId) {
        if (firstSignatoryId == null && secondSignatoryId == null) {
            settingRepository.deleteById(type.name());
            return;
        }
        if (Objects.equals(firstSignatoryId, secondSignatoryId)) {
            throw new ReportSignatoriesDuplicatedException();
        }
        requireActive(firstSignatoryId);
        requireActive(secondSignatoryId);
        LocalDateTime now = LocalDateTime.now(clock);
        settingRepository.findById(type.name())
                .ifPresentOrElse(setting -> setting.replace(firstSignatoryId, secondSignatoryId, now),
                        () -> settingRepository.save(ReportSignatorySetting.of(type.name(), firstSignatoryId, secondSignatoryId, now)));
    }

    private void requireActive(Long signatoryId) {
        if (signatoryId != null && signatoryReader.findActive(signatoryId).isEmpty()) {
            throw new ReportSignatoryNotAvailableException();
        }
    }
}

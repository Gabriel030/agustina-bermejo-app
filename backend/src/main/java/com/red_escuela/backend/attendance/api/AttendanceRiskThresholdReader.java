package com.red_escuela.backend.attendance.api;

import com.red_escuela.backend.attendance.entity.AttendanceRiskThresholdSetting;
import com.red_escuela.backend.attendance.repository.AttendanceRiskThresholdSettingRepository;
import com.red_escuela.backend.shared.domain.Percentage;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class AttendanceRiskThresholdReader {

    private final AttendanceRiskThresholdSettingRepository repository;

    public AttendanceRiskThresholdReader(AttendanceRiskThresholdSettingRepository repository) {
        this.repository = repository;
    }

    public Percentage nearLimitShare() {
        return repository.findById(AttendanceRiskThresholdSetting.SINGLETON_ID)
                .map(AttendanceRiskThresholdSetting::getNearLimitShare)
                .orElse(AttendanceRiskThresholdSetting.DEFAULT_NEAR_LIMIT_SHARE);
    }
}

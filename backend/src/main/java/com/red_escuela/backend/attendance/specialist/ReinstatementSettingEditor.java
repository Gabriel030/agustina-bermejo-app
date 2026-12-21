package com.red_escuela.backend.attendance.specialist;

import com.red_escuela.backend.attendance.dto.ReinstatementSettingResponse;
import com.red_escuela.backend.attendance.entity.AttendanceReinstatementSetting;
import com.red_escuela.backend.attendance.repository.AttendanceReinstatementSettingRepository;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReinstatementSettingEditor {

    private final AttendanceReinstatementSettingRepository repository;
    private final AttendanceActorResolver actorResolver;

    public ReinstatementSettingEditor(AttendanceReinstatementSettingRepository repository,
                                      AttendanceActorResolver actorResolver) {
        this.repository = repository;
        this.actorResolver = actorResolver;
    }

    @Transactional(readOnly = true)
    public ReinstatementSettingResponse read() {
        Integer max = repository.findById(AttendanceReinstatementSetting.SINGLETON_ID)
                .map(AttendanceReinstatementSetting::getMaxPerStudentAndCycle).orElse(null);
        return new ReinstatementSettingResponse(max, max != null);
    }

    @Transactional
    public ReinstatementSettingResponse change(Integer maxPerStudentAndCycle) {
        AttendanceReinstatementSetting setting = repository.findById(AttendanceReinstatementSetting.SINGLETON_ID)
                .orElseGet(AttendanceReinstatementSetting::new);
        setting.setMaxPerStudentAndCycle(maxPerStudentAndCycle);
        setting.setUpdatedAt(ApplicationTime.now());
        setting.setUpdatedById(actorResolver.currentActor().getId());
        repository.save(setting);
        return new ReinstatementSettingResponse(maxPerStudentAndCycle, true);
    }
}

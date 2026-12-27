package com.red_escuela.backend.attendance.repository;

import com.red_escuela.backend.attendance.entity.AttendanceRiskThresholdSetting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AttendanceRiskThresholdSettingRepository extends JpaRepository<AttendanceRiskThresholdSetting, Short> {
}

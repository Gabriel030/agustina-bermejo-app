package com.red_escuela.backend.reports.repository;

import com.red_escuela.backend.reports.entity.ReportSignatorySetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportSignatorySettingRepository extends JpaRepository<ReportSignatorySetting, String> {
}

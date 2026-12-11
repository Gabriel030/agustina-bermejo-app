package com.red_escuela.backend.billing.examdebtcap.repository;

import com.red_escuela.backend.billing.examdebtcap.domain.ExamDebtCapSetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExamDebtCapSettingRepository extends JpaRepository<ExamDebtCapSetting, Short> {
}

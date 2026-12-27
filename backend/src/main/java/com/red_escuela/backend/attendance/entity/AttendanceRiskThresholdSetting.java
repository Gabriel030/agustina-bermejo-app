package com.red_escuela.backend.attendance.entity;

import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.persistence.PercentageConverter;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "attendance_risk_threshold_setting")
public class AttendanceRiskThresholdSetting {
    public static final short SINGLETON_ID = 1;
    public static final Percentage DEFAULT_NEAR_LIMIT_SHARE = Percentage.ofPoints(BigDecimal.valueOf(80));

    @Id
    @Column(name = "id")
    private Short id = SINGLETON_ID;

    @Convert(converter = PercentageConverter.class)
    @Column(name = "near_limit_share", nullable = false)
    private Percentage nearLimitShare = DEFAULT_NEAR_LIMIT_SHARE;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "updated_by_id")
    private Long updatedById;
}

package com.red_escuela.backend.reports.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "report_signatory_setting")
@Getter
@NoArgsConstructor
public class ReportSignatorySetting {

    @Id
    @Column(name = "report_type", nullable = false, length = 60)
    private String reportType;

    @Column(name = "signatory1_id")
    private Long firstSignatoryId;

    @Column(name = "signatory2_id")
    private Long secondSignatoryId;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public static ReportSignatorySetting of(String reportType, Long firstSignatoryId, Long secondSignatoryId,
                                            LocalDateTime now) {
        ReportSignatorySetting setting = new ReportSignatorySetting();
        setting.reportType = reportType;
        setting.replace(firstSignatoryId, secondSignatoryId, now);
        return setting;
    }

    public void replace(Long firstSignatoryId, Long secondSignatoryId, LocalDateTime now) {
        this.firstSignatoryId = firstSignatoryId;
        this.secondSignatoryId = secondSignatoryId;
        this.updatedAt = now;
    }
}

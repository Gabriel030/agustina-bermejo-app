package com.red_escuela.backend.billing.examdebtcap.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "exam_debt_cap_setting")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ExamDebtCapSetting {

    public static final short SINGLETON_ID = 1;

    @Id
    private Short id;

    @Column(name = "enabled", nullable = false)
    private boolean enabled;

    @Column(name = "max_overdue_installments", nullable = false)
    private int maxOverdueInstallments;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "updated_by_id")
    private Long updatedById;

    public static ExamDebtCapSetting of(boolean enabled, int maxOverdueInstallments, LocalDateTime changedAt, Long actorPersonId) {
        ExamDebtCapSetting setting = new ExamDebtCapSetting();
        setting.id = SINGLETON_ID;
        setting.change(enabled, maxOverdueInstallments, changedAt, actorPersonId);
        return setting;
    }

    public void change(boolean enabled, int maxOverdueInstallments, LocalDateTime changedAt, Long actorPersonId) {
        this.enabled = enabled;
        this.maxOverdueInstallments = maxOverdueInstallments;
        this.updatedAt = changedAt;
        this.updatedById = actorPersonId;
    }
}

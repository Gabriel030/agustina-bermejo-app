package com.red_escuela.backend.evaluation.entity;

import com.red_escuela.backend.shared.domain.GradeRounding;
import com.red_escuela.backend.shared.domain.GradeRoundingRule;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "grade_rounding_setting")
public class GradeRoundingSetting {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "subject_id")
    private Long subjectId;

    @Column(name = "effective_from_year", nullable = false)
    private int effectiveFromYear;

    @Enumerated(EnumType.STRING)
    @Column(name = "coursework_mode", nullable = false)
    private GradeRounding courseworkMode;

    @Enumerated(EnumType.STRING)
    @Column(name = "final_mode", nullable = false)
    private GradeRounding finalMode;

    @Column(name = "final_decimals", nullable = false)
    private int finalDecimals;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "updated_by_id")
    private Long updatedById;

    protected GradeRoundingSetting() {
    }

    public static GradeRoundingSetting scheduled(Long subjectId, int effectiveFromYear) {
        GradeRoundingSetting setting = new GradeRoundingSetting();
        setting.subjectId = subjectId;
        setting.effectiveFromYear = effectiveFromYear;
        return setting;
    }

    public void change(GradeRoundingRule rule, LocalDateTime at, Long actorPersonId) {
        this.courseworkMode = rule.courseworkMode();
        this.finalMode = rule.finalMode();
        this.finalDecimals = rule.finalDecimals();
        this.updatedAt = at;
        this.updatedById = actorPersonId;
    }

    public GradeRoundingRule rule() {
        return GradeRoundingRule.of(courseworkMode, finalMode, finalDecimals);
    }
}

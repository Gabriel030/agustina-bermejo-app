package com.red_escuela.backend.platform.entity;

import com.red_escuela.backend.platform.domain.HealthAssessment;
import com.red_escuela.backend.platform.domain.HealthState;
import com.red_escuela.backend.platform.domain.HealthStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Entity
@Table(name = "platform_instance_health")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlatformInstanceHealth {

    @Id
    @Column(name = "institute_id")
    private Long instituteId;

    @Enumerated(EnumType.STRING)
    @Column(name = "state", nullable = false, length = 10)
    private HealthState state;

    @Column(name = "since", nullable = false)
    private LocalDateTime since;

    @Column(name = "evaluated_at", nullable = false)
    private LocalDateTime evaluatedAt;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "reasons", nullable = false, columnDefinition = "jsonb")
    private List<String> reasons;

    public static PlatformInstanceHealth start(Long instituteId, HealthAssessment assessment, LocalDateTime now) {
        PlatformInstanceHealth health = new PlatformInstanceHealth();
        health.instituteId = instituteId;
        health.state = assessment.state();
        health.since = now;
        health.evaluatedAt = now;
        health.reasons = assessment.reasons();
        return health;
    }

    public boolean apply(HealthAssessment assessment, LocalDateTime now) {
        boolean stateChanged = state != assessment.state();
        if (stateChanged) {
            this.state = assessment.state();
            this.since = now;
        }
        this.evaluatedAt = now;
        this.reasons = assessment.reasons();
        return stateChanged;
    }

    public HealthStatus status() {
        return new HealthStatus(state, since, reasons);
    }
}

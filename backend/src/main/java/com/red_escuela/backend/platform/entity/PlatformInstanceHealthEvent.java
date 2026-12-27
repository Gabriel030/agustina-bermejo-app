package com.red_escuela.backend.platform.entity;

import com.red_escuela.backend.platform.domain.HealthAssessment;
import com.red_escuela.backend.platform.domain.HealthEvent;
import com.red_escuela.backend.platform.domain.HealthState;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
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
@Table(name = "platform_instance_health_event")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PlatformInstanceHealthEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "institute_id", nullable = false, updatable = false)
    private Long instituteId;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_state", length = 10, updatable = false)
    private HealthState fromState;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_state", nullable = false, length = 10, updatable = false)
    private HealthState toState;

    @Column(name = "at", nullable = false, updatable = false)
    private LocalDateTime at;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "reasons", nullable = false, columnDefinition = "jsonb", updatable = false)
    private List<String> reasons;

    public static PlatformInstanceHealthEvent record(Long instituteId, HealthState fromState, HealthAssessment assessment, LocalDateTime at) {
        PlatformInstanceHealthEvent event = new PlatformInstanceHealthEvent();
        event.instituteId = instituteId;
        event.fromState = fromState;
        event.toState = assessment.state();
        event.at = at;
        event.reasons = assessment.reasons();
        return event;
    }

    public HealthEvent toEvent() {
        return new HealthEvent(fromState, toState, at, reasons);
    }
}

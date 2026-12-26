package com.red_escuela.backend.academicstructure.entity;

import com.red_escuela.backend.academicstructure.domain.PlanCorrectionType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Builder
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Entity
@Table(name = "plan_structure_correction")
public class PlanStructureCorrection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "plan_id", nullable = false, updatable = false)
    private Long planId;

    @Column(name = "actor_person_id", nullable = false, updatable = false)
    private Long actorPersonId;

    @Column(name = "reason", nullable = false, updatable = false, length = 500)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "correction_type", nullable = false, updatable = false, length = 30)
    private PlanCorrectionType correctionType;

    @Column(name = "hardens", nullable = false, updatable = false)
    private boolean hardens;

    @Column(name = "fingerprint", nullable = false, updatable = false, length = 64)
    private String fingerprint;

    @Column(name = "change_json", nullable = false, updatable = false)
    private String changeJson;

    @Column(name = "can_now_enroll_count", nullable = false, updatable = false)
    private int canNowEnrollCount;

    @Column(name = "now_failing_count", nullable = false, updatable = false)
    private int nowFailingCount;

    @Column(name = "graduation_broken_count", nullable = false, updatable = false)
    private int graduationBrokenCount;

    @Column(name = "affected_enrollment_ids", nullable = false, updatable = false)
    private String affectedEnrollmentIds;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}

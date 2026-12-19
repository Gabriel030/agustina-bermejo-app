package com.red_escuela.backend.attendance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "attendance_reinstatement")
public class AttendanceReinstatement {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "program_enrollment_id", nullable = false)
    private Long programEnrollmentId;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "cycle_id")
    private Long cycleId;

    @Column(name = "reason", nullable = false, length = 500)
    private String reason;

    @Column(name = "reinstated_by_id", nullable = false)
    private Long reinstatedById;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
}

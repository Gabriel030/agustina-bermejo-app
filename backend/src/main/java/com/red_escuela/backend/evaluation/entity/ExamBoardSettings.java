package com.red_escuela.backend.evaluation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "exam_board_settings")
public class ExamBoardSettings {
    public static final short SINGLETON_ID = 1;
    public static final int DEFAULT_REGISTRATION_CLOSES_DAYS_BEFORE = 2;
    public static final ExamBoardDefaultPresidentMode DEFAULT_PRESIDENT_MODE = ExamBoardDefaultPresidentMode.NONE;

    @Id
    @Column(name = "id")
    private Short id = SINGLETON_ID;

    @Column(name = "registration_closes_days_before", nullable = false)
    private int registrationClosesDaysBefore = DEFAULT_REGISTRATION_CLOSES_DAYS_BEFORE;

    @Enumerated(EnumType.STRING)
    @Column(name = "default_president_mode", nullable = false)
    private ExamBoardDefaultPresidentMode defaultPresidentMode = DEFAULT_PRESIDENT_MODE;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Column(name = "updated_by_id")
    private Long updatedById;
}

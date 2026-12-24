package com.red_escuela.backend.evaluation.entity;

import com.red_escuela.backend.evaluation.domain.ExamBoardTribunalChangeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "exam_board_tribunal_change")
public class ExamBoardTribunalChange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "exam_board_id", nullable = false)
    private Long examBoardId;

    @Enumerated(EnumType.STRING)
    @Column(name = "change_type", nullable = false)
    private ExamBoardTribunalChangeType changeType;

    @Column(name = "instructor_id", nullable = false)
    private Long instructorId;

    @Column(name = "previous_instructor_id")
    private Long previousInstructorId;

    @Column(name = "actor_person_id")
    private Long actorPersonId;

    @Column(name = "occurred_at", nullable = false)
    private LocalDateTime occurredAt;
}

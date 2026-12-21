package com.red_escuela.backend.attendance.entity;

import com.red_escuela.backend.academicstructure.entity.Instructor;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "class_session_revision")
public class ClassSessionRevision {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    @Column(name = "version")
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "class_session_id", nullable = false)
    private ClassSession classSession;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "edited_by_id", nullable = false)
    private Instructor editedBy;

    @Column(name = "previous_topic", length = 1000)
    private String previousTopic;

    @Column(name = "previous_observations", length = 500)
    private String previousObservations;

    @Column(name = "new_topic", length = 1000)
    private String newTopic;

    @Column(name = "new_observations", length = 500)
    private String newObservations;

    @Column(name = "edited_at", nullable = false)
    private LocalDateTime editedAt;

    @Column(name = "reason", length = 500)
    private String reason;
}

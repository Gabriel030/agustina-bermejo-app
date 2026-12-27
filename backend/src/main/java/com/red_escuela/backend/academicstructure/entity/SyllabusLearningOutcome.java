package com.red_escuela.backend.academicstructure.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "syllabus_learning_outcome")
public class SyllabusLearningOutcome {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "version_id", nullable = false)
    private SyllabusVersion version;

    @Column(name = "ordinal", nullable = false)
    private int ordinal;

    @Column(name = "text", nullable = false)
    private String text;

    static SyllabusLearningOutcome of(SyllabusVersion version, int ordinal, String text) {
        SyllabusLearningOutcome outcome = new SyllabusLearningOutcome();
        outcome.version = version;
        outcome.ordinal = ordinal;
        outcome.text = text;
        return outcome;
    }
}

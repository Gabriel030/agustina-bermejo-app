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
@Table(name = "syllabus_topic")
public class SyllabusTopic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "unit_id", nullable = false)
    private SyllabusUnit unit;

    @Column(name = "ordinal", nullable = false)
    private int ordinal;

    @Column(name = "text", nullable = false)
    private String text;

    static SyllabusTopic of(SyllabusUnit unit, int ordinal, String text) {
        SyllabusTopic topic = new SyllabusTopic();
        topic.unit = unit;
        topic.ordinal = ordinal;
        topic.text = text;
        return topic;
    }
}

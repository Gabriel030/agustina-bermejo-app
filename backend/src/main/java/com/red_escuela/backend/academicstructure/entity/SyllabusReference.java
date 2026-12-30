package com.red_escuela.backend.academicstructure.entity;

import com.red_escuela.backend.academicstructure.domain.SyllabusReferenceKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@Table(name = "syllabus_reference")
public class SyllabusReference {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "version_id", nullable = false)
    private SyllabusVersion version;

    @Column(name = "ordinal", nullable = false)
    private int ordinal;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false)
    private SyllabusReferenceKind kind;

    @Column(name = "text", nullable = false)
    private String text;

    static SyllabusReference of(SyllabusVersion version, int ordinal, SyllabusReferenceKind kind, String text) {
        SyllabusReference reference = new SyllabusReference();
        reference.version = version;
        reference.ordinal = ordinal;
        reference.kind = kind;
        reference.text = text;
        return reference;
    }
}

package com.red_escuela.backend.academicstructure.entity;

import com.red_escuela.backend.academicstructure.domain.SyllabusContent;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "syllabus_unit")
public class SyllabusUnit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "version_id", nullable = false)
    private SyllabusVersion version;

    @Column(name = "ordinal", nullable = false)
    private int ordinal;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "content")
    private String content;

    @OneToMany(mappedBy = "unit", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordinal")
    private List<SyllabusTopic> topics = new ArrayList<>();

    static SyllabusUnit of(SyllabusVersion version, int ordinal, SyllabusContent.Unit source) {
        SyllabusUnit unit = new SyllabusUnit();
        unit.version = version;
        unit.ordinal = ordinal;
        unit.title = source.title() == null ? "" : source.title();
        unit.content = source.content();
        IntStream.range(0, source.topics().size())
                .mapToObj(index -> SyllabusTopic.of(unit, index + 1, source.topics().get(index)))
                .forEach(unit.topics::add);
        return unit;
    }

    SyllabusContent.Unit toContent() {
        List<String> topicTexts = topics.stream().map(SyllabusTopic::getText).toList();
        return new SyllabusContent.Unit(title, content, topicTexts);
    }
}

package com.red_escuela.backend.academicstructure.entity;

import com.red_escuela.backend.academicstructure.domain.SyllabusContent;
import com.red_escuela.backend.academicstructure.exception.SyllabusUnitsWithoutTitleException;
import com.red_escuela.backend.academicstructure.exception.SyllabusVersionPublishedException;
import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "syllabus_version")
public class SyllabusVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "syllabus_id", nullable = false)
    private Syllabus syllabus;

    @Column(name = "version_number", nullable = false)
    private int versionNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private SyllabusVersionStatus status;

    @Column(name = "derived_from_version_id")
    private Long derivedFromVersionId;

    @Column(name = "formation_group")
    private String formationGroup;

    @Column(name = "formation_order")
    private Integer formationOrder;

    @Column(name = "introduction")
    private String introduction;

    @Column(name = "professional_practice")
    private String professionalPractice;

    @Column(name = "evaluation_references")
    private String evaluationReferences;

    @Column(name = "learning_environment")
    private String learningEnvironment;

    @Column(name = "teaching_profile")
    private String teachingProfile;

    @Column(name = "resolution_hours")
    private Integer resolutionHours;

    @Column(name = "weekly_modules")
    private Integer weeklyModules;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "updated_by_id")
    private Long updatedById;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "version", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordinal")
    private List<SyllabusLearningOutcome> learningOutcomes = new ArrayList<>();

    @OneToMany(mappedBy = "version", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordinal")
    private List<SyllabusUnit> units = new ArrayList<>();

    @OneToMany(mappedBy = "version", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordinal")
    private List<SyllabusReference> references = new ArrayList<>();

    static SyllabusVersion draft(Syllabus syllabus, int versionNumber, Long derivedFromVersionId, SyllabusContent content,
                                 Long userId, LocalDateTime now) {
        SyllabusVersion version = new SyllabusVersion();
        version.syllabus = syllabus;
        version.versionNumber = versionNumber;
        version.status = SyllabusVersionStatus.DRAFT;
        version.derivedFromVersionId = derivedFromVersionId;
        version.fill(content, userId, now);
        return version;
    }

    public static SyllabusVersion createDraftFrom(SyllabusVersion current, Syllabus target, int versionNumber, Long userId,
                                                  LocalDateTime now) {
        return draft(target, versionNumber, current.id, current.content(), userId, now);
    }

    public void replaceContent(SyllabusContent content, Long userId, LocalDateTime now) {
        requireDraft();
        fill(content, userId, now);
    }

    public void publish(Long userId, LocalDateTime now) {
        requireDraft();
        requireEveryUnitTitled();
        status = SyllabusVersionStatus.PUBLISHED;
        publishedAt = now;
        updatedById = userId;
        updatedAt = now;
    }

    public boolean isPublished() {
        return status == SyllabusVersionStatus.PUBLISHED;
    }

    public boolean isDraft() {
        return status == SyllabusVersionStatus.DRAFT;
    }

    public SyllabusContent content() {
        List<String> outcomes = learningOutcomes.stream().map(SyllabusLearningOutcome::getText).toList();
        List<SyllabusContent.Unit> unitContents = units.stream().map(SyllabusUnit::toContent).toList();
        List<SyllabusContent.Reference> referenceContents = references.stream()
                .map(reference -> new SyllabusContent.Reference(reference.getKind(), reference.getText())).toList();
        return new SyllabusContent(formationGroup, formationOrder, introduction, professionalPractice, evaluationReferences,
                learningEnvironment, teachingProfile, resolutionHours, weeklyModules, outcomes, unitContents,
                referenceContents);
    }

    private void requireEveryUnitTitled() {
        int unitsWithoutTitle = (int) units.stream().filter(unit -> unit.getTitle().isBlank()).count();
        if (unitsWithoutTitle > 0) {
            throw new SyllabusUnitsWithoutTitleException(unitsWithoutTitle);
        }
    }

    private void requireDraft() {
        if (!isDraft()) {
            throw new SyllabusVersionPublishedException(versionNumber);
        }
    }

    private void fill(SyllabusContent content, Long userId, LocalDateTime now) {
        formationGroup = content.formationGroup();
        formationOrder = content.formationOrder();
        introduction = content.introduction();
        professionalPractice = content.professionalPractice();
        evaluationReferences = content.evaluationReferences();
        learningEnvironment = content.learningEnvironment();
        teachingProfile = content.teachingProfile();
        resolutionHours = content.resolutionHours();
        weeklyModules = content.weeklyModules();
        learningOutcomes.clear();
        IntStream.range(0, content.learningOutcomes().size())
                .mapToObj(index -> SyllabusLearningOutcome.of(this, index + 1, content.learningOutcomes().get(index)))
                .forEach(learningOutcomes::add);
        units.clear();
        IntStream.range(0, content.units().size())
                .mapToObj(index -> SyllabusUnit.of(this, index + 1, content.units().get(index)))
                .forEach(units::add);
        references.clear();
        IntStream.range(0, content.references().size())
                .mapToObj(index -> SyllabusReference.of(this, index + 1, content.references().get(index).kind(),
                        content.references().get(index).text()))
                .forEach(references::add);
        updatedById = userId;
        updatedAt = now;
    }
}

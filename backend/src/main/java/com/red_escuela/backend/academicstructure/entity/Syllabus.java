package com.red_escuela.backend.academicstructure.entity;

import com.red_escuela.backend.academicstructure.domain.SyllabusOriginKind;
import com.red_escuela.backend.academicstructure.domain.SyllabusContent;
import com.red_escuela.backend.academicstructure.exception.SyllabusDraftAlreadyExistsException;
import com.red_escuela.backend.academicstructure.exception.SyllabusDraftNotFoundException;
import com.red_escuela.backend.academicstructure.exception.SyllabusWithoutPublishedVersionException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "syllabus")
public class Syllabus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "origin_kind", nullable = false)
    private SyllabusOriginKind originKind;

    @Column(name = "origin_id", nullable = false)
    private Long originId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "created_by_id")
    private Long createdById;

    @OneToMany(mappedBy = "syllabus", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("versionNumber")
    private List<SyllabusVersion> versions = new ArrayList<>();

    public static Syllabus startFor(SyllabusOriginKind originKind, Long originId, Long userId, LocalDateTime now) {
        Syllabus syllabus = new Syllabus();
        syllabus.originKind = originKind;
        syllabus.originId = originId;
        syllabus.createdAt = now;
        syllabus.createdById = userId;
        return syllabus;
    }

    public static Syllabus startFromCurrentOf(SyllabusOriginKind originKind, Long originId, SyllabusVersion source,
                                              Long userId, LocalDateTime now) {
        Syllabus syllabus = startFor(originKind, originId, userId, now);
        syllabus.versions.add(SyllabusVersion.createDraftFrom(source, syllabus, 1, userId, now));
        return syllabus;
    }

    public boolean isOwnedBy(SyllabusOriginKind kind, Long holderId) {
        return originKind == kind && originId.equals(holderId);
    }

    public Optional<SyllabusVersion> currentVersion() {
        return versions.stream().filter(SyllabusVersion::isPublished)
                .max(Comparator.comparingInt(SyllabusVersion::getVersionNumber));
    }

    public Optional<SyllabusVersion> draft() {
        return versions.stream().filter(SyllabusVersion::isDraft).findFirst();
    }

    public Optional<SyllabusVersion> version(int versionNumber) {
        return versions.stream().filter(version -> version.getVersionNumber() == versionNumber).findFirst();
    }

    public SyllabusVersion saveDraft(SyllabusContent content, Long userId, LocalDateTime now) {
        Optional<SyllabusVersion> openDraft = draft();
        if (openDraft.isPresent()) {
            openDraft.get().replaceContent(content, userId, now);
            return openDraft.get();
        }
        SyllabusVersion draft = SyllabusVersion.draft(this, nextVersionNumber(), null, content, userId, now);
        versions.add(draft);
        return draft;
    }

    public SyllabusVersion startDraftFromCurrent(Long userId, LocalDateTime now) {
        if (draft().isPresent()) {
            throw new SyllabusDraftAlreadyExistsException(id);
        }
        SyllabusVersion current = currentVersion().orElseThrow(() -> new SyllabusWithoutPublishedVersionException(id));
        SyllabusVersion draft = SyllabusVersion.createDraftFrom(current, this, nextVersionNumber(), userId, now);
        versions.add(draft);
        return draft;
    }

    public SyllabusVersion publishDraft(Long userId, LocalDateTime now) {
        SyllabusVersion draft = draft().orElseThrow(() -> new SyllabusDraftNotFoundException(id));
        draft.publish(userId, now);
        return draft;
    }

    public Optional<SyllabusVersion> discardDraft() {
        Optional<SyllabusVersion> openDraft = draft();
        openDraft.ifPresent(versions::remove);
        return openDraft;
    }

    public boolean hasNoVersions() {
        return versions.isEmpty();
    }

    private int nextVersionNumber() {
        return versions.stream().mapToInt(SyllabusVersion::getVersionNumber).max().orElse(0) + 1;
    }
}

package com.red_escuela.backend.evaluation.entity;

import com.red_escuela.backend.evaluation.exception.GradingRuleSetHasNoDraftException;
import com.red_escuela.backend.evaluation.exception.GradingRuleSetRetiredException;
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
import jakarta.persistence.Version;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Entity
@Table(name = "grading_rule_set")
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class GradingRuleSetEntity {

    public static final int MAX_NAME_LENGTH = 120;
    private static final String COPY_PREFIX = "Copia de ";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, length = MAX_NAME_LENGTH)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "family", nullable = false, length = 20)
    private GradingRuleFamily family;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private GradingRuleSetStatus status;

    @Column(name = "created_by_id", nullable = false)
    private Long createdById;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_by_id", nullable = false)
    private Long updatedById;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @Version
    @Column(name = "version", nullable = false)
    private Long revision;

    @Builder.Default
    @OneToMany(mappedBy = "ruleSet", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("number ASC")
    private List<GradingRuleSetVersionEntity> versions = new ArrayList<>();

    public static GradingRuleSetEntity createDraft(String name, List<GradingRuleEntity> rules, Long actorId, LocalDateTime now) {
        GradingRuleSetEntity ruleSet = GradingRuleSetEntity.builder()
                .name(name)
                .family(GradingRuleFamily.GRADES)
                .status(GradingRuleSetStatus.DRAFT)
                .createdById(actorId)
                .createdAt(now)
                .updatedById(actorId)
                .updatedAt(now)
                .build();
        ruleSet.versions.add(GradingRuleSetVersionEntity.draftOf(ruleSet, 1, rules));
        return ruleSet;
    }

    public static GradingRuleSetEntity copyOf(GradingRuleSetEntity original, Long actorId, LocalDateTime now) {
        String fullName = COPY_PREFIX + original.name;
        String copyName = fullName.length() <= MAX_NAME_LENGTH ? fullName : fullName.substring(0, MAX_NAME_LENGTH);
        return createDraft(copyName, original.latestVersion().copyRules(), actorId, now);
    }

    public Optional<GradingRuleSetVersionEntity> draftVersion() {
        return versions.stream().filter(GradingRuleSetVersionEntity::isDraft).findFirst();
    }

    public Optional<GradingRuleSetVersionEntity> latestPublishedVersion() {
        return versions.stream()
                .filter(GradingRuleSetVersionEntity::isPublished)
                .max(Comparator.comparingInt(GradingRuleSetVersionEntity::getNumber));
    }

    public GradingRuleSetVersionEntity latestVersion() {
        return versions.stream().max(Comparator.comparingInt(GradingRuleSetVersionEntity::getNumber)).orElseThrow();
    }

    public boolean isRetired() {
        return status == GradingRuleSetStatus.RETIRED;
    }

    public void replaceDraft(String newName, List<GradingRuleEntity> rules, Long actorId, LocalDateTime now) {
        requireNotRetired();
        GradingRuleSetVersionEntity draft = draftVersion().orElseGet(this::startDraft);
        draft.replaceRules(rules);
        this.name = newName;
        touch(actorId, now);
    }

    public GradingRuleSetVersionEntity requirePublishableDraft() {
        requireNotRetired();
        return draftVersion().orElseThrow(() -> GradingRuleSetHasNoDraftException.of(id));
    }

    public void publishDraft(Long actorId, LocalDateTime now) {
        GradingRuleSetVersionEntity draft = requirePublishableDraft();
        draft.publish(actorId, now);
        this.status = GradingRuleSetStatus.ACTIVE;
        touch(actorId, now);
    }

    public void retire(Long actorId, LocalDateTime now) {
        requireNotRetired();
        this.status = GradingRuleSetStatus.RETIRED;
        touch(actorId, now);
    }

    private GradingRuleSetVersionEntity startDraft() {
        GradingRuleSetVersionEntity draft = GradingRuleSetVersionEntity.draftOf(this, latestVersion().getNumber() + 1, List.of());
        versions.add(draft);
        return draft;
    }

    private void requireNotRetired() {
        if (isRetired()) {
            throw GradingRuleSetRetiredException.of(id);
        }
    }

    private void touch(Long actorId, LocalDateTime now) {
        this.updatedById = actorId;
        this.updatedAt = now;
    }
}

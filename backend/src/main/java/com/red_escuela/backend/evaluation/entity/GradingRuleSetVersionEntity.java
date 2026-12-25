package com.red_escuela.backend.evaluation.entity;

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
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

@Entity
@Table(name = "grading_rule_set_version")
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class GradingRuleSetVersionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "set_id", nullable = false)
    private GradingRuleSetEntity ruleSet;

    @Column(name = "number", nullable = false)
    private int number;

    @Enumerated(EnumType.STRING)
    @Column(name = "state", nullable = false, length = 20)
    private GradingRuleSetVersionState state;

    @Column(name = "valid_from_cycle_id")
    private Long validFromCycleId;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    @Column(name = "published_by_id")
    private Long publishedById;

    @Builder.Default
    @OneToMany(mappedBy = "version", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<GradingRuleEntity> rules = new ArrayList<>();

    static GradingRuleSetVersionEntity draftOf(GradingRuleSetEntity owner, int number, List<GradingRuleEntity> rules) {
        GradingRuleSetVersionEntity version = GradingRuleSetVersionEntity.builder()
                .ruleSet(owner)
                .number(number)
                .state(GradingRuleSetVersionState.DRAFT)
                .build();
        version.replaceRules(rules);
        return version;
    }

    public boolean isDraft() {
        return state == GradingRuleSetVersionState.DRAFT;
    }

    public boolean isPublished() {
        return state == GradingRuleSetVersionState.PUBLISHED;
    }

    void replaceRules(List<GradingRuleEntity> newRules) {
        rules.clear();
        IntStream.range(0, newRules.size()).forEach(index -> {
            GradingRuleEntity rule = newRules.get(index);
            rule.attachTo(this, index + 1);
            rules.add(rule);
        });
    }

    public List<GradingRuleEntity> copyRules() {
        return rules.stream().map(GradingRuleEntity::copy).toList();
    }

    void publish(Long actorId, LocalDateTime now, Long validFromCycleId) {
        this.state = GradingRuleSetVersionState.PUBLISHED;
        this.validFromCycleId = validFromCycleId;
        this.publishedAt = now;
        this.publishedById = actorId;
    }
}

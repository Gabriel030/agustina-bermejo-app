package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.SectionFinder;
import com.red_escuela.backend.academicstructure.api.SectionTermEndFinder;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.evaluation.domain.GradingRuleSetSource;
import com.red_escuela.backend.evaluation.dto.SectionGradingRuleSetResponse;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetEntity;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetVersionEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Optional;

@Service
public class SectionGradingRuleSetReader {

    private final SectionFinder sectionFinder;
    private final SectionTermEndFinder sectionTermEndFinder;
    private final GradingRuleSetKeeper keeper;
    private final SectionGradingRuleSetResolver resolver;

    public SectionGradingRuleSetReader(SectionFinder sectionFinder, SectionTermEndFinder sectionTermEndFinder,
                                       GradingRuleSetKeeper keeper, SectionGradingRuleSetResolver resolver) {
        this.sectionFinder = sectionFinder;
        this.sectionTermEndFinder = sectionTermEndFinder;
        this.keeper = keeper;
        this.resolver = resolver;
    }

    @Transactional(readOnly = true)
    public SectionGradingRuleSetResponse readEffectiveRuleSet(SectionKind kind, Long sectionId) {
        Assignment assignment = assignmentOf(kind, sectionId);
        if (assignment.effectiveId() == null) {
            return new SectionGradingRuleSetResponse(
                    null, GradingRuleSetMapper.SYSTEM_DEFAULT_NAME, GradingRuleSetSource.SYSTEM_TEMPLATE, null, null);
        }
        GradingRuleSetEntity ruleSet = keeper.findRequired(assignment.effectiveId());
        LocalDate termStart = sectionTermEndFinder.termStartDate(kind, sectionId);
        Optional<GradingRuleSetVersionEntity> version = resolver.findApplicableVersion(assignment.effectiveId(), termStart);
        GradingRuleSetSource source = assignment.sectionLevelId() != null ? GradingRuleSetSource.SECTION : GradingRuleSetSource.SUBJECT;
        return new SectionGradingRuleSetResponse(ruleSet.getId(), ruleSet.getName(), source,
                version.map(GradingRuleSetVersionEntity::getNumber).orElse(null),
                version.map(GradingRuleSetVersionEntity::getValidFromCycleId).orElse(null));
    }

    private Assignment assignmentOf(SectionKind kind, Long sectionId) {
        return switch (kind) {
            case PROGRAM -> {
                var section = sectionFinder.findProgramSectionEntity(sectionId);
                yield new Assignment(section.getGradingRuleSetId(), section.effectiveGradingRuleSetId());
            }
            case COURSE -> {
                var section = sectionFinder.findCourseSectionEntity(sectionId);
                yield new Assignment(section.getGradingRuleSetId(), section.effectiveGradingRuleSetId());
            }
        };
    }

    private record Assignment(Long sectionLevelId, Long effectiveId) {
    }
}

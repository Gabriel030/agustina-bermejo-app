package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.api.TermPeriodFinder;
import com.red_escuela.backend.evaluation.domain.ResolvedGradingRuleSet;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetVersionEntity;
import com.red_escuela.backend.evaluation.repository.GradingRuleSetRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.Optional;

@Component
public class SectionGradingRuleSetResolver {

    private final GradingRuleSetRepository repository;
    private final GradingRuleSetMapper mapper;
    private final TermPeriodFinder termPeriodFinder;

    public SectionGradingRuleSetResolver(GradingRuleSetRepository repository, GradingRuleSetMapper mapper,
                                         TermPeriodFinder termPeriodFinder) {
        this.repository = repository;
        this.mapper = mapper;
        this.termPeriodFinder = termPeriodFinder;
    }

    @Transactional(readOnly = true)
    public Optional<GradingRuleSetVersionEntity> findApplicableVersion(Long gradingRuleSetId, LocalDate sectionTermStart) {
        if (gradingRuleSetId == null) {
            return Optional.empty();
        }
        return repository.findById(gradingRuleSetId).stream()
                .flatMap(ruleSet -> ruleSet.getVersions().stream())
                .filter(GradingRuleSetVersionEntity::isPublished)
                .filter(version -> isInForceAt(version, sectionTermStart))
                .max(Comparator.comparingInt(GradingRuleSetVersionEntity::getNumber));
    }

    @Transactional(readOnly = true)
    public Optional<ResolvedGradingRuleSet> resolve(Long gradingRuleSetId, LocalDate sectionTermStart) {
        return findApplicableVersion(gradingRuleSetId, sectionTermStart)
                .map(version -> new ResolvedGradingRuleSet(version.getId(), mapper.toRuleSet(version)));
    }

    private boolean isInForceAt(GradingRuleSetVersionEntity version, LocalDate sectionTermStart) {
        Long validFromCycleId = version.getValidFromCycleId();
        if (validFromCycleId == null) {
            return true;
        }
        LocalDate validFrom = termPeriodFinder.findPeriod(validFromCycleId).startDate().toLocalDate();
        return !sectionTermStart.isBefore(validFrom);
    }
}

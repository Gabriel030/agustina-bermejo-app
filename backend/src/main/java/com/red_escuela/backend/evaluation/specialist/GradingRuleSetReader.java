package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetFilter;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetSummaryResponse;
import com.red_escuela.backend.evaluation.entity.GradingRuleFamily;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetEntity;
import com.red_escuela.backend.evaluation.repository.GradingRuleSetRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Service
public class GradingRuleSetReader {

    private final GradingRuleSetRepository repository;
    private final GradingRuleSetKeeper keeper;
    private final GradingRuleSetMapper mapper;

    public GradingRuleSetReader(GradingRuleSetRepository repository, GradingRuleSetKeeper keeper, GradingRuleSetMapper mapper) {
        this.repository = repository;
        this.keeper = keeper;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<GradingRuleSetSummaryResponse> list(GradingRuleSetFilter filter) {
        Optional<GradingRuleFamily> family = filter.familyOrEmpty();
        List<GradingRuleSetEntity> ruleSets = family
                .map(repository::findAllByFamilyOrderByUpdatedAtDescIdDesc)
                .orElseGet(repository::findAllByOrderByUpdatedAtDescIdDesc);
        GradingRuleFamily defaultFamily = family.orElse(GradingRuleFamily.GRADES);
        Stream<GradingRuleSetSummaryResponse> stored = ruleSets.stream().map(mapper::toSummaryResponse);
        return Stream.concat(Stream.of(mapper.systemDefaultSummary(defaultFamily)), stored).toList();
    }

    @Transactional(readOnly = true)
    public GradingRuleSetDetailResponse get(Long ruleSetId) {
        return mapper.toDetailResponse(keeper.findRequired(ruleSetId));
    }
}

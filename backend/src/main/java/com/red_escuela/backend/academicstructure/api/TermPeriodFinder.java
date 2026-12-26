package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.api.TermNotFoundException;
import com.red_escuela.backend.academicstructure.repository.TermRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.red_escuela.backend.shared.domain.StatusType;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@Transactional(readOnly = true)
public class TermPeriodFinder {

    private final TermRepository termRepository;

    public TermPeriodFinder(TermRepository termRepository) {
        this.termRepository = termRepository;
    }

    public TermPeriodView findPeriod(Long termId) {
        Term term = termRepository.findById(termId).orElseThrow(() -> new TermNotFoundException(termId));
        return new TermPeriodView(term.getId(), term.getStartDate(), term.getEndDate());
    }

    public Optional<TermPeriodView> findNextTermStartingAfter(LocalDateTime moment) {
        return termRepository.findFirstByStatusAndStartDateGreaterThanOrderByStartDateAsc(StatusType.ACTIVE, moment)
                .map(term -> new TermPeriodView(term.getId(), term.getStartDate(), term.getEndDate()));
    }

    public boolean existsActiveTermEndedBetween(LocalDate fromInclusive, LocalDate untilInclusive) {
        return termRepository.existsByStatusAndEndDateGreaterThanEqualAndEndDateLessThan(StatusType.ACTIVE,
                fromInclusive.atStartOfDay(), untilInclusive.plusDays(1).atStartOfDay());
    }

    public Map<Long, TermPeriodView> findPeriods(Collection<Long> termIds) {
        if (termIds.isEmpty()) {
            return Map.of();
        }
        return termRepository.findAllById(termIds).stream()
                .map(term -> new TermPeriodView(term.getId(), term.getStartDate(), term.getEndDate()))
                .collect(Collectors.toMap(TermPeriodView::termId, Function.identity()));
    }
}

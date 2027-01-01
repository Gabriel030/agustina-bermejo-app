package com.red_escuela.backend.academicstructure.service;

import java.util.Optional;
import java.time.LocalDate;
import com.red_escuela.backend.academicstructure.entity.CourseEditionPeriod;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.exception.TermNotOpenForOfferingException;
import com.red_escuela.backend.shared.domain.StatusType;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;

@Component
public class TermOfferingGuard {

    private final Clock clock;

    public TermOfferingGuard(Clock clock) {
        this.clock = clock;
    }

    public void requireCycleOpenForOffering(AcademicOfferingCycle cycle) {
        var editionEnd = Optional.ofNullable(cycle.getCoursePeriod()).map(CourseEditionPeriod::getEndDate);
        if (editionEnd.isEmpty()) {
            requireTermOpenForOffering(cycle.getTerm());
            return;
        }
        if (cycle.getTerm().getStatus() == StatusType.INACTIVE || editionEnd.get().isBefore(LocalDate.now(clock))) {
            throw new TermNotOpenForOfferingException(cycle.getTerm().getId());
        }
    }

    public void requireTermOpenForOffering(Term term) {
        boolean ended = term.getEndDate() != null && term.getEndDate().isBefore(LocalDateTime.now(clock));
        if (term.getStatus() == StatusType.INACTIVE || ended) {
            throw new TermNotOpenForOfferingException(term.getId());
        }
    }
}

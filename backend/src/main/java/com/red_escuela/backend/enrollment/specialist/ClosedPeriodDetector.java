package com.red_escuela.backend.enrollment.specialist;

import com.red_escuela.backend.academicstructure.api.TermPeriodFinder;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Service;

@Service
public class ClosedPeriodDetector {

    static final int CLOSURE_WINDOW_DAYS = 7;

    private final TermPeriodFinder termPeriodFinder;
    private final Clock clock;

    public ClosedPeriodDetector(TermPeriodFinder termPeriodFinder, Clock clock) {
        this.termPeriodFinder = termPeriodFinder;
        this.clock = clock;
    }

    public boolean hasPeriodClosedRecently() {
        LocalDate today = LocalDate.now(clock);
        return termPeriodFinder.existsActiveTermEndedBetween(today.minusDays(CLOSURE_WINDOW_DAYS), today.minusDays(1));
    }
}

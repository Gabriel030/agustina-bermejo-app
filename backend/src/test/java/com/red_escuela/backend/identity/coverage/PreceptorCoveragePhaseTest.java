package com.red_escuela.backend.identity.coverage;

import com.red_escuela.backend.identity.entity.PreceptorCoveragePhase;
import com.red_escuela.backend.identity.entity.PreceptorCoverageStatus;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class PreceptorCoveragePhaseTest {

    private static final LocalDate STARTS_ON = LocalDate.of(2027, 5, 10);
    private static final LocalDate ENDS_ON = LocalDate.of(2027, 5, 20);

    private PreceptorCoveragePhase phaseOn(PreceptorCoverageStatus status, LocalDate today) {
        return PreceptorCoveragePhase.of(status, STARTS_ON, ENDS_ON, today);
    }

    @Test
    void activeCoverageIsUpcomingUntilTheDayBeforeItStarts() {
        assertThat(phaseOn(PreceptorCoverageStatus.ACTIVE, STARTS_ON.minusDays(1))).isEqualTo(PreceptorCoveragePhase.UPCOMING);
    }

    @Test
    void activeCoverageIsCurrentFromTheStartDayThroughTheEndDayInclusive() {
        assertThat(phaseOn(PreceptorCoverageStatus.ACTIVE, STARTS_ON)).isEqualTo(PreceptorCoveragePhase.CURRENT);
        assertThat(phaseOn(PreceptorCoverageStatus.ACTIVE, ENDS_ON)).isEqualTo(PreceptorCoveragePhase.CURRENT);
    }

    @Test
    void activeCoverageIsExpiredTheDayAfterItEnds() {
        assertThat(phaseOn(PreceptorCoverageStatus.ACTIVE, ENDS_ON.plusDays(1))).isEqualTo(PreceptorCoveragePhase.EXPIRED);
    }

    @Test
    void closedCoveragesKeepTheirClosedPhaseOnAnyDate() {
        for (LocalDate day : new LocalDate[] {STARTS_ON.minusDays(1), STARTS_ON, ENDS_ON.plusDays(1)}) {
            assertThat(phaseOn(PreceptorCoverageStatus.ENDED_EARLY, day)).isEqualTo(PreceptorCoveragePhase.ENDED_EARLY);
            assertThat(phaseOn(PreceptorCoverageStatus.CANCELLED, day)).isEqualTo(PreceptorCoveragePhase.CANCELLED);
        }
    }
}

package com.red_escuela.backend.attendance.policy;

import com.red_escuela.backend.attendance.exception.ReinstatementLimitReachedException;
import com.red_escuela.backend.attendance.exception.ReinstatementNotConfiguredException;
import com.red_escuela.backend.attendance.exception.ReinstatementReasonRequiredException;
import com.red_escuela.backend.attendance.exception.ReinstatementReasonTooLongException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReinstatementPolicyTest {

    private final ReinstatementPolicy policy = new ReinstatementPolicy();

    @Test
    void reasonIsTrimmedAndRequired() {
        assertThat(policy.normalizedReason("  Certificado médico  ")).isEqualTo("Certificado médico");
        assertThatThrownBy(() -> policy.normalizedReason("   ")).isInstanceOf(ReinstatementReasonRequiredException.class);
        assertThatThrownBy(() -> policy.normalizedReason(null)).isInstanceOf(ReinstatementReasonRequiredException.class);
    }

    @Test
    void reasonCannotExceedFiveHundredCharacters() {
        assertThat(policy.normalizedReason("x".repeat(500))).hasSize(500);
        assertThatThrownBy(() -> policy.normalizedReason("x".repeat(501))).isInstanceOf(ReinstatementReasonTooLongException.class);
    }

    @Test
    void withoutALimitReinstatementIsDisabled() {
        assertThatThrownBy(() -> policy.requireWithinLimit(null, 0)).isInstanceOf(ReinstatementNotConfiguredException.class);
    }

    @Test
    void theLimitCountsReinstatementsAlreadyGranted() {
        policy.requireWithinLimit(2, 1);
        assertThatThrownBy(() -> policy.requireWithinLimit(2, 2)).isInstanceOf(ReinstatementLimitReachedException.class);
    }
}

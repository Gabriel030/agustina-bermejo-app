package com.red_escuela.backend.shared.validation;

import com.red_escuela.backend.academicstructure.dto.RejectCycleRequest;
import com.red_escuela.backend.academicstructure.dto.RejectSubjectRequest;
import com.red_escuela.backend.enrollment.dto.RejectProgramEnrollmentApplicationRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RemainingRejectionReasonMinimumLengthTest {

    private static final String NINE = "abcdefghi";
    private static final String TEN = "abcdefghij";

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void cycleRejectionNeedsAtLeastTenCharacters() {
        assertThat(validator.validate(new RejectCycleRequest(NINE))).hasSize(1);
        assertThat(validator.validate(new RejectCycleRequest(TEN))).isEmpty();
    }

    @Test
    void subjectRejectionNeedsAtLeastTenCharacters() {
        assertThat(validator.validate(new RejectSubjectRequest(NINE))).hasSize(1);
        assertThat(validator.validate(new RejectSubjectRequest(TEN))).isEmpty();
    }

    @Test
    void programEnrollmentApplicationRejectionNeedsAtLeastTenCharacters() {
        assertThat(validator.validate(new RejectProgramEnrollmentApplicationRequest(NINE))).hasSize(1);
        assertThat(validator.validate(new RejectProgramEnrollmentApplicationRequest(TEN))).isEmpty();
    }
}

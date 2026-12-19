package com.red_escuela.backend.shared.validation;

import com.red_escuela.backend.evaluation.dto.RejectSectionEvaluationConfigRequest;
import com.red_escuela.backend.graduation.certificate.intermediatetitle.dto.RejectIntermediateTitleCertificateRequest;
import com.red_escuela.backend.graduation.dto.RejectGraduationRequestRequest;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RejectionReasonMinimumLengthTest {

    private static final String NINE = "abcdefghi";
    private static final String TEN = "abcdefghij";

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void graduationRequestRejectionNeedsAtLeastTenCharacters() {
        assertThat(validator.validate(new RejectGraduationRequestRequest(NINE))).hasSize(1);
        assertThat(validator.validate(new RejectGraduationRequestRequest(TEN))).isEmpty();
    }

    @Test
    void sectionEvaluationConfigRejectionNeedsAtLeastTenCharacters() {
        assertThat(validator.validate(new RejectSectionEvaluationConfigRequest(NINE))).hasSize(1);
        assertThat(validator.validate(new RejectSectionEvaluationConfigRequest(TEN))).isEmpty();
    }

    @Test
    void intermediateTitleCertificateRejectionNeedsAtLeastTenCharacters() {
        assertThat(validator.validate(new RejectIntermediateTitleCertificateRequest(NINE))).hasSize(1);
        assertThat(validator.validate(new RejectIntermediateTitleCertificateRequest(TEN))).isEmpty();
    }
}

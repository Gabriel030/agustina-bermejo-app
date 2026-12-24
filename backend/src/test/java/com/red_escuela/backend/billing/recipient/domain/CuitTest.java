package com.red_escuela.backend.billing.recipient.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.red_escuela.backend.billing.recipient.exception.InvalidCuitException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

class CuitTest {

    @Test
    void givenValidCuitWithHyphens_whenParsing_thenKeepsElevenDigits() {
        Cuit cuit = Cuit.parse("20-12345678-6");

        assertThat(cuit.value()).isEqualTo("20123456786");
    }

    @Test
    void givenValidCuitWithoutHyphens_whenParsing_thenIsAccepted() {
        assertThat(Cuit.parse("20123456786").value()).isEqualTo("20123456786");
    }

    @Test
    void givenCuit_whenFormatting_thenInsertsHyphens() {
        assertThat(Cuit.parse("20123456786").formatted()).isEqualTo("20-12345678-6");
    }

    @ParameterizedTest
    @ValueSource(strings = {"20-12345678-5", "20-12345679-6", "20-12345678-0", "21-12345678-6"})
    void givenCuitWithOneDigitChanged_whenParsing_thenIsRejected(String raw) {
        assertThatThrownBy(() -> Cuit.parse(raw)).isInstanceOf(InvalidCuitException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"2012345678", "201234567860", "2-0123456786", "20-1234567-86", "20-12345678-6-", "2O123456786", " 20123456786", "20/12345678/6"})
    void givenWrongLengthOrShape_whenParsing_thenIsRejected(String raw) {
        assertThatThrownBy(() -> Cuit.parse(raw)).isInstanceOf(InvalidCuitException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    void givenNullOrEmpty_whenParsing_thenIsRejected(String raw) {
        assertThatThrownBy(() -> Cuit.parse(raw)).isInstanceOf(InvalidCuitException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"20-12345678-6", "23-12345678-5", "24-12345678-1", "27-12345678-0", "30-12345678-1", "33-12345678-0", "34-12345678-7"})
    void givenAllowedPrefixesWithCorrectVerifier_whenParsing_thenAreAccepted(String raw) {
        assertThat(Cuit.parse(raw).value()).hasSize(11);
    }

    @Test
    void givenUnknownPrefixWithCorrectVerifier_whenParsing_thenIsRejected() {
        assertThatThrownBy(() -> Cuit.parse("10-12345678-0")).isInstanceOf(InvalidCuitException.class);
    }

    @Test
    void givenVerifierThatWouldBeTen_whenParsing_thenIsRejected() {
        assertThatThrownBy(() -> Cuit.parse("20-00000001-0")).isInstanceOf(InvalidCuitException.class);
    }
}

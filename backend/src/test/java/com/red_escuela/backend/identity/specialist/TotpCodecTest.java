package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.util.Base32;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class TotpCodecTest {

    private static final String RFC_SECRET = Base32.encode("12345678901234567890".getBytes(StandardCharsets.US_ASCII));

    private final TotpCodec codec = new TotpCodec();

    @Test
    void matchesTheRfc6238VectorAtTimeFiftyNine() {
        assertThat(codec.matchingStep(RFC_SECRET, "287082", 59_000L, 0)).hasValue(1);
    }

    @Test
    void matchesTheRfc6238VectorAtAnotherTime() {
        assertThat(codec.matchingStep(RFC_SECRET, "081804", 1111111109_000L, 0)).hasValue(37037036);
    }

    @Test
    void acceptsOneStepOfClockDriftInEitherDirection() {
        long now = 1111111109_000L;
        assertThat(codec.matchingStep(RFC_SECRET, "081804", now + 30_000L, 0)).isPresent();
        assertThat(codec.matchingStep(RFC_SECRET, "081804", now - 30_000L, 0)).isPresent();
        assertThat(codec.matchingStep(RFC_SECRET, "081804", now + 90_000L, 0)).isEmpty();
    }

    @Test
    void rejectsAStepAtOrBeforeTheLastUsedOne() {
        assertThat(codec.matchingStep(RFC_SECRET, "081804", 1111111109_000L, 37037036)).isEmpty();
    }

    @Test
    void rejectsMalformedCodes() {
        assertThat(codec.matchingStep(RFC_SECRET, "12345", 59_000L, 0)).isEmpty();
        assertThat(codec.matchingStep(RFC_SECRET, "abcdef", 59_000L, 0)).isEmpty();
        assertThat(codec.matchingStep(RFC_SECRET, null, 59_000L, 0)).isEmpty();
    }

    @Test
    void buildsAProvisioningUriReadableByAuthenticatorApps() {
        String uri = codec.provisioningUri("Red Escuela", "admin@example.com", "ABC234");

        assertThat(uri).isEqualTo("otpauth://totp/Red%20Escuela:admin%40example.com?secret=ABC234&issuer=Red%20Escuela&algorithm=SHA1&digits=6&period=30");
    }

    @Test
    void generatesTwentyByteSecretsThatDiffer() {
        String first = codec.newSecret();

        assertThat(Base32.decode(first)).hasSize(20);
        assertThat(codec.newSecret()).isNotEqualTo(first);
    }
}

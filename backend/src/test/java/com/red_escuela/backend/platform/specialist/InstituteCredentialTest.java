package com.red_escuela.backend.platform.specialist;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InstituteCredentialTest {

    private final InstituteCredentialGenerator generator = new InstituteCredentialGenerator();
    private final InstituteCredentialHasher hasher = new InstituteCredentialHasher();

    @Test
    void generatedCredentialsAreLongAndDistinct() {
        String first = generator.generate();
        String second = generator.generate();

        assertThat(first).startsWith("ic_").hasSizeGreaterThanOrEqualTo(40);
        assertThat(first).isNotEqualTo(second);
    }

    @Test
    void hashIsStableHexAndDoesNotContainTheCredential() {
        String credential = generator.generate();

        String hash = hasher.hash(credential);

        assertThat(hash).hasSize(64).matches("[0-9a-f]+").doesNotContain(credential);
        assertThat(hasher.hash(credential)).isEqualTo(hash);
        assertThat(hasher.hash(credential + "x")).isNotEqualTo(hash);
    }
}

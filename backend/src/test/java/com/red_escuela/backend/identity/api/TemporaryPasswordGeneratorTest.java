package com.red_escuela.backend.identity.api;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class TemporaryPasswordGeneratorTest {

    private final TemporaryPasswordGenerator generator = new TemporaryPasswordGenerator();

    @Test
    void everyPasswordMeetsTheStrictestPasswordPolicy() {
        for (int i = 0; i < 500; i++) {
            String password = generator.generate();
            assertThat(password).hasSize(14);
            assertThat(password.chars().anyMatch(Character::isUpperCase)).isTrue();
            assertThat(password.chars().anyMatch(Character::isLowerCase)).isTrue();
            assertThat(password.chars().anyMatch(Character::isDigit)).isTrue();
        }
    }

    @Test
    void passwordsAvoidLookAlikeCharacters() {
        for (int i = 0; i < 500; i++) {
            assertThat(generator.generate()).doesNotContainPattern("[0O1lI]");
        }
    }

    @Test
    void passwordsDoNotRepeat() {
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 2000; i++) {
            assertThat(seen.add(generator.generate())).isTrue();
        }
    }
}

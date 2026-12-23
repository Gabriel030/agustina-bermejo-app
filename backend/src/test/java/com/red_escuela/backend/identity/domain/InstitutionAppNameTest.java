package com.red_escuela.backend.identity.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class InstitutionAppNameTest {

    @Test
    void nameWithTwelveCharactersOrLessIsItsOwnShortName() {
        InstitutionAppName appName = InstitutionAppName.of("Colegio Sur");

        assertThat(appName.shortName()).isEqualTo("Colegio Sur");
        assertThat(InstitutionAppName.of("Escuela Uno").shortName()).isEqualTo("Escuela Uno");
    }

    @Test
    void nameOfExactlyTwelveCharactersIsKept() {
        assertThat(InstitutionAppName.of("Abcdef Ghijk").shortName()).isEqualTo("Abcdef Ghijk");
    }

    @Test
    void longNameWithSeveralWordsUsesFirstWordAndSecondInitial() {
        InstitutionAppName appName = InstitutionAppName.of("Agustina Bermejo");

        assertThat(appName.name()).isEqualTo("Agustina Bermejo");
        assertThat(appName.shortName()).isEqualTo("Agustina B.");
    }

    @Test
    void longSingleWordIsTruncatedToTwelveCharacters() {
        assertThat(InstitutionAppName.of("Establecimiento").shortName()).isEqualTo("Establecimie");
    }

    @Test
    void blankNameFallsBackToTheDefaultName() {
        assertThat(InstitutionAppName.of("  ").name()).isEqualTo("Agustina Bermejo");
        assertThat(InstitutionAppName.of(null).shortName()).isEqualTo("Agustina B.");
    }

    @Test
    void surroundingWhitespaceIsTrimmed() {
        assertThat(InstitutionAppName.of("  Colegio Sur ").name()).isEqualTo("Colegio Sur");
    }
}

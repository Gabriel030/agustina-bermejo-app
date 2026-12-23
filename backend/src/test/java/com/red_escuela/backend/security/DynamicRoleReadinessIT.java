package com.red_escuela.backend.security;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DynamicRoleReadinessIT {

    private static final Path GAPS = Path.of("src/test/resources/security/role-readiness-gaps.txt");
    private static final Path MAIN_SOURCE = Path.of("src/main/java/com/red_escuela/backend");
    private static final int FIELDS = 4;

    private record Gap(String id, Path file, String needle) {

        static Gap parse(String line) {
            String[] fields = line.split("\\s\\|\\s", FIELDS);
            assertThat(fields).as("gap line must have %s fields: %s", FIELDS, line).hasSize(FIELDS);
            return new Gap(fields[0].trim(), MAIN_SOURCE.resolve(fields[1].trim()), fields[2].trim());
        }

        boolean isStillTrue() {
            return Files.exists(file) && read(file).contains(needle);
        }
    }

    @Test
    void givenListedGaps_whenCheckingEachOneAgainstTheSource_thenAllAreStillTrue() {
        List<Gap> gaps = gaps();

        List<String> closed = gaps.stream().filter(gap -> !gap.isStillTrue()).map(Gap::id).toList();

        assertThat(closed).as("gaps no longer true: delete their line from role-readiness-gaps.txt: %s", closed).isEmpty();
    }

    @Test
    void givenListedGaps_whenReadingThem_thenHaveUniqueIdsAndCoverTheFailOpenAndFailClosedFamilies() {
        List<String> ids = gaps().stream().map(Gap::id).toList();

        assertThat(ids).doesNotHaveDuplicates();
        assertThat(ids).anyMatch(id -> id.startsWith("H1-"));
        assertThat(ids).anyMatch(id -> id.startsWith("H2-"));
    }

    private static List<Gap> gaps() {
        return read(GAPS).lines().filter(line -> !line.isBlank()).map(Gap::parse).toList();
    }

    private static String read(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

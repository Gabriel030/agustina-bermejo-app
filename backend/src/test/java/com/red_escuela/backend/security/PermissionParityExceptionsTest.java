package com.red_escuela.backend.security;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PermissionParityExceptionsTest {

    private static final Path EXCEPTIONS = Path.of("src", "test", "resources", "security", "permission-parity-exceptions.csv");
    private static final String HEADER = "role,endpoint,legacy,enforce,issue";
    private static final String INTENTIONAL_EXCEPTION = "DIRECTOR,(GET|POST|PUT|PATCH|DELETE) /\\S+,DENIED,ALLOWED,#1216";

    @Test
    void everyDeclaredExceptionIsTheDirectorGainingAccessThroughTheGrid() throws IOException {
        List<String> lines = Files.readAllLines(EXCEPTIONS);

        assertThat(lines.get(0)).isEqualTo(HEADER);
        List<String> declared = lines.subList(1, lines.size()).stream().filter(line -> !line.isBlank()).toList();
        assertThat(declared).isNotEmpty().doesNotHaveDuplicates();
        assertThat(declared).allSatisfy(line -> assertThat(line).matches(INTENTIONAL_EXCEPTION));
    }

    @Test
    void anExceptionOfAnotherRoleOrDirectionDoesNotMatchTheIntentionalPattern() {
        assertThat("PRECEPTOR,GET /students,DENIED,ALLOWED,#1216").doesNotMatch(INTENTIONAL_EXCEPTION);
        assertThat("DIRECTOR,GET /students,ALLOWED,DENIED,#1216").doesNotMatch(INTENTIONAL_EXCEPTION);
        assertThat("DIRECTOR,GET /students,DENIED,ALLOWED,#1300").doesNotMatch(INTENTIONAL_EXCEPTION);
        assertThat("DIRECTOR,GET /students,DENIED,ALLOWED,#1216").matches(INTENTIONAL_EXCEPTION);
    }
}

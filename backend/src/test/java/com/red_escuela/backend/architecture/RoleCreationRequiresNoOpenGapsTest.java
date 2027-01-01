package com.red_escuela.backend.architecture;

import com.red_escuela.backend.identity.controller.RoleController;
import org.junit.jupiter.api.Test;
import org.springframework.web.bind.annotation.PostMapping;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class RoleCreationRequiresNoOpenGapsTest {

    private static final Path GAPS = Path.of("src/test/resources/security/role-readiness-gaps.txt");

    @Test
    void rolesCanBeCreatedOnlyWithoutOpenReadinessGaps() throws IOException {
        boolean createsRoles = Arrays.stream(RoleController.class.getDeclaredMethods())
                .anyMatch(method -> method.isAnnotationPresent(PostMapping.class));

        assertThat(createsRoles).isTrue();
        assertThat(Files.readString(GAPS)).isBlank();
    }
}

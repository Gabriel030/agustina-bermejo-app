package com.red_escuela.backend.architecture;

import com.red_escuela.backend.shared.time.RawNowRule;
import com.red_escuela.backend.testsupport.ImportedApplicationClasses;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.library.freeze.FreezingArchRule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RoleNameLiteralRuleTest {

    private static final JavaClasses MAIN_CLASSES = RawNowRule.importMainClasses();

    @Test
    void givenMainSources_whenCheckingRoleNameLiterals_thenNoneBeyondTheFrozenBaseline() {
        FreezingArchRule.freeze(RoleNameLiteralRule.noRoleNameLiteralOutsideFixedRoles(RoleNameLiteralRule.MAIN_SOURCE_ROOT)).check(MAIN_CLASSES);
    }

    @Test
    void givenSourceWithRoleNames_whenScanningLiterals_thenOnlyExactRoleNamesAreFound(@TempDir Path sourceRoot) throws IOException {
        Path source = sourceRoot.resolve("X.java");
        Files.writeString(source, "class X { String a = \"DIRECTOR\"; String b = \"DIRECTOR_X\"; String c = \"other\"; String d = \"PLATFORM_ADMIN\"; }");

        assertThat(RoleNameLiteralRule.roleNameLiteralsIn(source)).containsExactly("\"DIRECTOR\"", "\"PLATFORM_ADMIN\"");
    }

    @Test
    void givenFixtureWithRoleNameLiteral_whenCheckingTheRule_thenItIsReported(@TempDir Path sourceRoot) throws IOException {
        JavaClasses fixture = ImportedApplicationClasses.fixturesIn("com.red_escuela.backend.architecture.fixture.permission");
        Path source = sourceRoot.resolve("com/red_escuela/backend/architecture/fixture/permission/RoleDecidingFixture.java");
        Files.createDirectories(source.getParent());
        Files.writeString(source, "class Y { String a = \"DOCENTE\"; }");

        assertThatThrownBy(() -> RoleNameLiteralRule.noRoleNameLiteralOutsideFixedRoles(sourceRoot).check(fixture))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("\"DOCENTE\"");
    }
}

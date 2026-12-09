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

class PermissionRulesTest {

    private static final JavaClasses MAIN_CLASSES = RawNowRule.importMainClasses();

    private static JavaClasses fixtures() {
        return ImportedApplicationClasses.fixturesIn(ArchitectureRules.ROOT + ".architecture.fixture.permission");
    }

    @Test
    void noPreAuthorizeDecidesByRole() {
        FreezingArchRule.freeze(PermissionRules.noPreAuthorizeDecidesByRole()).check(MAIN_CLASSES);
    }

    @Test
    void preAuthorizeRuleDetectsRoleAndAuthorityExpressionsIncludingMetaAnnotations() {
        assertThatThrownBy(() -> PermissionRules.noPreAuthorizeDecidesByRole().check(fixtures()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("RoleDecidingFixture.decidesByRole()")
                .hasMessageContaining("RoleDecidingFixture.decidesByAuthority()")
                .hasMessageContaining("RoleDecidingFixture.decidesByRoleThroughMetaAnnotation()")
                .hasMessageContaining("RoleDecidingFixture.mixesFixedRoleWithGridRole()")
                .hasMessageContaining("RoleDecidingFixture.mixesDocenteWithGridRoleInSelfService()")
                .hasMessageContaining("RoleDecidingFixture.decidesByDocenteOutsideSelfService()")
                .hasMessageContaining("RoleDecidingFixture.mixesSelfServiceAndOtherPathsInTheSameMapping()")
                .hasMessageContaining("ForeignPrefixFixture.selfServiceLookingPathUnderAnotherClassPrefix()")
                .hasMessageNotContaining("keepsDocenteFixedInSelfService")
                .hasMessageNotContaining("keepsFixedRolesOutsideTheGrid")
                .hasMessageNotContaining("onlyAuthenticates");
    }

    @Test
    void noPermissionGateCallCarriesLegacyRoles() {
        FreezingArchRule.freeze(PermissionRules.noPermissionGateCallCarriesLegacyRoles()).check(MAIN_CLASSES);
    }

    @Test
    void legacyRolesRuleDetectsTheAttributeAndTheGateCallWithRoles() {
        assertThatThrownBy(() -> PermissionRules.noPermissionGateCallCarriesLegacyRoles().check(fixtures()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("LegacyRolesFixture.carriesLegacyRoles() declares legacyRoles")
                .hasMessageContaining("LegacyRolesFixture.callsGateWithLegacyRoles(")
                .hasMessageNotContaining("carriesNoLegacyRoles")
                .hasMessageNotContaining("callsGateWithoutLegacyRoles");
    }

    @Test
    void noRoleLiteralOutsideAuthentication() {
        FreezingArchRule.freeze(PermissionRules.noRoleLiteralOutsideAuthentication(PermissionRules.MAIN_SOURCE_ROOT)).check(MAIN_CLASSES);
    }

    @Test
    void roleLiteralRuleDetectsRoleLiteralsAndIgnoresErrorCodesAndOtherStrings(@TempDir Path sourceRoot) throws IOException {
        Path source = sourceRoot.resolve("com/red_escuela/backend/architecture/fixture/permission/RoleDecidingFixture.java");
        Files.createDirectories(source.getParent());
        Files.writeString(source, "class X { String a = \"ROLE_DOCENTE\"; String b = \"ROLE_INVALID\"; String c = \"ROLE_\"; String d = \"other\"; }");

        assertThatThrownBy(() -> PermissionRules.noRoleLiteralOutsideAuthentication(sourceRoot).check(fixtures()))
                .isInstanceOf(AssertionError.class)
                .hasMessageContaining("contains the literal \"ROLE_DOCENTE\"")
                .hasMessageContaining("contains the literal \"ROLE_\"")
                .hasMessageNotContaining("ROLE_INVALID")
                .hasMessageNotContaining("other");
        assertThat(PermissionRules.roleLiteralsIn(source)).hasSize(2);
    }
}

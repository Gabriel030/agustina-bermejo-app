package com.red_escuela.backend.identity.infrastructure;

import com.red_escuela.backend.shared.permission.InMemoryPermissionPolicyStore;
import com.red_escuela.backend.shared.permission.PermissionGate;
import com.red_escuela.backend.shared.permission.PermissionMode;
import com.red_escuela.backend.shared.permission.PermissionSnapshot;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Clock;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class SensitiveFieldVisibilityTest {

    private static final String WITHDRAWAL_REASON = SensitiveFieldVisibility.WITHDRAWAL_REASON_PERMISSION;
    private static final String FAILED_ATTEMPTS = SensitiveFieldVisibility.FAILED_LOGIN_ATTEMPTS_PERMISSION;
    private static final Set<String> ALL_CODES = Set.of(WITHDRAWAL_REASON, FAILED_ATTEMPTS);

    private final InMemoryPermissionPolicyStore store = new InMemoryPermissionPolicyStore();
    private final SensitiveFieldVisibility visibility = new SensitiveFieldVisibility(
            new PermissionGate(new PermissionSnapshotCache(store, Clock.systemUTC()), (role, permission, legacy, granted) -> { }));

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void actAs(String... roles) {
        var authorities = Arrays.stream(roles).map(role -> new SimpleGrantedAuthority("ROLE_" + role)).toList();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("1", "n/a", authorities));
    }

    private void gridIs(PermissionMode mode, Map<String, Set<String>> grants) {
        Map<String, PermissionMode> modes = Map.of(
                "ADMINISTRATIVO|identity", mode,
                "SUBDIRECTOR|identity", mode,
                "PRECEPTOR|identity", mode,
                "DIRECTOR|identity", mode);
        store.replace(new PermissionSnapshot(grants, modes, ALL_CODES));
    }

    @Test
    void givenLegacyMode_whenDirectorAsks_thenSeesBothSensitiveFields() {
        gridIs(PermissionMode.LEGACY, Map.of());
        actAs("DIRECTOR");

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isTrue();
        assertThat(visibility.currentActorSeesStaffFailedLoginAttempts()).isTrue();
    }

    @Test
    void givenLegacyMode_whenAdministrativeAsks_thenSeesReasonButNotFailedAttempts() {
        gridIs(PermissionMode.LEGACY, Map.of());
        actAs("ADMINISTRATIVO");

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isTrue();
        assertThat(visibility.currentActorSeesStaffFailedLoginAttempts()).isFalse();
    }

    @Test
    void givenLegacyMode_whenDeputyDirectorAsks_thenDoesNotSeeWithdrawalReason() {
        gridIs(PermissionMode.LEGACY, Map.of());
        actAs("SUBDIRECTOR");

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isFalse();
    }

    @Test
    void givenLegacyMode_whenDeputyDirectorAlsoHoldsAdministrativeRole_thenDoesNotSeeWithdrawalReason() {
        gridIs(PermissionMode.LEGACY, Map.of());
        actAs("SUBDIRECTOR", "ADMINISTRATIVO");

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isFalse();
    }

    @Test
    void givenLegacyMode_whenPreceptorAsks_thenSeesNeitherField() {
        gridIs(PermissionMode.LEGACY, Map.of("PRECEPTOR", ALL_CODES));
        actAs("PRECEPTOR");

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isFalse();
        assertThat(visibility.currentActorSeesStaffFailedLoginAttempts()).isFalse();
    }

    @Test
    void givenEnforceMode_whenGridGrantsWithdrawalReasonToPreceptor_thenPreceptorSeesIt() {
        gridIs(PermissionMode.ENFORCE, Map.of("PRECEPTOR", Set.of(WITHDRAWAL_REASON)));
        actAs("PRECEPTOR");

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isTrue();
    }

    @Test
    void givenEnforceMode_whenGridDoesNotGrantWithdrawalReasonToAdministrative_thenAdministrativeDoesNotSeeIt() {
        gridIs(PermissionMode.ENFORCE, Map.of());
        actAs("ADMINISTRATIVO");

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isFalse();
    }

    @Test
    void givenEnforceMode_whenGridGrantsWithdrawalReasonToAdministrative_thenDeputyDirectorStillDoesNotInheritIt() {
        gridIs(PermissionMode.ENFORCE, Map.of("ADMINISTRATIVO", Set.of(WITHDRAWAL_REASON)));
        actAs("SUBDIRECTOR", "ADMINISTRATIVO");

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isFalse();
    }

    @Test
    void givenEnforceMode_whenGridGrantsWithdrawalReasonToDeputyDirector_thenDeputyDirectorSeesIt() {
        gridIs(PermissionMode.ENFORCE, Map.of("SUBDIRECTOR", Set.of(WITHDRAWAL_REASON)));
        actAs("SUBDIRECTOR");

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isTrue();
    }

    @Test
    void givenEnforceMode_whenGridGrantsFailedAttemptsToAdministrative_thenAdministrativeSeesThem() {
        gridIs(PermissionMode.ENFORCE, Map.of("ADMINISTRATIVO", Set.of(FAILED_ATTEMPTS)));
        actAs("ADMINISTRATIVO");

        assertThat(visibility.currentActorSeesStaffFailedLoginAttempts()).isTrue();
    }

    @Test
    void givenEnforceMode_whenGridDoesNotGrantFailedAttemptsToDeputyDirector_thenDeputyDirectorDoesNotSeeThem() {
        gridIs(PermissionMode.ENFORCE, Map.of("SUBDIRECTOR", Set.of()));
        actAs("SUBDIRECTOR");

        assertThat(visibility.currentActorSeesStaffFailedLoginAttempts()).isFalse();
    }

    @Test
    void givenEnforceMode_whenDirectorAsks_thenSeesBothFieldsBecauseDirectorHoldsEveryPermission() {
        gridIs(PermissionMode.ENFORCE, Map.of());
        actAs("DIRECTOR");

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isTrue();
        assertThat(visibility.currentActorSeesStaffFailedLoginAttempts()).isTrue();
    }

    @Test
    void givenEnforceMode_whenDirectorIsSeededInTheGridWithoutImplicitCodes_thenDirectorSeesBothFields() {
        gridIs(PermissionMode.ENFORCE, Map.of("DIRECTOR", ALL_CODES));
        actAs("DIRECTOR");

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isTrue();
        assertThat(visibility.currentActorSeesStaffFailedLoginAttempts()).isTrue();
    }

    @Test
    void givenNoAuthentication_whenAsked_thenSeesNeitherField() {
        gridIs(PermissionMode.ENFORCE, Map.of());

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isFalse();
        assertThat(visibility.currentActorSeesStaffFailedLoginAttempts()).isFalse();
    }
}

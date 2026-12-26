package com.red_escuela.backend.identity.infrastructure;

import com.red_escuela.backend.shared.permission.InMemoryPermissionPolicyStore;
import com.red_escuela.backend.testsupport.PermissionGates;
import com.red_escuela.backend.shared.permission.PermissionGate;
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
            PermissionGates.withoutPersonExtensions(new PermissionSnapshotCache(store, Clock.systemUTC())));

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void actAs(String... roles) {
        var authorities = Arrays.stream(roles).map(role -> new SimpleGrantedAuthority("ROLE_" + role)).toList();
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("1", "n/a", authorities));
    }

    private void gridIs(Map<String, Set<String>> grants) {
        store.replace(new PermissionSnapshot(grants));
    }

    @Test
    void givenSeededGrid_whenDirectorAsks_thenSeesBothSensitiveFields() {
        gridIs(Map.of("DIRECTOR", ALL_CODES, "ADMINISTRATIVO", Set.of(WITHDRAWAL_REASON)));
        actAs("DIRECTOR");

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isTrue();
        assertThat(visibility.currentActorSeesStaffFailedLoginAttempts()).isTrue();
    }

    @Test
    void givenSeededGrid_whenAdministrativeAsks_thenSeesReasonButNotFailedAttempts() {
        gridIs(Map.of("DIRECTOR", ALL_CODES, "ADMINISTRATIVO", Set.of(WITHDRAWAL_REASON)));
        actAs("ADMINISTRATIVO");

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isTrue();
        assertThat(visibility.currentActorSeesStaffFailedLoginAttempts()).isFalse();
    }

    @Test
    void givenSeededGrid_whenDeputyDirectorAsks_thenDoesNotSeeWithdrawalReason() {
        gridIs(Map.of("DIRECTOR", ALL_CODES, "ADMINISTRATIVO", Set.of(WITHDRAWAL_REASON)));
        actAs("SUBDIRECTOR");

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isFalse();
    }

    @Test
    void givenSeededGrid_whenDeputyDirectorAlsoHoldsAdministrativeRole_thenSeesWithdrawalReasonThroughAdministrative() {
        gridIs(Map.of("DIRECTOR", ALL_CODES, "ADMINISTRATIVO", Set.of(WITHDRAWAL_REASON)));
        actAs("SUBDIRECTOR", "ADMINISTRATIVO");

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isTrue();
    }

    @Test
    void givenSeededGrid_whenPreceptorAsks_thenSeesNeitherField() {
        gridIs(Map.of("DIRECTOR", ALL_CODES, "ADMINISTRATIVO", Set.of(WITHDRAWAL_REASON)));
        actAs("PRECEPTOR");

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isFalse();
        assertThat(visibility.currentActorSeesStaffFailedLoginAttempts()).isFalse();
    }

    @Test
    void givenEnforceMode_whenGridGrantsWithdrawalReasonToPreceptor_thenPreceptorSeesIt() {
        gridIs(Map.of("PRECEPTOR", Set.of(WITHDRAWAL_REASON)));
        actAs("PRECEPTOR");

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isTrue();
    }

    @Test
    void givenEnforceMode_whenGridDoesNotGrantWithdrawalReasonToAdministrative_thenAdministrativeDoesNotSeeIt() {
        gridIs(Map.of());
        actAs("ADMINISTRATIVO");

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isFalse();
    }

    @Test
    void givenEnforceMode_whenGridGrantsWithdrawalReasonToAdministrative_thenDeputyDirectorAloneDoesNotSeeIt() {
        gridIs(Map.of("ADMINISTRATIVO", Set.of(WITHDRAWAL_REASON)));
        actAs("SUBDIRECTOR");

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isFalse();
    }

    @Test
    void givenEnforceMode_whenGridGrantsWithdrawalReasonToDeputyDirector_thenDeputyDirectorSeesIt() {
        gridIs(Map.of("SUBDIRECTOR", Set.of(WITHDRAWAL_REASON)));
        actAs("SUBDIRECTOR");

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isTrue();
    }

    @Test
    void givenEnforceMode_whenGridGrantsFailedAttemptsToAdministrative_thenAdministrativeSeesThem() {
        gridIs(Map.of("ADMINISTRATIVO", Set.of(FAILED_ATTEMPTS)));
        actAs("ADMINISTRATIVO");

        assertThat(visibility.currentActorSeesStaffFailedLoginAttempts()).isTrue();
    }

    @Test
    void givenEnforceMode_whenGridDoesNotGrantFailedAttemptsToDeputyDirector_thenDeputyDirectorDoesNotSeeThem() {
        gridIs(Map.of("SUBDIRECTOR", Set.of()));
        actAs("SUBDIRECTOR");

        assertThat(visibility.currentActorSeesStaffFailedLoginAttempts()).isFalse();
    }

    @Test
    void givenEnforceMode_whenDirectorIsGrantedBothCodesInTheGrid_thenDirectorSeesBothFields() {
        gridIs(Map.of("DIRECTOR", ALL_CODES));
        actAs("DIRECTOR");

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isTrue();
        assertThat(visibility.currentActorSeesStaffFailedLoginAttempts()).isTrue();
    }

    @Test
    void givenNoAuthentication_whenAsked_thenSeesNeitherField() {
        gridIs(Map.of());

        assertThat(visibility.currentActorSeesStudentWithdrawalReason()).isFalse();
        assertThat(visibility.currentActorSeesStaffFailedLoginAttempts()).isFalse();
    }
}

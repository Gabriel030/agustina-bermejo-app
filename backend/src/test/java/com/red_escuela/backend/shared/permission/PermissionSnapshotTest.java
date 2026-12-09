package com.red_escuela.backend.shared.permission;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class PermissionSnapshotTest {

    private final PermissionSnapshot snapshot = new PermissionSnapshot(
            Map.of("DOCENTE", Set.of("announcement.create", "billing.refund"), "DIRECTOR", Set.of("announcement.create")),
            Map.of());

    @Test
    void directorHoldsOnlyThePermissionsGrantedToHimInTheGrid() {
        assertThat(snapshot.grants("DIRECTOR", "announcement.create")).isTrue();
        assertThat(snapshot.grants("DIRECTOR", "billing.refund")).isFalse();
    }

    @Test
    void directorWithoutGrantRowsHoldsNothing() {
        PermissionSnapshot withoutDirectorRows = new PermissionSnapshot(Map.of("DOCENTE", Set.of("announcement.create")), Map.of());

        assertThat(withoutDirectorRows.grants("DIRECTOR", "announcement.create")).isFalse();
    }

    @Test
    void gateHonorsGrantsOfEveryPermissionToOtherRoles() {
        assertThat(snapshot.grants("DOCENTE", "billing.refund")).isTrue();
        assertThat(snapshot.grants("DOCENTE", "announcement.create")).isTrue();
    }

    @Test
    void unknownPermissionIsDeniedToEveryRole() {
        assertThat(snapshot.grants("DIRECTOR", "unknown.code")).isFalse();
        assertThat(snapshot.grants("DOCENTE", "unknown.code")).isFalse();
    }

    @Test
    void moduleWithoutExplicitModeIsEnforce() {
        assertThat(snapshot.modeOf("DOCENTE", "announcement")).isEqualTo(PermissionMode.ENFORCE);
    }
}

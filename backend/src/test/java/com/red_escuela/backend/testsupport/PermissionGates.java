package com.red_escuela.backend.testsupport;

import com.red_escuela.backend.shared.permission.PermissionGate;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import com.red_escuela.backend.shared.permission.PersonPermissionSnapshot;
import com.red_escuela.backend.shared.permission.PersonPermissionSnapshotCache;

import java.time.Clock;

public final class PermissionGates {

    private PermissionGates() {
    }

    public static PermissionGate withoutPersonExtensions(PermissionSnapshotCache cache) {
        PersonPermissionSnapshotCache disabled = new PersonPermissionSnapshotCache(
                (personId, roleName, now) -> PersonPermissionSnapshot.EMPTY, Clock.systemUTC(), false);
        return new PermissionGate(cache, disabled);
    }
}

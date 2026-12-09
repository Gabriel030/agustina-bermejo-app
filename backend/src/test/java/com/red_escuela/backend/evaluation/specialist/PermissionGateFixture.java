package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.shared.permission.PermissionDiscrepancySink;
import com.red_escuela.backend.shared.permission.PermissionGate;
import com.red_escuela.backend.shared.permission.PermissionMode;
import com.red_escuela.backend.shared.permission.PermissionSnapshot;
import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public final class PermissionGateFixture {

    private PermissionGateFixture() {
    }

    public static PermissionGate legacyGate() {
        Map<String, PermissionMode> modes = new HashMap<>();
        for (String role : new String[] {"ALUMNO", "DOCENTE", "PRECEPTOR", "ADMINISTRATIVO", "SUBDIRECTOR", "DIRECTOR", "COORDINADOR"}) {
            modes.put(PermissionSnapshot.modeKey(role, "evaluation"), PermissionMode.LEGACY);
        }
        return gateWith(new PermissionSnapshot(Map.of(), modes));
    }

    public static PermissionGate enforcingEvaluationGate(Map<String, Set<String>> permissionsByRole, String... roles) {
        Map<String, PermissionMode> modes = new HashMap<>();
        for (String role : roles) {
            modes.put(PermissionSnapshot.modeKey(role, "evaluation"), PermissionMode.ENFORCE);
        }
        Map<String, Set<String>> grants = new HashMap<>(permissionsByRole);
        grants.putIfAbsent("DIRECTOR", Set.of("evaluation.read_all_exam_boards", "evaluation.read_exam_boards"));
        return gateWith(new PermissionSnapshot(grants, modes));
    }

    private static PermissionGate gateWith(PermissionSnapshot snapshot) {
        PermissionSnapshotCache cache = mock(PermissionSnapshotCache.class);
        when(cache.current()).thenReturn(snapshot);
        return new PermissionGate(cache, mock(PermissionDiscrepancySink.class));
    }
}

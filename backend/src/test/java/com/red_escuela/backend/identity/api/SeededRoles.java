package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.entity.Role;

import java.util.Set;

public final class SeededRoles {

    private static final Set<String> STAFF = Set.of("DIRECTOR", "SUBDIRECTOR", "ADMINISTRATIVO", "PRECEPTOR", "DOCENTE");
    private static final Set<String> SYSTEM = Set.of("DIRECTOR", "ALUMNO", "PLATFORM_ADMIN");

    private SeededRoles() {
    }

    public static Role role(String name) {
        Role role = new Role();
        role.setName(name);
        role.setStaff(STAFF.contains(name));
        role.setSystem(SYSTEM.contains(name));
        role.setTeaches("DOCENTE".equals(name));
        role.setAdmitsPreceptorAssignment("PRECEPTOR".equals(name));
        return role;
    }
}

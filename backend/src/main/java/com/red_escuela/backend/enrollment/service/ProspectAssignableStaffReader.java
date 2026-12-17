package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.AssignableProspectStaffResponse;
import com.red_escuela.backend.identity.api.AssignableStaffReader;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class ProspectAssignableStaffReader {

    private static final Set<String> ASSIGNABLE_ROLES = Set.of("PRECEPTOR", "ADMINISTRATIVO", "SUBDIRECTOR", "DIRECTOR");

    private final AssignableStaffReader assignableStaffReader;

    public ProspectAssignableStaffReader(AssignableStaffReader assignableStaffReader) {
        this.assignableStaffReader = assignableStaffReader;
    }

    public List<AssignableProspectStaffResponse> list() {
        return assignableStaffReader.findActiveWithRoles(ASSIGNABLE_ROLES).stream()
                .map(hit -> new AssignableProspectStaffResponse(hit.id(), hit.firstName(), hit.lastName()))
                .toList();
    }
}

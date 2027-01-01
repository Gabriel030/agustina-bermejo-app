package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.enrollment.dto.AssignableProspectStaffResponse;
import com.red_escuela.backend.identity.api.AssignableOwnerRoleFinder;
import com.red_escuela.backend.identity.api.AssignableStaffReader;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class ProspectAssignableStaffReader {

    private final AssignableStaffReader assignableStaffReader;

    private final AssignableOwnerRoleFinder assignableOwnerRoleFinder;

    public ProspectAssignableStaffReader(AssignableStaffReader assignableStaffReader,
                                         AssignableOwnerRoleFinder assignableOwnerRoleFinder) {
        this.assignableStaffReader = assignableStaffReader;
        this.assignableOwnerRoleFinder = assignableOwnerRoleFinder;
    }

    public List<AssignableProspectStaffResponse> list() {
        return assignableStaffReader.findActiveWithRoles(assignableOwnerRoleFinder.findAssignableOwnerRoleNames()).stream()
                .map(hit -> new AssignableProspectStaffResponse(hit.id(), hit.firstName(), hit.lastName()))
                .toList();
    }
}

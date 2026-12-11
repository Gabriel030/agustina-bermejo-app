package com.red_escuela.backend.academicrecord.specialist;

import com.red_escuela.backend.academicrecord.dto.PeopleSearchAccessResponse;
import com.red_escuela.backend.shared.permission.PermissionGate;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class PeopleSearchPermissions {

    private static final String READ_STUDENTS = "identity.read_students";
    private static final String READ_PROSPECTS = "enrollment.read_prospects";
    private static final String READ_STAFF = "identity.read_staff";

    private final PermissionGate permissionGate;

    public PeopleSearchPermissions(PermissionGate permissionGate) {
        this.permissionGate = permissionGate;
    }

    public PeopleSearchAccessResponse ofCurrentActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return new PeopleSearchAccessResponse(
                permissionGate.allows(authentication, READ_STUDENTS),
                permissionGate.allows(authentication, READ_PROSPECTS),
                permissionGate.allows(authentication, READ_STAFF));
    }
}

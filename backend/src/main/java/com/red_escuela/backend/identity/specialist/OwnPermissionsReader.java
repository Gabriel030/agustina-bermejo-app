package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.dto.MyPermissionsResponse;
import com.red_escuela.backend.shared.permission.PermissionGate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OwnPermissionsReader {

    private final PermissionGate permissionGate;

    public OwnPermissionsReader(PermissionGate permissionGate) {
        this.permissionGate = permissionGate;
    }

    public MyPermissionsResponse read() {
        return new MyPermissionsResponse(List.copyOf(permissionGate.grantedTo(SecurityContextHolder.getContext().getAuthentication())));
    }
}

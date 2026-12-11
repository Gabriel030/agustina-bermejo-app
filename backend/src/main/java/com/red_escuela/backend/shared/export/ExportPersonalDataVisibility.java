package com.red_escuela.backend.shared.export;

import com.red_escuela.backend.shared.permission.PermissionGate;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class ExportPersonalDataVisibility {

    static final String PERSONAL_DATA_PERMISSION = "identity.export_personal_data";

    private final PermissionGate permissionGate;

    public ExportPersonalDataVisibility(PermissionGate permissionGate) {
        this.permissionGate = permissionGate;
    }

    public boolean currentActorSeesPersonalData() {
        return permissionGate.allows(SecurityContextHolder.getContext().getAuthentication(), PERSONAL_DATA_PERMISSION);
    }
}

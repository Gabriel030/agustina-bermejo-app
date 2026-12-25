package com.red_escuela.backend.shared.permission;

import java.time.LocalDateTime;

public interface PersonPermissionExtensionSource {

    PersonPermissionSnapshot load(Long personId, String roleName, LocalDateTime now);
}

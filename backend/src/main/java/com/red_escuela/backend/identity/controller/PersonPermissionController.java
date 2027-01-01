package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.identity.dto.GrantPersonPermissionRequest;
import com.red_escuela.backend.identity.dto.PersonPermissionExtensionResponse;
import com.red_escuela.backend.identity.dto.PersonPermissionsResponse;
import com.red_escuela.backend.identity.dto.RestorePersonPermissionsRequest;
import com.red_escuela.backend.identity.dto.RestoredPersonPermissionsResponse;
import com.red_escuela.backend.identity.dto.RevokePersonPermissionRequest;
import com.red_escuela.backend.identity.usecase.personpermission.GetPersonPermissionsUseCase;
import com.red_escuela.backend.identity.usecase.personpermission.GrantPersonPermissionUseCase;
import com.red_escuela.backend.identity.usecase.personpermission.RestorePersonPermissionsUseCase;
import com.red_escuela.backend.identity.usecase.personpermission.RevokePersonPermissionUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/staff/{id}/permissions")
public class PersonPermissionController {

    private final GetPersonPermissionsUseCase getPersonPermissionsUseCase;
    private final GrantPersonPermissionUseCase grantPersonPermissionUseCase;
    private final RevokePersonPermissionUseCase revokePersonPermissionUseCase;
    private final RestorePersonPermissionsUseCase restorePersonPermissionsUseCase;

    public PersonPermissionController(GetPersonPermissionsUseCase getPersonPermissionsUseCase,
                                      GrantPersonPermissionUseCase grantPersonPermissionUseCase,
                                      RevokePersonPermissionUseCase revokePersonPermissionUseCase,
                                      RestorePersonPermissionsUseCase restorePersonPermissionsUseCase) {
        this.getPersonPermissionsUseCase = getPersonPermissionsUseCase;
        this.grantPersonPermissionUseCase = grantPersonPermissionUseCase;
        this.revokePersonPermissionUseCase = revokePersonPermissionUseCase;
        this.restorePersonPermissionsUseCase = restorePersonPermissionsUseCase;
    }

    @GetMapping
    @Operation(description = "Permisos efectivos de la persona en uno de sus roles, con el origen de cada uno")
    @RequiresPermission(code = "identity.read_person_permissions")
    public PersonPermissionsResponse getPermissions(@PathVariable Long id, @RequestParam String role) {
        return getPersonPermissionsUseCase.getPermissions(id, role);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(description = "Amplía o reduce un permiso de la persona dentro de uno de sus roles")
    @RequiresPermission(code = "identity.manage_person_permissions")
    public PersonPermissionExtensionResponse grantPermission(@PathVariable Long id,
                                                             @Valid @RequestBody GrantPersonPermissionRequest request) {
        return grantPersonPermissionUseCase.grantPermission(id, request);
    }

    @DeleteMapping("/{extensionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(description = "Vuelve un permiso de la persona a lo que define su rol")
    @RequiresPermission(code = "identity.manage_person_permissions")
    public void revokePermission(@PathVariable Long id, @PathVariable Long extensionId,
                                 @Valid @RequestBody RevokePersonPermissionRequest request) {
        revokePersonPermissionUseCase.revokePermission(id, extensionId, request);
    }

    @PostMapping("/restore")
    @Operation(description = "Archiva todos los cambios vigentes de la persona en uno de sus roles")
    @RequiresPermission(code = "identity.manage_person_permissions")
    public RestoredPersonPermissionsResponse restorePermissions(@PathVariable Long id,
                                                                @Valid @RequestBody RestorePersonPermissionsRequest request) {
        return restorePersonPermissionsUseCase.restorePermissions(id, request);
    }
}

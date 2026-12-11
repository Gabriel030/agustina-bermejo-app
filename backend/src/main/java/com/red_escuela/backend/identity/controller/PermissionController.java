package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.identity.dto.PermissionCatalogResponse;
import com.red_escuela.backend.identity.dto.PermissionGridResponse;
import com.red_escuela.backend.identity.dto.UpdatePermissionGridRequest;
import com.red_escuela.backend.identity.usecase.permission.GetPermissionCatalogUseCase;
import com.red_escuela.backend.identity.usecase.permission.GetPermissionGridUseCase;
import com.red_escuela.backend.identity.usecase.permission.UpdatePermissionGridUseCase;
import jakarta.validation.Valid;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/permissions")
public class PermissionController {

    private final GetPermissionCatalogUseCase getPermissionCatalogUseCase;
    private final GetPermissionGridUseCase getPermissionGridUseCase;
    private final UpdatePermissionGridUseCase updatePermissionGridUseCase;

    public PermissionController(GetPermissionCatalogUseCase getPermissionCatalogUseCase,
                                GetPermissionGridUseCase getPermissionGridUseCase,
                                UpdatePermissionGridUseCase updatePermissionGridUseCase) {
        this.getPermissionCatalogUseCase = getPermissionCatalogUseCase;
        this.getPermissionGridUseCase = getPermissionGridUseCase;
        this.updatePermissionGridUseCase = updatePermissionGridUseCase;
    }

    @GetMapping("/catalog")
    @RequiresPermission(code = "identity.read_permission_grid")
    public PermissionCatalogResponse getCatalog() {
        return getPermissionCatalogUseCase.get();
    }

    @GetMapping("/grid")
    @RequiresPermission(code = "identity.read_permission_grid")
    public PermissionGridResponse getGrid() {
        return getPermissionGridUseCase.get();
    }

    @PutMapping("/grid")
    @RequiresPermission(code = "identity.manage_permission_grid")
    public PermissionGridResponse updateGrid(@Valid @RequestBody UpdatePermissionGridRequest request) {
        return updatePermissionGridUseCase.update(request);
    }
}

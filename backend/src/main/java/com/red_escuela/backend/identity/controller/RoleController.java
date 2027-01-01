package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.identity.dto.CreateRoleRequest;
import com.red_escuela.backend.identity.dto.DeleteRoleRequest;
import com.red_escuela.backend.identity.dto.RestoreRoleBaseRequest;
import com.red_escuela.backend.identity.dto.RoleListItemResponse;
import com.red_escuela.backend.identity.dto.RoleListResponse;
import com.red_escuela.backend.identity.dto.UpdateRoleRequest;
import com.red_escuela.backend.identity.usecase.role.CreateRoleUseCase;
import com.red_escuela.backend.identity.usecase.role.DeleteRoleUseCase;
import com.red_escuela.backend.identity.usecase.role.ListRolesUseCase;
import com.red_escuela.backend.identity.usecase.role.RestoreRoleBaseUseCase;
import com.red_escuela.backend.identity.usecase.role.UpdateRoleUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/roles")
public class RoleController {

    private final ListRolesUseCase listRolesUseCase;
    private final CreateRoleUseCase createRoleUseCase;
    private final UpdateRoleUseCase updateRoleUseCase;
    private final DeleteRoleUseCase deleteRoleUseCase;
    private final RestoreRoleBaseUseCase restoreRoleBaseUseCase;

    public RoleController(ListRolesUseCase listRolesUseCase, CreateRoleUseCase createRoleUseCase,
                          UpdateRoleUseCase updateRoleUseCase, DeleteRoleUseCase deleteRoleUseCase,
                          RestoreRoleBaseUseCase restoreRoleBaseUseCase) {
        this.listRolesUseCase = listRolesUseCase;
        this.createRoleUseCase = createRoleUseCase;
        this.updateRoleUseCase = updateRoleUseCase;
        this.deleteRoleUseCase = deleteRoleUseCase;
        this.restoreRoleBaseUseCase = restoreRoleBaseUseCase;
    }

    @GetMapping
    @RequiresPermission(code = "identity.read_staff")
    public RoleListResponse list() {
        return listRolesUseCase.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "identity.manage_roles")
    public RoleListItemResponse create(@Valid @RequestBody CreateRoleRequest request) {
        return createRoleUseCase.create(request);
    }

    @PatchMapping("/{code}")
    @RequiresPermission(code = "identity.manage_roles")
    public RoleListItemResponse update(@PathVariable String code, @Valid @RequestBody UpdateRoleRequest request) {
        return updateRoleUseCase.update(code, request);
    }

    @DeleteMapping("/{code}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "identity.manage_roles")
    public void delete(@PathVariable String code, @Valid @RequestBody DeleteRoleRequest request) {
        deleteRoleUseCase.delete(code, request);
    }

    @PostMapping("/{code}/restore-base")
    @RequiresPermission(code = "identity.manage_roles")
    public RoleListItemResponse restoreBase(@PathVariable String code, @Valid @RequestBody RestoreRoleBaseRequest request) {
        return restoreRoleBaseUseCase.restore(code, request);
    }
}

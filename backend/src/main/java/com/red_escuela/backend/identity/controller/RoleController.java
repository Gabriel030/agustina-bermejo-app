package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.identity.dto.RoleListResponse;
import com.red_escuela.backend.identity.usecase.role.ListRolesUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/roles")
public class RoleController {

    private final ListRolesUseCase listRolesUseCase;

    public RoleController(ListRolesUseCase listRolesUseCase) {
        this.listRolesUseCase = listRolesUseCase;
    }

    @GetMapping
    @RequiresPermission(code = "identity.read_staff")
    public RoleListResponse list() {
        return listRolesUseCase.list();
    }
}

package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.identity.dto.MyPermissionsResponse;
import com.red_escuela.backend.identity.usecase.permission.GetMyPermissionsUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/me/permissions")
public class MePermissionController {

    private final GetMyPermissionsUseCase getMyPermissionsUseCase;

    public MePermissionController(GetMyPermissionsUseCase getMyPermissionsUseCase) {
        this.getMyPermissionsUseCase = getMyPermissionsUseCase;
    }

    @GetMapping
    public MyPermissionsResponse getMyPermissions() {
        return getMyPermissionsUseCase.get();
    }
}

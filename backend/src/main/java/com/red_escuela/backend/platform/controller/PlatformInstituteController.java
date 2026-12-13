package com.red_escuela.backend.platform.controller;

import com.red_escuela.backend.platform.domain.RegisterInstituteCommand;
import com.red_escuela.backend.platform.dto.InstituteOverviewResponse;
import com.red_escuela.backend.platform.dto.RegisterInstituteRequest;
import com.red_escuela.backend.platform.dto.RegisteredInstituteResponse;
import com.red_escuela.backend.platform.usecase.ListInstitutesUseCase;
import com.red_escuela.backend.platform.usecase.RegisterInstituteUseCase;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformInstituteController {

    private final ListInstitutesUseCase listInstitutes;
    private final RegisterInstituteUseCase registerInstitute;

    public PlatformInstituteController(ListInstitutesUseCase listInstitutes, RegisterInstituteUseCase registerInstitute) {
        this.listInstitutes = listInstitutes;
        this.registerInstitute = registerInstitute;
    }

    @GetMapping("/platform/institutes")
    public List<InstituteOverviewResponse> listInstitutes() {
        return listInstitutes.listInstitutes().stream().map(InstituteOverviewResponse::of).toList();
    }

    @PostMapping("/platform/institutes")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisteredInstituteResponse registerInstitute(@Valid @RequestBody RegisterInstituteRequest request) {
        return RegisteredInstituteResponse.of(registerInstitute.registerInstitute(new RegisterInstituteCommand(request.name(), request.webAddress())));
    }
}

package com.red_escuela.backend.platform.controller;

import com.red_escuela.backend.platform.domain.RegenerateInstituteCredentialCommand;
import com.red_escuela.backend.platform.domain.RegisterInstituteCommand;
import com.red_escuela.backend.platform.domain.RequestInstituteFeatureChangeCommand;
import com.red_escuela.backend.platform.domain.UpdateInstituteCommand;
import com.red_escuela.backend.platform.dto.InstituteDataResponse;
import com.red_escuela.backend.platform.dto.UpdateInstituteRequest;
import com.red_escuela.backend.platform.usecase.UpdateInstituteUseCase;
import com.red_escuela.backend.platform.dto.InstituteFeatureChangeResponse;
import com.red_escuela.backend.platform.dto.InstituteOverviewResponse;
import com.red_escuela.backend.platform.dto.RegenerateInstituteCredentialRequest;
import com.red_escuela.backend.platform.dto.RegeneratedInstituteCredentialResponse;
import com.red_escuela.backend.platform.dto.RegisterInstituteRequest;
import com.red_escuela.backend.platform.dto.RegisteredInstituteResponse;
import com.red_escuela.backend.platform.dto.RequestInstituteFeatureChangeRequest;
import com.red_escuela.backend.platform.model.FeatureCode;
import com.red_escuela.backend.platform.usecase.ListInstituteFeatureChangesUseCase;
import com.red_escuela.backend.platform.usecase.ListInstitutesUseCase;
import com.red_escuela.backend.platform.usecase.RegenerateInstituteCredentialUseCase;
import com.red_escuela.backend.platform.usecase.RegisterInstituteUseCase;
import com.red_escuela.backend.platform.usecase.RequestInstituteFeatureChangeUseCase;
import jakarta.validation.Valid;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@ConditionalOnProperty(prefix = "app.platform.panel", name = "enabled", havingValue = "true")
public class PlatformInstituteController {

    private final ListInstitutesUseCase listInstitutes;
    private final RegisterInstituteUseCase registerInstitute;
    private final RequestInstituteFeatureChangeUseCase requestFeatureChange;
    private final ListInstituteFeatureChangesUseCase listFeatureChanges;
    private final RegenerateInstituteCredentialUseCase regenerateCredential;
    private final UpdateInstituteUseCase updateInstitute;

    public PlatformInstituteController(
            ListInstitutesUseCase listInstitutes,
            RegisterInstituteUseCase registerInstitute,
            RequestInstituteFeatureChangeUseCase requestFeatureChange,
            ListInstituteFeatureChangesUseCase listFeatureChanges,
            RegenerateInstituteCredentialUseCase regenerateCredential,
            UpdateInstituteUseCase updateInstitute) {
        this.listInstitutes = listInstitutes;
        this.registerInstitute = registerInstitute;
        this.requestFeatureChange = requestFeatureChange;
        this.listFeatureChanges = listFeatureChanges;
        this.regenerateCredential = regenerateCredential;
        this.updateInstitute = updateInstitute;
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

    @PutMapping("/platform/institutes/{instituteId}")
    public InstituteDataResponse updateInstitute(@PathVariable Long instituteId, @Valid @RequestBody UpdateInstituteRequest request) {
        return InstituteDataResponse.of(updateInstitute.updateInstitute(new UpdateInstituteCommand(instituteId, request.name(), request.webAddress())));
    }

    @PutMapping("/platform/institutes/{instituteId}/features/{code}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public InstituteFeatureChangeResponse requestFeatureChange(
            @PathVariable Long instituteId, @PathVariable FeatureCode code, @Valid @RequestBody RequestInstituteFeatureChangeRequest request) {
        return InstituteFeatureChangeResponse.of(requestFeatureChange.requestInstituteFeatureChange(
                new RequestInstituteFeatureChangeCommand(instituteId, code, request.enabled(), request.reason())));
    }

    @GetMapping("/platform/institutes/{instituteId}/feature-changes")
    public Page<InstituteFeatureChangeResponse> listFeatureChanges(@PathVariable Long instituteId, @PageableDefault(size = 25) Pageable pageable) {
        return listFeatureChanges.listInstituteFeatureChanges(instituteId, pageable).map(InstituteFeatureChangeResponse::of);
    }

    @PostMapping("/platform/institutes/{instituteId}/credential/regeneration")
    @ResponseStatus(HttpStatus.CREATED)
    public RegeneratedInstituteCredentialResponse regenerateCredential(
            @PathVariable Long instituteId, @Valid @RequestBody RegenerateInstituteCredentialRequest request) {
        return RegeneratedInstituteCredentialResponse.of(regenerateCredential.regenerateInstituteCredential(
                new RegenerateInstituteCredentialCommand(instituteId, request.reason())));
    }
}

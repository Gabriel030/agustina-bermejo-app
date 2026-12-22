package com.red_escuela.backend.platform.controller;

import com.red_escuela.backend.platform.domain.BrandingImageKind;
import com.red_escuela.backend.identity.exception.InvalidBrandingImageException;
import com.red_escuela.backend.platform.domain.AdminCommandType;
import com.red_escuela.backend.platform.domain.BrandingCommandAction;
import com.red_escuela.backend.platform.domain.RequestInstituteBrandingCommand;
import com.red_escuela.backend.platform.dto.InstituteBrandingCommandResponse;
import com.red_escuela.backend.platform.dto.InstituteBrandingResponse;
import com.red_escuela.backend.platform.usecase.ListInstituteBrandingUseCase;
import com.red_escuela.backend.platform.usecase.RequestInstituteBrandingChangeUseCase;
import com.red_escuela.backend.platform.domain.RegenerateInstituteCredentialCommand;
import com.red_escuela.backend.platform.domain.InstituteEnvironment;
import com.red_escuela.backend.platform.domain.InstituteOverview;
import com.red_escuela.backend.platform.domain.RequestInstituteAdminCommand;
import com.red_escuela.backend.platform.dto.CreateInstituteAdminRequest;
import com.red_escuela.backend.platform.dto.InstituteAdminCommandResponse;
import com.red_escuela.backend.platform.dto.InstituteAdminTargetRequest;
import com.red_escuela.backend.platform.dto.InstituteAdminsResponse;
import com.red_escuela.backend.platform.usecase.ListInstituteAdminsUseCase;
import com.red_escuela.backend.platform.usecase.RequestInstituteAdminChangeUseCase;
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
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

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
    private final ListInstituteAdminsUseCase listAdmins;
    private final RequestInstituteAdminChangeUseCase requestAdminChange;
    private final ListInstituteBrandingUseCase listBranding;
    private final RequestInstituteBrandingChangeUseCase requestBrandingChange;

    public PlatformInstituteController(
            ListInstitutesUseCase listInstitutes,
            RegisterInstituteUseCase registerInstitute,
            RequestInstituteFeatureChangeUseCase requestFeatureChange,
            ListInstituteFeatureChangesUseCase listFeatureChanges,
            RegenerateInstituteCredentialUseCase regenerateCredential,
            UpdateInstituteUseCase updateInstitute,
            ListInstituteAdminsUseCase listAdmins,
            RequestInstituteAdminChangeUseCase requestAdminChange,
            ListInstituteBrandingUseCase listBranding,
            RequestInstituteBrandingChangeUseCase requestBrandingChange) {
        this.listInstitutes = listInstitutes;
        this.registerInstitute = registerInstitute;
        this.requestFeatureChange = requestFeatureChange;
        this.listFeatureChanges = listFeatureChanges;
        this.regenerateCredential = regenerateCredential;
        this.updateInstitute = updateInstitute;
        this.listAdmins = listAdmins;
        this.requestAdminChange = requestAdminChange;
        this.listBranding = listBranding;
        this.requestBrandingChange = requestBrandingChange;
    }

    @GetMapping("/platform/institutes")
    public List<InstituteOverviewResponse> listInstitutes(@RequestParam(required = false) InstituteEnvironment environment) {
        List<InstituteOverview> institutes = environment == null
                ? listInstitutes.listInstitutes()
                : listInstitutes.listInstitutesIn(environment);
        return institutes.stream().map(InstituteOverviewResponse::of).toList();
    }

    @PostMapping("/platform/institutes")
    @ResponseStatus(HttpStatus.CREATED)
    public RegisteredInstituteResponse registerInstitute(@Valid @RequestBody RegisterInstituteRequest request) {
        RequestInstituteAdminCommand firstAdmin = request.firstAdmin() == null ? null : request.firstAdmin().toCommand(null);
        return RegisteredInstituteResponse.of(registerInstitute.registerInstitute(new RegisterInstituteCommand(
                request.name(), request.webAddress(), request.environment(), request.hostLabel(), firstAdmin)));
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

    @GetMapping("/platform/institutes/{instituteId}/admins")
    public InstituteAdminsResponse listAdmins(@PathVariable Long instituteId) {
        return InstituteAdminsResponse.of(listAdmins.listInstituteAdmins(instituteId));
    }

    @PostMapping("/platform/institutes/{instituteId}/admins")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public InstituteAdminCommandResponse requestAdminCreation(@PathVariable Long instituteId, @Valid @RequestBody CreateInstituteAdminRequest request) {
        return new InstituteAdminCommandResponse(requestAdminChange.requestInstituteAdminChange(request.toCommand(instituteId)));
    }

    @PostMapping("/platform/institutes/{instituteId}/admins/deactivation")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public InstituteAdminCommandResponse requestAdminDeactivation(@PathVariable Long instituteId, @Valid @RequestBody InstituteAdminTargetRequest request) {
        return new InstituteAdminCommandResponse(requestAdminChange.requestInstituteAdminChange(
                new RequestInstituteAdminCommand(instituteId, AdminCommandType.DEACTIVATE, null, null, request.email(), null, null)));
    }

    @PostMapping("/platform/institutes/{instituteId}/admins/access-resend")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public InstituteAdminCommandResponse requestAdminAccessResend(@PathVariable Long instituteId, @Valid @RequestBody InstituteAdminTargetRequest request) {
        return new InstituteAdminCommandResponse(requestAdminChange.requestInstituteAdminChange(
                new RequestInstituteAdminCommand(instituteId, AdminCommandType.RESEND_ACCESS, null, null, request.email(), null, null)));
    }

    @GetMapping("/platform/institutes/{instituteId}/branding")
    public InstituteBrandingResponse listBranding(@PathVariable Long instituteId) {
        return InstituteBrandingResponse.of(listBranding.listInstituteBranding(instituteId));
    }

    @PutMapping(value = "/platform/institutes/{instituteId}/branding/{kind}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.ACCEPTED)
    public InstituteBrandingCommandResponse requestBrandingUpload(
            @PathVariable Long instituteId, @PathVariable BrandingImageKind kind, @RequestParam("file") MultipartFile file) {
        return new InstituteBrandingCommandResponse(requestBrandingChange.requestInstituteBrandingChange(
                new RequestInstituteBrandingCommand(instituteId, kind, BrandingCommandAction.SET, contentOf(file))));
    }

    @DeleteMapping("/platform/institutes/{instituteId}/branding/{kind}")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public InstituteBrandingCommandResponse requestBrandingRemoval(@PathVariable Long instituteId, @PathVariable BrandingImageKind kind) {
        return new InstituteBrandingCommandResponse(requestBrandingChange.requestInstituteBrandingChange(
                new RequestInstituteBrandingCommand(instituteId, kind, BrandingCommandAction.REMOVE, null)));
    }

    private static byte[] contentOf(MultipartFile file) {
        try {
            return file.getBytes();
        } catch (IOException failure) {
            throw new InvalidBrandingImageException("No pudimos leer el archivo.");
        }
    }
}

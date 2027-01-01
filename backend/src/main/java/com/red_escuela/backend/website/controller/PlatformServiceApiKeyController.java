package com.red_escuela.backend.website.controller;

import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.website.domain.IssueServiceApiKeyCommand;
import com.red_escuela.backend.website.dto.IssueServiceApiKeyRequest;
import com.red_escuela.backend.website.dto.IssuedServiceApiKeyResponse;
import com.red_escuela.backend.website.dto.ServiceApiKeyResponse;
import com.red_escuela.backend.website.usecase.IssueServiceApiKeyUseCase;
import com.red_escuela.backend.website.usecase.ListServiceApiKeysUseCase;
import com.red_escuela.backend.website.usecase.RevokeServiceApiKeyUseCase;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import java.util.List;

@RequiresModule(RequiresModule.WEBSITE)
@RestController
@RequestMapping("/platform/website/service-keys")
public class PlatformServiceApiKeyController {

    private final IssueServiceApiKeyUseCase issueServiceApiKeyUseCase;
    private final ListServiceApiKeysUseCase listServiceApiKeysUseCase;
    private final RevokeServiceApiKeyUseCase revokeServiceApiKeyUseCase;

    public PlatformServiceApiKeyController(IssueServiceApiKeyUseCase issueServiceApiKeyUseCase,
                                           ListServiceApiKeysUseCase listServiceApiKeysUseCase,
                                           RevokeServiceApiKeyUseCase revokeServiceApiKeyUseCase) {
        this.issueServiceApiKeyUseCase = issueServiceApiKeyUseCase;
        this.listServiceApiKeysUseCase = listServiceApiKeysUseCase;
        this.revokeServiceApiKeyUseCase = revokeServiceApiKeyUseCase;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IssuedServiceApiKeyResponse issueServiceApiKey(@Valid @RequestBody IssueServiceApiKeyRequest request) {
        return IssuedServiceApiKeyResponse.of(issueServiceApiKeyUseCase.issueServiceApiKey(
                new IssueServiceApiKeyCommand(request.name(), request.scope())));
    }

    @GetMapping
    public List<ServiceApiKeyResponse> listServiceApiKeys() {
        return listServiceApiKeysUseCase.listServiceApiKeys().stream().map(ServiceApiKeyResponse::of).toList();
    }

    @DeleteMapping("/{keyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeServiceApiKey(@PathVariable String keyId) {
        revokeServiceApiKeyUseCase.revokeServiceApiKey(keyId);
    }
}

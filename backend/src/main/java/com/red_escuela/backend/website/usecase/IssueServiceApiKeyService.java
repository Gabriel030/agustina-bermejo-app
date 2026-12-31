package com.red_escuela.backend.website.usecase;

import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.website.domain.IssueServiceApiKeyCommand;
import com.red_escuela.backend.website.domain.IssuedServiceApiKey;
import com.red_escuela.backend.website.service.ServiceApiKeyIssuer;

@UseCase
public class IssueServiceApiKeyService implements IssueServiceApiKeyUseCase {

    private final ServiceApiKeyIssuer serviceApiKeyIssuer;

    public IssueServiceApiKeyService(ServiceApiKeyIssuer serviceApiKeyIssuer) {
        this.serviceApiKeyIssuer = serviceApiKeyIssuer;
    }

    @Override
    public IssuedServiceApiKey issueServiceApiKey(IssueServiceApiKeyCommand command) {
        return serviceApiKeyIssuer.issueServiceApiKey(command);
    }
}

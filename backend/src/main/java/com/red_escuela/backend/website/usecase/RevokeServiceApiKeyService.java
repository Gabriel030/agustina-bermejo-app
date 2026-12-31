package com.red_escuela.backend.website.usecase;

import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.website.service.ServiceApiKeyRevoker;

@UseCase
public class RevokeServiceApiKeyService implements RevokeServiceApiKeyUseCase {

    private final ServiceApiKeyRevoker serviceApiKeyRevoker;

    public RevokeServiceApiKeyService(ServiceApiKeyRevoker serviceApiKeyRevoker) {
        this.serviceApiKeyRevoker = serviceApiKeyRevoker;
    }

    @Override
    public void revokeServiceApiKey(String keyId) {
        serviceApiKeyRevoker.revokeServiceApiKey(keyId);
    }
}

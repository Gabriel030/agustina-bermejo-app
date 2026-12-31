package com.red_escuela.backend.website.dto;

import com.red_escuela.backend.website.domain.IssuedServiceApiKey;

public record IssuedServiceApiKeyResponse(String keyId, String secret) {

    public static IssuedServiceApiKeyResponse of(IssuedServiceApiKey issued) {
        return new IssuedServiceApiKeyResponse(issued.keyId(), issued.secret());
    }

    @Override
    public String toString() {
        return "IssuedServiceApiKeyResponse[keyId=" + keyId + "]";
    }
}

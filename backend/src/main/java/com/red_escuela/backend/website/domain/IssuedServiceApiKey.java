package com.red_escuela.backend.website.domain;

public record IssuedServiceApiKey(String keyId, String secret) {

    @Override
    public String toString() {
        return "IssuedServiceApiKey[keyId=" + keyId + "]";
    }
}

package com.red_escuela.backend.website.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class ServiceApiKeyNotFoundException extends NotFoundException {
    public ServiceApiKeyNotFoundException(String keyId) {
        super("No existe la clave de servicio " + keyId);
    }
}

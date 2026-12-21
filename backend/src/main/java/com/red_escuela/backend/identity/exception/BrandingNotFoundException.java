package com.red_escuela.backend.identity.exception;

import com.red_escuela.backend.shared.exception.NotFoundException;

public class BrandingNotFoundException extends NotFoundException {
    public BrandingNotFoundException() {
        super("La institución no cargó esa imagen");
    }
}

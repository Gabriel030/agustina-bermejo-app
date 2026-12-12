package com.red_escuela.backend.platform.exception;

import com.red_escuela.backend.platform.model.FeatureCode;
import com.red_escuela.backend.shared.exception.BadRequestException;

public class FeatureChangeNotSupportedFromPanelException extends BadRequestException {
    public FeatureChangeNotSupportedFromPanelException(FeatureCode code) {
        super(code + " tiene modos y su cambio exige confirmación en el instituto: no se puede pedir desde el panel");
    }
}

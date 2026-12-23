package com.red_escuela.backend.platform.domain;

import com.red_escuela.backend.platform.domain.BrandingImageKind;

public record DesiredBrandingCommand(Long commandId, BrandingImageKind kind, BrandingCommandAction action, String contentType, byte[] content) {
}

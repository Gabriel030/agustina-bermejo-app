package com.red_escuela.backend.identity.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record WebAppManifestIcon(String src, String sizes, String type, String purpose) {
}

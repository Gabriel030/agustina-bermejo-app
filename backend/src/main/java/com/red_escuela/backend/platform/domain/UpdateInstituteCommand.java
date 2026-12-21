package com.red_escuela.backend.platform.domain;

public record UpdateInstituteCommand(Long instituteId, String name, String webAddress) {
}

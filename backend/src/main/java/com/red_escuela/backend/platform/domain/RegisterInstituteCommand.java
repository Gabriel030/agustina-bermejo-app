package com.red_escuela.backend.platform.domain;

import org.springframework.lang.Nullable;

public record RegisterInstituteCommand(String name, String webAddress, InstituteEnvironment environment, @Nullable String hostLabel,
                                       @Nullable RequestInstituteAdminCommand firstAdmin) {
}

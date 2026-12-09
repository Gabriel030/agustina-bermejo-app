package com.red_escuela.backend.architecture.fixture.permission;

import org.springframework.security.access.prepost.PreAuthorize;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

@Retention(RetentionPolicy.RUNTIME)
@PreAuthorize("hasRole('DOCENTE')")
public @interface RoleMetaFixture {
}

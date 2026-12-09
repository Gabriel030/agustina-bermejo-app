package com.red_escuela.backend.architecture.fixture.permission;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@RequestMapping("/other")
public class ForeignPrefixFixture {

    @GetMapping("/me/fixture-prefixed")
    @PreAuthorize("hasRole('DOCENTE')")
    public void selfServiceLookingPathUnderAnotherClassPrefix() {
    }
}

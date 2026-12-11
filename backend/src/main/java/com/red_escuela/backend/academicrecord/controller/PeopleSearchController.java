package com.red_escuela.backend.academicrecord.controller;

import com.red_escuela.backend.academicrecord.dto.PeopleSearchResponse;
import com.red_escuela.backend.academicrecord.usecase.SearchPeopleUseCase;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/people")
public class PeopleSearchController {

    private final SearchPeopleUseCase searchPeopleUseCase;

    public PeopleSearchController(SearchPeopleUseCase searchPeopleUseCase) {
        this.searchPeopleUseCase = searchPeopleUseCase;
    }

    @GetMapping("/search")
    @PreAuthorize("@permissionGate.allows(authentication, 'identity.read_students') or @permissionGate.allows(authentication, 'enrollment.read_prospects') or @permissionGate.allows(authentication, 'identity.read_staff')")
    public PeopleSearchResponse search(@RequestParam(name = "q", defaultValue = "") String query) {
        return searchPeopleUseCase.search(query);
    }
}

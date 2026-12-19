package com.red_escuela.backend.identity.controller;

import com.red_escuela.backend.identity.dto.InstitutionResponse;
import com.red_escuela.backend.identity.usecase.institution.ListInstitutionsUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/institutions")
public class InstitutionController {
    private final ListInstitutionsUseCase listInstitutions;

    public InstitutionController(ListInstitutionsUseCase listInstitutions) {
        this.listInstitutions = listInstitutions;
    }

    @GetMapping
    public List<InstitutionResponse> list() {
        return listInstitutions.list();
    }
}

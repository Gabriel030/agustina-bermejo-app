package com.red_escuela.backend.academicrecord.controller;

import com.red_escuela.backend.academicrecord.dto.PeopleSearchAccessResponse;
import com.red_escuela.backend.academicrecord.usecase.ReadPeopleSearchAccessUseCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/me/people-search-access")
public class MePeopleSearchAccessController {

    private final ReadPeopleSearchAccessUseCase readPeopleSearchAccessUseCase;

    public MePeopleSearchAccessController(ReadPeopleSearchAccessUseCase readPeopleSearchAccessUseCase) {
        this.readPeopleSearchAccessUseCase = readPeopleSearchAccessUseCase;
    }

    @GetMapping
    public PeopleSearchAccessResponse read() {
        return readPeopleSearchAccessUseCase.read();
    }
}

package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.dto.TeachingSectionResponse;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.service.CurrentInstructorService;
import com.red_escuela.backend.academicstructure.usecase.ListTeachingSectionsByInstructorUseCase;
import com.red_escuela.backend.identity.api.RequiresTeachingRole;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class MeTeachingSectionController {

    private final ListTeachingSectionsByInstructorUseCase listTeachingSections;
    private final CurrentInstructorService currentInstructorService;

    public MeTeachingSectionController(ListTeachingSectionsByInstructorUseCase listTeachingSections, CurrentInstructorService currentInstructorService) {
        this.listTeachingSections = listTeachingSections;
        this.currentInstructorService = currentInstructorService;
    }

    @GetMapping("/me/teaching-sections")
    @RequiresTeachingRole
    public List<TeachingSectionResponse> mine() {
        Instructor instructor = currentInstructorService.resolveCurrentInstructor();
        return listTeachingSections.list(instructor.getId());
    }
}

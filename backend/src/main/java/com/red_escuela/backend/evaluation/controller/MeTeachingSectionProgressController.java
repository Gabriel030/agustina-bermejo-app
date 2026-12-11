package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.academicstructure.service.CurrentInstructorService;
import com.red_escuela.backend.evaluation.dto.TeachingSectionProgressResponse;
import com.red_escuela.backend.evaluation.usecase.teachersections.ListTeachingSectionProgressUseCase;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class MeTeachingSectionProgressController {

    private final ListTeachingSectionProgressUseCase listProgressUseCase;
    private final CurrentInstructorService currentInstructorService;

    public MeTeachingSectionProgressController(ListTeachingSectionProgressUseCase listProgressUseCase,
            CurrentInstructorService currentInstructorService) {
        this.listProgressUseCase = listProgressUseCase;
        this.currentInstructorService = currentInstructorService;
    }

    @GetMapping("/me/teaching-sections/progress")
    @PreAuthorize("hasRole('DOCENTE')")
    public List<TeachingSectionProgressResponse> progress() {
        return listProgressUseCase.listTeachingSectionProgress(currentInstructorService.resolveCurrentInstructor().getId());
    }
}

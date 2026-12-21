package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.dto.InstructorSummaryResponse;
import com.red_escuela.backend.academicstructure.usecase.ListInstructorsUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class InstructorController {

    private final ListInstructorsUseCase listInstructors;

    public InstructorController(ListInstructorsUseCase listInstructors) {
        this.listInstructors = listInstructors;
    }

    @GetMapping("/instructors")
    @RequiresPermission(code = "academicstructure.read_instructors")
    public List<InstructorSummaryResponse> list() {
        return listInstructors.list();
    }
}

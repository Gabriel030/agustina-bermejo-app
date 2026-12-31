package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.evaluation.dto.StudentGradeProjectionResponse;
import com.red_escuela.backend.evaluation.usecase.gradeprojection.ReadMyGradeProjectionCommand;
import com.red_escuela.backend.evaluation.usecase.gradeprojection.ReadMyGradeProjectionUseCase;
import com.red_escuela.backend.identity.specialist.CurrentStudentService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/me")
public class MeGradeProjectionController {

    private final CurrentStudentService currentStudentService;
    private final ReadMyGradeProjectionUseCase readMyGradeProjection;

    public MeGradeProjectionController(CurrentStudentService currentStudentService,
                                       ReadMyGradeProjectionUseCase readMyGradeProjection) {
        this.currentStudentService = currentStudentService;
        this.readMyGradeProjection = readMyGradeProjection;
    }

    @GetMapping("/section-enrollments/{id}/grade-projection")
    public StudentGradeProjectionResponse myGradeProjection(@PathVariable Long id) {
        return readMyGradeProjection.readMyGradeProjection(
                new ReadMyGradeProjectionCommand(currentStudentService.resolveCurrentStudent().getId(), id));
    }
}

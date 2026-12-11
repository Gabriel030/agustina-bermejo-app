package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.academicstructure.service.CurrentInstructorService;
import com.red_escuela.backend.evaluation.domain.TeacherCurrentSectionsFilter;
import com.red_escuela.backend.evaluation.domain.TeacherSectionPendingFilter;
import com.red_escuela.backend.evaluation.domain.TeacherSectionSort;
import com.red_escuela.backend.evaluation.dto.TeacherCurrentSectionsPageResponse;
import com.red_escuela.backend.evaluation.dto.TeacherHistorySectionsPageResponse;
import com.red_escuela.backend.evaluation.usecase.teachersections.ListTeacherCurrentSectionsCommand;
import com.red_escuela.backend.evaluation.usecase.teachersections.ListTeacherCurrentSectionsUseCase;
import com.red_escuela.backend.evaluation.usecase.teachersections.ListTeacherHistorySectionsCommand;
import com.red_escuela.backend.evaluation.usecase.teachersections.ListTeacherHistorySectionsUseCase;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MeTeachingSectionOverviewController {

    private final ListTeacherCurrentSectionsUseCase listCurrentSectionsUseCase;
    private final ListTeacherHistorySectionsUseCase listHistorySectionsUseCase;
    private final CurrentInstructorService currentInstructorService;

    public MeTeachingSectionOverviewController(ListTeacherCurrentSectionsUseCase listCurrentSectionsUseCase,
            ListTeacherHistorySectionsUseCase listHistorySectionsUseCase, CurrentInstructorService currentInstructorService) {
        this.listCurrentSectionsUseCase = listCurrentSectionsUseCase;
        this.listHistorySectionsUseCase = listHistorySectionsUseCase;
        this.currentInstructorService = currentInstructorService;
    }

    @GetMapping("/me/teaching-sections/current")
    @PreAuthorize("hasRole('DOCENTE')")
    public TeacherCurrentSectionsPageResponse current(@RequestParam(required = false) String q,
            @RequestParam(required = false) String career, @RequestParam(required = false) TeacherSectionPendingFilter pending,
            @RequestParam(defaultValue = "PENDING") TeacherSectionSort sort, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return listCurrentSectionsUseCase.list(new ListTeacherCurrentSectionsCommand(
                currentInstructorService.resolveCurrentInstructor().getId(),
                new TeacherCurrentSectionsFilter(q, career, pending, sort), page, size));
    }

    @GetMapping("/me/teaching-sections/history")
    @PreAuthorize("hasRole('DOCENTE')")
    public TeacherHistorySectionsPageResponse history(@RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size) {
        return listHistorySectionsUseCase.list(new ListTeacherHistorySectionsCommand(
                currentInstructorService.resolveCurrentInstructor().getId(), q, page, size));
    }
}

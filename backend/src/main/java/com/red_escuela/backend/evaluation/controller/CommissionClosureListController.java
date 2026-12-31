package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.evaluation.domain.CommissionClosureListFilter;
import com.red_escuela.backend.evaluation.domain.CommissionClosureSort;
import com.red_escuela.backend.evaluation.dto.CommissionClosurePageResponse;
import com.red_escuela.backend.evaluation.entity.ClosureStatus;
import com.red_escuela.backend.evaluation.usecase.closure.ListCommissionClosuresCommand;
import com.red_escuela.backend.evaluation.usecase.closure.ListCommissionClosuresUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CommissionClosureListController {

    private final ListCommissionClosuresUseCase listCommissionClosuresUseCase;

    public CommissionClosureListController(ListCommissionClosuresUseCase listCommissionClosuresUseCase) {
        this.listCommissionClosuresUseCase = listCommissionClosuresUseCase;
    }

    @GetMapping("/commission-closures")
    @Operation(description = "Sin sort: pendientes de revisión primero y luego por fecha de estado descendente. Con sort (COMMISSION, TERM, INSTRUCTOR, STUDENTS o STATUS) ordena por esa columna, ascendente salvo descending=true. La búsqueda q alcanza materia, comisión, código y nombre del docente. commission alcanza materia, comisión y código, instructor el nombre del docente, y minStudents y maxStudents acotan la cantidad de alumnos con extremos incluidos; los contadores por estado respetan estos filtros.")
    @RequiresPermission(code = "evaluation.read_commission_closures")
    public CommissionClosurePageResponse listCommissionClosures(@RequestParam(required = false) ClosureStatus status,
            @RequestParam(required = false) Long termId, @RequestParam(required = false) String q,
            @RequestParam(required = false) CommissionClosureSort sort, @RequestParam(defaultValue = "false") boolean descending,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String commission, @RequestParam(required = false) String instructor,
            @RequestParam(required = false) Integer minStudents, @RequestParam(required = false) Integer maxStudents) {
        return listCommissionClosuresUseCase.list(new ListCommissionClosuresCommand(
                new CommissionClosureListFilter(status, termId, q, sort, descending, commission, instructor, minStudents, maxStudents),
                page, size));
    }
}

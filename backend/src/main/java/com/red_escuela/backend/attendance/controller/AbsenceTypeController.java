package com.red_escuela.backend.attendance.controller;

import com.red_escuela.backend.attendance.dto.AbsenceTypeAssignmentResponse;
import com.red_escuela.backend.attendance.dto.AbsenceTypeResponse;
import com.red_escuela.backend.attendance.dto.AssignAbsenceTypeRequest;
import com.red_escuela.backend.attendance.dto.SaveAbsenceTypeRequest;
import com.red_escuela.backend.attendance.dto.SetAbsenceTypeActiveRequest;
import com.red_escuela.backend.attendance.usecase.absencetype.AssignAbsenceTypeCommand;
import com.red_escuela.backend.attendance.usecase.absencetype.AssignAbsenceTypeUseCase;
import com.red_escuela.backend.attendance.usecase.absencetype.CreateAbsenceTypeCommand;
import com.red_escuela.backend.attendance.usecase.absencetype.CreateAbsenceTypeUseCase;
import com.red_escuela.backend.attendance.usecase.absencetype.ListAbsenceTypesUseCase;
import com.red_escuela.backend.attendance.usecase.absencetype.SetAbsenceTypeActiveCommand;
import com.red_escuela.backend.attendance.usecase.absencetype.SetAbsenceTypeActiveUseCase;
import com.red_escuela.backend.attendance.usecase.absencetype.UpdateAbsenceTypeCommand;
import com.red_escuela.backend.attendance.usecase.absencetype.UpdateAbsenceTypeUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class AbsenceTypeController {
    private final ListAbsenceTypesUseCase listAbsenceTypesUseCase;
    private final CreateAbsenceTypeUseCase createAbsenceTypeUseCase;
    private final UpdateAbsenceTypeUseCase updateAbsenceTypeUseCase;
    private final SetAbsenceTypeActiveUseCase setAbsenceTypeActiveUseCase;
    private final AssignAbsenceTypeUseCase assignAbsenceTypeUseCase;

    public AbsenceTypeController(ListAbsenceTypesUseCase listAbsenceTypesUseCase,
                                 CreateAbsenceTypeUseCase createAbsenceTypeUseCase,
                                 UpdateAbsenceTypeUseCase updateAbsenceTypeUseCase,
                                 SetAbsenceTypeActiveUseCase setAbsenceTypeActiveUseCase,
                                 AssignAbsenceTypeUseCase assignAbsenceTypeUseCase) {
        this.listAbsenceTypesUseCase = listAbsenceTypesUseCase;
        this.createAbsenceTypeUseCase = createAbsenceTypeUseCase;
        this.updateAbsenceTypeUseCase = updateAbsenceTypeUseCase;
        this.setAbsenceTypeActiveUseCase = setAbsenceTypeActiveUseCase;
        this.assignAbsenceTypeUseCase = assignAbsenceTypeUseCase;
    }

    @GetMapping("/attendance/absence-types")
    @RequiresPermission(code = "attendance.assign_absence_type")
    public List<AbsenceTypeResponse> list() {
        return listAbsenceTypesUseCase.listAbsenceTypes();
    }

    @PostMapping("/attendance/absence-types")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "attendance.manage_absence_types")
    public AbsenceTypeResponse create(@Valid @RequestBody SaveAbsenceTypeRequest request) {
        return createAbsenceTypeUseCase.createAbsenceType(new CreateAbsenceTypeCommand(request.name(), request.weight()));
    }

    @PutMapping("/attendance/absence-types/{id}")
    @RequiresPermission(code = "attendance.manage_absence_types")
    public AbsenceTypeResponse update(@PathVariable Long id, @Valid @RequestBody SaveAbsenceTypeRequest request) {
        return updateAbsenceTypeUseCase.updateAbsenceType(new UpdateAbsenceTypeCommand(id, request.name(), request.weight()));
    }

    @PutMapping("/attendance/absence-types/{id}/active")
    @RequiresPermission(code = "attendance.manage_absence_types")
    public AbsenceTypeResponse setActive(@PathVariable Long id, @Valid @RequestBody SetAbsenceTypeActiveRequest request) {
        return setAbsenceTypeActiveUseCase.setAbsenceTypeActive(new SetAbsenceTypeActiveCommand(id, request.active()));
    }

    @PutMapping("/attendance/{id}/absence-type")
    @RequiresPermission(code = "attendance.assign_absence_type")
    public AbsenceTypeAssignmentResponse assign(@PathVariable Long id, @Valid @RequestBody AssignAbsenceTypeRequest request) {
        return assignAbsenceTypeUseCase.assignAbsenceType(new AssignAbsenceTypeCommand(id, request.absenceTypeId()));
    }
}

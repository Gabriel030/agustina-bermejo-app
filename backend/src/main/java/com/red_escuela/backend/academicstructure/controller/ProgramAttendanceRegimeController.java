package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.dto.AttendanceRegimeResponse;
import com.red_escuela.backend.academicstructure.dto.UpdateAttendanceRegimeRequest;
import com.red_escuela.backend.academicstructure.usecase.GetProgramAttendanceRegimeUseCase;
import com.red_escuela.backend.academicstructure.usecase.UpdateProgramAttendanceRegimeCommand;
import com.red_escuela.backend.academicstructure.usecase.UpdateProgramAttendanceRegimeUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/programs")
public class ProgramAttendanceRegimeController {

    private final GetProgramAttendanceRegimeUseCase getAttendanceRegime;
    private final UpdateProgramAttendanceRegimeUseCase updateAttendanceRegime;

    public ProgramAttendanceRegimeController(GetProgramAttendanceRegimeUseCase getAttendanceRegime,
            UpdateProgramAttendanceRegimeUseCase updateAttendanceRegime) {
        this.getAttendanceRegime = getAttendanceRegime;
        this.updateAttendanceRegime = updateAttendanceRegime;
    }

    @GetMapping("/{id}/attendance-regime")
    @RequiresPermission(code = "attendance.configure_regime")
    public AttendanceRegimeResponse getAttendanceRegime(@PathVariable Long id) {
        return getAttendanceRegime.execute(id);
    }

    @PutMapping("/{id}/attendance-regime")
    @RequiresPermission(code = "attendance.configure_regime")
    public AttendanceRegimeResponse updateAttendanceRegime(@PathVariable Long id,
            @Valid @RequestBody UpdateAttendanceRegimeRequest request) {
        return updateAttendanceRegime.execute(
                new UpdateProgramAttendanceRegimeCommand(id, request.regime(), request.classHourMinutes()));
    }
}

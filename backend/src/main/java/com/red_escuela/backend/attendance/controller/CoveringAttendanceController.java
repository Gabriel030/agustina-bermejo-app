package com.red_escuela.backend.attendance.controller;

import com.red_escuela.backend.attendance.domain.CoveringSectionKind;
import com.red_escuela.backend.attendance.dto.AttendanceResponse;
import com.red_escuela.backend.attendance.dto.CoveringAttendanceRequest;
import com.red_escuela.backend.attendance.dto.CoveringAttendanceResponse;
import com.red_escuela.backend.attendance.dto.RecordTeacherAttendanceRequest;
import com.red_escuela.backend.attendance.dto.TeacherAttendanceResponse;
import com.red_escuela.backend.attendance.usecase.cover.GetCoveringAttendanceCommand;
import com.red_escuela.backend.attendance.usecase.cover.GetCoveringAttendanceUseCase;
import com.red_escuela.backend.attendance.usecase.cover.LoadCoveringAttendanceCommand;
import com.red_escuela.backend.attendance.usecase.cover.LoadCoveringAttendanceUseCase;
import com.red_escuela.backend.attendance.usecase.cover.RecordCoveringTeacherAttendanceCommand;
import com.red_escuela.backend.attendance.usecase.cover.RecordCoveringTeacherAttendanceUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CoveringAttendanceController {

    private final GetCoveringAttendanceUseCase getCoveringAttendanceUseCase;
    private final RecordCoveringTeacherAttendanceUseCase recordCoveringTeacherAttendanceUseCase;
    private final LoadCoveringAttendanceUseCase loadCoveringAttendanceUseCase;

    public CoveringAttendanceController(GetCoveringAttendanceUseCase getCoveringAttendanceUseCase,
                                        RecordCoveringTeacherAttendanceUseCase recordCoveringTeacherAttendanceUseCase,
                                        LoadCoveringAttendanceUseCase loadCoveringAttendanceUseCase) {
        this.getCoveringAttendanceUseCase = getCoveringAttendanceUseCase;
        this.recordCoveringTeacherAttendanceUseCase = recordCoveringTeacherAttendanceUseCase;
        this.loadCoveringAttendanceUseCase = loadCoveringAttendanceUseCase;
    }

    @GetMapping("/program-sections/{id}/covering-attendance")
    @RequiresPermission(code = "attendance.cover_absent_teacher")
    public CoveringAttendanceResponse getProgramSectionCoveringAttendance(
            @PathVariable Long id, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate classDate) {
        return getCoveringAttendanceUseCase.execute(new GetCoveringAttendanceCommand(CoveringSectionKind.PROGRAM, id, classDate));
    }

    @PutMapping("/program-sections/{id}/covering-attendance/teachers/{instructorId}")
    @RequiresPermission(code = "attendance.cover_absent_teacher")
    public TeacherAttendanceResponse recordProgramSectionCoveringTeacherAttendance(
            @PathVariable Long id, @PathVariable Long instructorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate classDate,
            @Valid @RequestBody RecordTeacherAttendanceRequest request) {
        return recordCoveringTeacherAttendanceUseCase.execute(new RecordCoveringTeacherAttendanceCommand(
                CoveringSectionKind.PROGRAM, id, classDate, instructorId,
                request.status(), request.arrivalTime(), request.justificationReason()));
    }

    @PostMapping("/program-sections/{id}/covering-attendance")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "attendance.cover_absent_teacher")
    public List<AttendanceResponse> loadProgramSectionCoveringAttendance(
            @PathVariable Long id, @Valid @RequestBody CoveringAttendanceRequest request) {
        return loadCoveringAttendanceUseCase.execute(new LoadCoveringAttendanceCommand(CoveringSectionKind.PROGRAM, id, request));
    }

    @GetMapping("/course-sections/{id}/covering-attendance")
    @RequiresPermission(code = "attendance.cover_absent_teacher")
    public CoveringAttendanceResponse getCourseSectionCoveringAttendance(
            @PathVariable Long id, @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate classDate) {
        return getCoveringAttendanceUseCase.execute(new GetCoveringAttendanceCommand(CoveringSectionKind.COURSE, id, classDate));
    }

    @PutMapping("/course-sections/{id}/covering-attendance/teachers/{instructorId}")
    @RequiresPermission(code = "attendance.cover_absent_teacher")
    public TeacherAttendanceResponse recordCourseSectionCoveringTeacherAttendance(
            @PathVariable Long id, @PathVariable Long instructorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate classDate,
            @Valid @RequestBody RecordTeacherAttendanceRequest request) {
        return recordCoveringTeacherAttendanceUseCase.execute(new RecordCoveringTeacherAttendanceCommand(
                CoveringSectionKind.COURSE, id, classDate, instructorId,
                request.status(), request.arrivalTime(), request.justificationReason()));
    }

    @PostMapping("/course-sections/{id}/covering-attendance")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "attendance.cover_absent_teacher")
    public List<AttendanceResponse> loadCourseSectionCoveringAttendance(
            @PathVariable Long id, @Valid @RequestBody CoveringAttendanceRequest request) {
        return loadCoveringAttendanceUseCase.execute(new LoadCoveringAttendanceCommand(CoveringSectionKind.COURSE, id, request));
    }
}

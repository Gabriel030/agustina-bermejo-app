package com.red_escuela.backend.attendance.controller;

import com.red_escuela.backend.academicstructure.service.CurrentInstructorService;
import com.red_escuela.backend.attendance.dto.RecordTeacherAttendanceRequest;
import com.red_escuela.backend.attendance.dto.TeacherAttendanceReportResponse;
import com.red_escuela.backend.attendance.dto.TeacherAttendanceResponse;
import com.red_escuela.backend.attendance.usecase.teacher.GetTeacherAttendanceReportCommand;
import com.red_escuela.backend.attendance.usecase.teacher.GetTeacherAttendanceReportUseCase;
import com.red_escuela.backend.attendance.usecase.teacher.ListClassSessionTeacherAttendanceCommand;
import com.red_escuela.backend.attendance.usecase.teacher.ListClassSessionTeacherAttendanceUseCase;
import com.red_escuela.backend.attendance.usecase.teacher.RecordTeacherAttendanceCommand;
import com.red_escuela.backend.attendance.usecase.teacher.RecordTeacherAttendanceUseCase;
import com.red_escuela.backend.shared.permission.AuthenticatedRoles;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
public class TeacherAttendanceController {

    private final RecordTeacherAttendanceUseCase recordTeacherAttendanceUseCase;
    private final ListClassSessionTeacherAttendanceUseCase listClassSessionTeacherAttendanceUseCase;
    private final GetTeacherAttendanceReportUseCase getTeacherAttendanceReportUseCase;
    private final CurrentInstructorService currentInstructorService;

    public TeacherAttendanceController(RecordTeacherAttendanceUseCase recordTeacherAttendanceUseCase,
                                       ListClassSessionTeacherAttendanceUseCase listClassSessionTeacherAttendanceUseCase,
                                       GetTeacherAttendanceReportUseCase getTeacherAttendanceReportUseCase,
                                       CurrentInstructorService currentInstructorService) {
        this.recordTeacherAttendanceUseCase = recordTeacherAttendanceUseCase;
        this.listClassSessionTeacherAttendanceUseCase = listClassSessionTeacherAttendanceUseCase;
        this.getTeacherAttendanceReportUseCase = getTeacherAttendanceReportUseCase;
        this.currentInstructorService = currentInstructorService;
    }

    @PutMapping("/class-sessions/{id}/teacher-attendance/{instructorId}")
    @RequiresPermission(code = "attendance.record_teacher")
    public TeacherAttendanceResponse recordTeacherAttendance(
            @PathVariable Long id, @PathVariable Long instructorId, @Valid @RequestBody RecordTeacherAttendanceRequest request) {
        return recordTeacherAttendanceUseCase.recordTeacherAttendance(new RecordTeacherAttendanceCommand(
                id, instructorId, request.status(), request.arrivalTime(), request.justificationReason()));
    }

    @GetMapping("/class-sessions/{id}/teacher-attendance")
    @RequiresPermission(code = "attendance.read_teacher")
    public List<TeacherAttendanceResponse> listClassSessionTeacherAttendance(@PathVariable Long id) {
        return listClassSessionTeacherAttendanceUseCase.listClassSessionTeacherAttendance(
                new ListClassSessionTeacherAttendanceCommand(id, resolveInstructorIdIfTeacher()));
    }

    @GetMapping("/teacher-attendance/report")
    @RequiresPermission(code = "attendance.read_teacher")
    public TeacherAttendanceReportResponse getTeacherAttendanceReport(
            @RequestParam(required = false) Long instructorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        Long ownInstructorId = resolveInstructorIdIfTeacher();
        Long requested = instructorId != null ? instructorId : ownInstructorId;
        return getTeacherAttendanceReportUseCase.getTeacherAttendanceReport(
                new GetTeacherAttendanceReportCommand(requested, ownInstructorId, from, to));
    }

    private Long resolveInstructorIdIfTeacher() {
        boolean isTeacher = AuthenticatedRoles.has(SecurityContextHolder.getContext().getAuthentication(), "DOCENTE");
        return isTeacher ? currentInstructorService.resolveCurrentInstructor().getId() : null;
    }
}

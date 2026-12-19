package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.dto.ClassroomAvailabilityResponse;
import com.red_escuela.backend.academicstructure.dto.ClassroomOccupancyResponse;
import com.red_escuela.backend.academicstructure.dto.ClassroomResponse;
import com.red_escuela.backend.academicstructure.dto.CreateClassroomRequest;
import com.red_escuela.backend.academicstructure.dto.UpdateClassroomRequest;
import com.red_escuela.backend.academicstructure.usecase.classroom.ReactivateClassroomUseCase;
import com.red_escuela.backend.academicstructure.usecase.classroom.UpdateClassroomUseCase;
import com.red_escuela.backend.academicstructure.usecase.classroom.CreateClassroomUseCase;
import com.red_escuela.backend.academicstructure.usecase.classroom.DeactivateClassroomUseCase;
import com.red_escuela.backend.academicstructure.usecase.classroom.GetClassroomAvailabilityUseCase;
import com.red_escuela.backend.academicstructure.usecase.classroom.GetClassroomOccupancyUseCase;
import com.red_escuela.backend.academicstructure.usecase.classroom.ListClassroomsUseCase;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@RestController
public class ClassroomController {

    private final CreateClassroomUseCase createClassroom;
    private final ListClassroomsUseCase listClassrooms;
    private final DeactivateClassroomUseCase deactivateClassroom;
    private final GetClassroomAvailabilityUseCase getAvailability;
    private final GetClassroomOccupancyUseCase getOccupancy;
    private final UpdateClassroomUseCase updateClassroom;
    private final ReactivateClassroomUseCase reactivateClassroom;

    public ClassroomController(
            CreateClassroomUseCase createClassroom,
            ListClassroomsUseCase listClassrooms,
            DeactivateClassroomUseCase deactivateClassroom,
            GetClassroomAvailabilityUseCase getAvailability,
            GetClassroomOccupancyUseCase getOccupancy,
            UpdateClassroomUseCase updateClassroom,
            ReactivateClassroomUseCase reactivateClassroom
    ) {
        this.updateClassroom = updateClassroom;
        this.reactivateClassroom = reactivateClassroom;
        this.getOccupancy = getOccupancy;
        this.createClassroom = createClassroom;
        this.listClassrooms = listClassrooms;
        this.deactivateClassroom = deactivateClassroom;
        this.getAvailability = getAvailability;
    }

    @PostMapping("/classrooms")
    @ResponseStatus(HttpStatus.CREATED)
    @RequiresPermission(code = "academicstructure.manage_classrooms")
    public ClassroomResponse create(@Valid @RequestBody CreateClassroomRequest request) {
        return createClassroom.create(request);
    }

    @GetMapping("/classrooms")
    @PreAuthorize("isAuthenticated()")
    public List<ClassroomResponse> list(@RequestParam(defaultValue = "false") boolean includeInactive) {
        return listClassrooms.list(includeInactive);
    }

    @PutMapping("/classrooms/{id}")
    @RequiresPermission(code = "academicstructure.manage_classrooms")
    public ClassroomResponse update(@PathVariable Long id, @Valid @RequestBody UpdateClassroomRequest request) {
        return updateClassroom.update(id, request);
    }

    @PostMapping("/classrooms/{id}/reactivate")
    @RequiresPermission(code = "academicstructure.manage_classrooms")
    public ClassroomResponse reactivate(@PathVariable Long id) {
        return reactivateClassroom.reactivate(id);
    }

    @PostMapping("/classrooms/{id}/deactivate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "academicstructure.manage_classrooms")
    public void deactivate(@PathVariable Long id) {
        deactivateClassroom.deactivate(id);
    }

    @GetMapping("/terms/{id}/classrooms/availability")
    @PreAuthorize("isAuthenticated()")
    public List<ClassroomAvailabilityResponse> availability(
            @PathVariable Long id,
            @RequestParam DayOfWeek dayOfWeek,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime,
            @RequestParam(required = false) Integer seats
    ) {
        return getAvailability.getAvailability(id, dayOfWeek, startTime, endTime, seats);
    }

    @GetMapping("/classrooms/{id}/occupancy")
    @RequiresPermission(code = "academicstructure.read_classroom_occupancy")
    public ClassroomOccupancyResponse occupancy(
            @PathVariable Long id,
            @RequestParam Long termId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        return getOccupancy.getOccupancy(id, termId, from, to);
    }
}

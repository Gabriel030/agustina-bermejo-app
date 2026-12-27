package com.red_escuela.backend.attendance.controller;

import com.red_escuela.backend.attendance.domain.ClassBookSectionKind;
import com.red_escuela.backend.academicstructure.service.CurrentInstructorService;
import com.red_escuela.backend.attendance.dto.ClassBookPageResponse;
import com.red_escuela.backend.attendance.dto.ClassSessionResponse;
import com.red_escuela.backend.attendance.dto.ClassSessionRevisionResponse;
import com.red_escuela.backend.attendance.dto.ExportedAttendanceFile;
import com.red_escuela.backend.attendance.dto.UpdateClassSessionNotesRequest;
import com.red_escuela.backend.attendance.usecase.classbook.ExportClassBookCommand;
import com.red_escuela.backend.attendance.usecase.classbook.ExportClassBookUseCase;
import com.red_escuela.backend.attendance.usecase.classbook.ListClassBookCommand;
import com.red_escuela.backend.attendance.usecase.classbook.ListClassBookUseCase;
import com.red_escuela.backend.attendance.usecase.classbook.ListClassSessionRevisionsCommand;
import com.red_escuela.backend.attendance.usecase.classbook.ListClassSessionRevisionsUseCase;
import com.red_escuela.backend.attendance.usecase.classbook.UpdateClassSessionNotesCommand;
import com.red_escuela.backend.attendance.usecase.classbook.UpdateClassSessionNotesUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import com.red_escuela.backend.attendance.usecase.scope.FindScopedInstructorIdUseCase;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
public class ClassBookController {

    private final ListClassBookUseCase listClassBookUseCase;
    private final UpdateClassSessionNotesUseCase updateClassSessionNotesUseCase;
    private final ExportClassBookUseCase exportClassBookUseCase;
    private final ListClassSessionRevisionsUseCase listClassSessionRevisionsUseCase;
    private final CurrentInstructorService currentInstructorService;
    private final FindScopedInstructorIdUseCase findScopedInstructorIdUseCase;

    public ClassBookController(ListClassBookUseCase listClassBookUseCase,
                               UpdateClassSessionNotesUseCase updateClassSessionNotesUseCase,
                               ExportClassBookUseCase exportClassBookUseCase,
                               ListClassSessionRevisionsUseCase listClassSessionRevisionsUseCase,
                               CurrentInstructorService currentInstructorService,
                               FindScopedInstructorIdUseCase findScopedInstructorIdUseCase) {
        this.listClassBookUseCase = listClassBookUseCase;
        this.updateClassSessionNotesUseCase = updateClassSessionNotesUseCase;
        this.exportClassBookUseCase = exportClassBookUseCase;
        this.listClassSessionRevisionsUseCase = listClassSessionRevisionsUseCase;
        this.currentInstructorService = currentInstructorService;
        this.findScopedInstructorIdUseCase = findScopedInstructorIdUseCase;
    }

    @GetMapping("/program-sections/{id}/class-book")
    @RequiresPermission(code = "attendance.read_section")
    public ClassBookPageResponse listProgramSectionClassBook(
            @PathVariable Long id, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return listClassBookUseCase.listClassBook(
                new ListClassBookCommand(ClassBookSectionKind.PROGRAM, id, resolveInstructorIdIfTeacher(), page, size));
    }

    @GetMapping("/course-sections/{id}/class-book")
    @RequiresPermission(code = "attendance.read_section")
    public ClassBookPageResponse listCourseSectionClassBook(
            @PathVariable Long id, @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size) {
        return listClassBookUseCase.listClassBook(
                new ListClassBookCommand(ClassBookSectionKind.COURSE, id, resolveInstructorIdIfTeacher(), page, size));
    }

    @PatchMapping("/program-sections/{id}/class-sessions/{date}")
    @RequiresPermission(code = "attendance.record")
    public ClassSessionResponse updateProgramSectionClassSessionNotes(
            @PathVariable Long id, @PathVariable LocalDate date, @Valid @RequestBody UpdateClassSessionNotesRequest request) {
        return updateClassSessionNotesUseCase.updateClassSessionNotes(new UpdateClassSessionNotesCommand(
                ClassBookSectionKind.PROGRAM, id, currentInstructorService.resolveCurrentInstructor().getId(), date,
                request.topic(), request.observations(), request.reason()));
    }

    @PatchMapping("/course-sections/{id}/class-sessions/{date}")
    @RequiresPermission(code = "attendance.record")
    public ClassSessionResponse updateCourseSectionClassSessionNotes(
            @PathVariable Long id, @PathVariable LocalDate date, @Valid @RequestBody UpdateClassSessionNotesRequest request) {
        return updateClassSessionNotesUseCase.updateClassSessionNotes(new UpdateClassSessionNotesCommand(
                ClassBookSectionKind.COURSE, id, currentInstructorService.resolveCurrentInstructor().getId(), date,
                request.topic(), request.observations(), request.reason()));
    }

    @GetMapping("/program-sections/{id}/class-sessions/{date}/revisions")
    @RequiresPermission(code = "attendance.read_section")
    public List<ClassSessionRevisionResponse> listProgramSectionClassSessionRevisions(
            @PathVariable Long id, @PathVariable LocalDate date) {
        return listClassSessionRevisionsUseCase.listClassSessionRevisions(
                new ListClassSessionRevisionsCommand(ClassBookSectionKind.PROGRAM, id, resolveInstructorIdIfTeacher(), date));
    }

    @GetMapping("/course-sections/{id}/class-sessions/{date}/revisions")
    @RequiresPermission(code = "attendance.read_section")
    public List<ClassSessionRevisionResponse> listCourseSectionClassSessionRevisions(
            @PathVariable Long id, @PathVariable LocalDate date) {
        return listClassSessionRevisionsUseCase.listClassSessionRevisions(
                new ListClassSessionRevisionsCommand(ClassBookSectionKind.COURSE, id, resolveInstructorIdIfTeacher(), date));
    }

    @GetMapping("/program-sections/{id}/class-book/export")
    @RequiresPermission(code = "attendance.export")
    public ResponseEntity<byte[]> exportProgramSectionClassBook(@PathVariable Long id, @RequestParam String format) {
        return toFileResponse(exportClassBookUseCase.exportClassBook(
                new ExportClassBookCommand(ClassBookSectionKind.PROGRAM, id, resolveInstructorIdIfTeacher(), format)));
    }

    @GetMapping("/course-sections/{id}/class-book/export")
    @RequiresPermission(code = "attendance.export")
    public ResponseEntity<byte[]> exportCourseSectionClassBook(@PathVariable Long id, @RequestParam String format) {
        return toFileResponse(exportClassBookUseCase.exportClassBook(
                new ExportClassBookCommand(ClassBookSectionKind.COURSE, id, resolveInstructorIdIfTeacher(), format)));
    }

    private ResponseEntity<byte[]> toFileResponse(ExportedAttendanceFile file) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.filename() + "\"")
                .body(file.content());
    }

    private Long resolveInstructorIdIfTeacher() {
        return findScopedInstructorIdUseCase.findScopedInstructorId();
    }
}

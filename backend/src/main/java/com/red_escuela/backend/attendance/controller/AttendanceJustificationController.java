package com.red_escuela.backend.attendance.controller;

import com.red_escuela.backend.attendance.dto.AttendanceResponse;
import com.red_escuela.backend.attendance.dto.RevertAttendanceJustificationDecisionRequest;
import com.red_escuela.backend.attendance.usecase.record.RevertAttendanceJustificationDecisionCommand;
import com.red_escuela.backend.attendance.usecase.record.RevertAttendanceJustificationDecisionUseCase;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import com.red_escuela.backend.attendance.domain.AttendanceJustificationStatus;
import com.red_escuela.backend.attendance.dto.AttendanceJustificationPage;
import com.red_escuela.backend.attendance.usecase.record.ListAttendanceJustificationsUseCase;
import com.red_escuela.backend.attendance.usecase.record.GetAttendanceJustificationAttachmentUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AttendanceJustificationController {

    private final ListAttendanceJustificationsUseCase listAttendanceJustificationsUseCase;

    private final GetAttendanceJustificationAttachmentUseCase getAttendanceJustificationAttachmentUseCase;

    private final RevertAttendanceJustificationDecisionUseCase revertAttendanceJustificationDecisionUseCase;

    public AttendanceJustificationController(ListAttendanceJustificationsUseCase listAttendanceJustificationsUseCase,
                                             GetAttendanceJustificationAttachmentUseCase getAttendanceJustificationAttachmentUseCase,
                                             RevertAttendanceJustificationDecisionUseCase revertAttendanceJustificationDecisionUseCase) {
        this.revertAttendanceJustificationDecisionUseCase = revertAttendanceJustificationDecisionUseCase;
        this.listAttendanceJustificationsUseCase = listAttendanceJustificationsUseCase;
        this.getAttendanceJustificationAttachmentUseCase = getAttendanceJustificationAttachmentUseCase;
    }

    @GetMapping("/attendance/justifications")
    @RequiresPermission(code = "attendance.read_justifications")
    public AttendanceJustificationPage listJustifications(
            @RequestParam(defaultValue = "PENDING") AttendanceJustificationStatus status,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return listAttendanceJustificationsUseCase.list(status, page, size);
    }

    @GetMapping("/attendance/{id}/justification-attachment")
    @RequiresPermission(code = "attendance.read_justifications")
    public ResponseEntity<byte[]> getJustificationAttachment(@PathVariable Long id) {
        return getAttendanceJustificationAttachmentUseCase.get(id)
                .map(attachment -> ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(attachment.contentType()))
                        .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline().filename(attachment.fileName()).build().toString())
                        .body(attachment.content()))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/attendance/{id}/revert-justification-decision")
    @RequiresPermission(code = "attendance.review_justification")
    public AttendanceResponse revertJustificationDecision(@PathVariable Long id,
                                                          @Valid @RequestBody RevertAttendanceJustificationDecisionRequest request) {
        return AttendanceResponse.from(revertAttendanceJustificationDecisionUseCase.revert(
                new RevertAttendanceJustificationDecisionCommand(id, request.reason())));
    }
}

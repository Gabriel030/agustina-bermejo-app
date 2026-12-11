package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.dto.ModifySectionRequest;
import com.red_escuela.backend.academicstructure.dto.RejectCycleRequest;
import com.red_escuela.backend.academicstructure.dto.SectionModificationPreviewResponse;
import com.red_escuela.backend.academicstructure.usecase.cycle.ApproveCourseSectionModificationUseCase;
import com.red_escuela.backend.academicstructure.usecase.cycle.PreviewCourseSectionModificationUseCase;
import com.red_escuela.backend.academicstructure.usecase.cycle.RejectCourseSectionModificationUseCase;
import com.red_escuela.backend.academicstructure.usecase.cycle.RequestCourseSectionModificationUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CourseSectionModificationController {

    private final RequestCourseSectionModificationUseCase requestModification;
    private final PreviewCourseSectionModificationUseCase previewModification;
    private final ApproveCourseSectionModificationUseCase approveModification;
    private final RejectCourseSectionModificationUseCase rejectModification;

    public CourseSectionModificationController(
            RequestCourseSectionModificationUseCase requestModification,
            PreviewCourseSectionModificationUseCase previewModification,
            ApproveCourseSectionModificationUseCase approveModification,
            RejectCourseSectionModificationUseCase rejectModification) {
        this.requestModification = requestModification;
        this.previewModification = previewModification;
        this.approveModification = approveModification;
        this.rejectModification = rejectModification;
    }

    @PostMapping("/course-sections/{id}/modification-request")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "academicstructure.request_section_modification")
    public void requestCourseSectionModification(@PathVariable Long id, @Valid @RequestBody ModifySectionRequest request) {
        requestModification.requestModification(id, request);
    }

    @PostMapping("/course-sections/{id}/modification-request/preview")
    @RequiresPermission(code = "academicstructure.request_section_modification")
    public SectionModificationPreviewResponse previewCourseSectionModification(@PathVariable Long id,
                                                                              @Valid @RequestBody ModifySectionRequest request) {
        return previewModification.preview(id, request);
    }

    @PostMapping("/course-sections/{id}/modification-request/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "academicstructure.review_section_modification")
    public void approveCourseSectionModification(@PathVariable Long id) {
        approveModification.approveModification(id);
    }

    @PostMapping("/course-sections/{id}/modification-request/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "academicstructure.review_section_modification")
    public void rejectCourseSectionModification(@PathVariable Long id, @Valid @RequestBody RejectCycleRequest request) {
        rejectModification.rejectModification(id, request.reason());
    }
}

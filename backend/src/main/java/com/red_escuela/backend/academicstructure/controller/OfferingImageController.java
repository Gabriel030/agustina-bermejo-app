package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.usecase.offeringimage.RemoveCourseImageUseCase;
import com.red_escuela.backend.academicstructure.usecase.offeringimage.RemoveProgramImageUseCase;
import com.red_escuela.backend.academicstructure.usecase.offeringimage.UploadCourseImageUseCase;
import com.red_escuela.backend.academicstructure.usecase.offeringimage.UploadProgramImageUseCase;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
public class OfferingImageController {

    private final UploadCourseImageUseCase uploadCourseImage;
    private final RemoveCourseImageUseCase removeCourseImage;
    private final UploadProgramImageUseCase uploadProgramImage;
    private final RemoveProgramImageUseCase removeProgramImage;

    public OfferingImageController(UploadCourseImageUseCase uploadCourseImage, RemoveCourseImageUseCase removeCourseImage,
                                   UploadProgramImageUseCase uploadProgramImage, RemoveProgramImageUseCase removeProgramImage) {
        this.uploadCourseImage = uploadCourseImage;
        this.removeCourseImage = removeCourseImage;
        this.uploadProgramImage = uploadProgramImage;
        this.removeProgramImage = removeProgramImage;
    }

    @PutMapping(value = "/courses/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "academicstructure.manage_courses")
    public void uploadCourse(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        uploadCourseImage.uploadCourseImage(id, file);
    }

    @DeleteMapping("/courses/{id}/image")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "academicstructure.manage_courses")
    public void removeCourse(@PathVariable Long id) {
        removeCourseImage.removeCourseImage(id);
    }

    @PutMapping(value = "/programs/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "academicstructure.manage_programs")
    public void uploadProgram(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        uploadProgramImage.uploadProgramImage(id, file);
    }

    @DeleteMapping("/programs/{id}/image")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @RequiresPermission(code = "academicstructure.manage_programs")
    public void removeProgram(@PathVariable Long id) {
        removeProgramImage.removeProgramImage(id);
    }
}

package com.red_escuela.backend.academicstructure.usecase.offeringimage;

import org.springframework.web.multipart.MultipartFile;

public interface UploadCourseImageUseCase {

    void uploadCourseImage(Long courseId, MultipartFile file);
}

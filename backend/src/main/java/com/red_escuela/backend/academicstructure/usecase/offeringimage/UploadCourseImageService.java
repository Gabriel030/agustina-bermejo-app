package com.red_escuela.backend.academicstructure.usecase.offeringimage;

import com.red_escuela.backend.academicstructure.service.OfferingImageRecorder;
import com.red_escuela.backend.shared.UseCase;
import org.springframework.web.multipart.MultipartFile;

@UseCase
public class UploadCourseImageService implements UploadCourseImageUseCase {

    private final OfferingImageRecorder offeringImageRecorder;

    public UploadCourseImageService(OfferingImageRecorder offeringImageRecorder) {
        this.offeringImageRecorder = offeringImageRecorder;
    }

    @Override
    public void uploadCourseImage(Long courseId, MultipartFile file) {
        offeringImageRecorder.replaceCourseImage(courseId, file);
    }
}

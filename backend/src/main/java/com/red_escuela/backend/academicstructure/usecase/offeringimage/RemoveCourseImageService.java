package com.red_escuela.backend.academicstructure.usecase.offeringimage;

import com.red_escuela.backend.academicstructure.service.OfferingImageRecorder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RemoveCourseImageService implements RemoveCourseImageUseCase {

    private final OfferingImageRecorder offeringImageRecorder;

    public RemoveCourseImageService(OfferingImageRecorder offeringImageRecorder) {
        this.offeringImageRecorder = offeringImageRecorder;
    }

    @Override
    public void removeCourseImage(Long courseId) {
        offeringImageRecorder.removeCourseImage(courseId);
    }
}

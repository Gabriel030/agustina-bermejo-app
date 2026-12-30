package com.red_escuela.backend.academicstructure.usecase.offeringimage;

import com.red_escuela.backend.academicstructure.service.OfferingImageRecorder;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class RemoveProgramImageService implements RemoveProgramImageUseCase {

    private final OfferingImageRecorder offeringImageRecorder;

    public RemoveProgramImageService(OfferingImageRecorder offeringImageRecorder) {
        this.offeringImageRecorder = offeringImageRecorder;
    }

    @Override
    public void removeProgramImage(Long programId) {
        offeringImageRecorder.removeProgramImage(programId);
    }
}

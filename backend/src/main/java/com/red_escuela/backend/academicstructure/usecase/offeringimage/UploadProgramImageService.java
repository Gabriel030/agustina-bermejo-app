package com.red_escuela.backend.academicstructure.usecase.offeringimage;

import com.red_escuela.backend.academicstructure.service.OfferingImageRecorder;
import com.red_escuela.backend.shared.UseCase;
import org.springframework.web.multipart.MultipartFile;

@UseCase
public class UploadProgramImageService implements UploadProgramImageUseCase {

    private final OfferingImageRecorder offeringImageRecorder;

    public UploadProgramImageService(OfferingImageRecorder offeringImageRecorder) {
        this.offeringImageRecorder = offeringImageRecorder;
    }

    @Override
    public void uploadProgramImage(Long programId, MultipartFile file) {
        offeringImageRecorder.replaceProgramImage(programId, file);
    }
}

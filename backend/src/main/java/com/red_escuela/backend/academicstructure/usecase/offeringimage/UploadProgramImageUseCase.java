package com.red_escuela.backend.academicstructure.usecase.offeringimage;

import org.springframework.web.multipart.MultipartFile;

public interface UploadProgramImageUseCase {

    void uploadProgramImage(Long programId, MultipartFile file);
}

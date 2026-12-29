package com.red_escuela.backend.academicstructure.usecase.offeringimage;

import com.red_escuela.backend.shared.UseCase;
import com.red_escuela.backend.shared.storage.FileStorageService;
import com.red_escuela.backend.shared.storage.OfferingImagePaths;
import java.util.Optional;

@UseCase
public class ReadOfferingImageService implements ReadOfferingImageUseCase {

    private final FileStorageService fileStorageService;

    public ReadOfferingImageService(FileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    @Override
    public Optional<byte[]> readOfferingImage(String fileName) {
        if (!OfferingImagePaths.isFileName(fileName)) {
            return Optional.empty();
        }
        String path = OfferingImagePaths.DIRECTORY + "/" + fileName;
        return fileStorageService.exists(path) ? Optional.of(fileStorageService.readBytes(path)) : Optional.empty();
    }
}

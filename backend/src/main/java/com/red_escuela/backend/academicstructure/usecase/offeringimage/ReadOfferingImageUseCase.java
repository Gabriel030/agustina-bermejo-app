package com.red_escuela.backend.academicstructure.usecase.offeringimage;

import java.util.Optional;

public interface ReadOfferingImageUseCase {

    Optional<byte[]> readOfferingImage(String fileName);
}

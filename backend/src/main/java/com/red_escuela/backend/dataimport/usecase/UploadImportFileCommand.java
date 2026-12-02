package com.red_escuela.backend.dataimport.usecase;

import com.red_escuela.backend.dataimport.domain.ImportEntityType;
import java.io.InputStream;

public record UploadImportFileCommand(Long batchId, ImportEntityType entityType, String originalName, InputStream content) {
}

package com.red_escuela.backend.dataimport.dto;

import com.red_escuela.backend.dataimport.entity.ImportBatch;
import com.red_escuela.backend.dataimport.entity.ImportBatchStatus;
import com.red_escuela.backend.dataimport.domain.ImportEntityType;
import com.red_escuela.backend.dataimport.entity.ImportFile;
import com.red_escuela.backend.dataimport.entity.ImportRowStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record ImportBatchResponse(
        Long id,
        String name,
        ImportBatchStatus status,
        LocalDateTime createdAt,
        @Schema(nullable = true, requiredMode = Schema.RequiredMode.NOT_REQUIRED) String createdByName,
        LocalDateTime validatedAt,
        LocalDateTime committedAt,
        LocalDateTime sealedAt,
        List<ImportFileResponse> files,
        List<ImportBlockCounters> counters,
        long graduationsPendingReview) {

    public record ImportFileResponse(ImportEntityType entityType, String originalName, int rowCount, long sizeBytes,
            LocalDateTime uploadedAt) {
        public static ImportFileResponse from(ImportFile file) {
            return new ImportFileResponse(file.getEntityType(), file.getOriginalName(), file.getRowCount(),
                    file.getSizeBytes(), file.getUploadedAt());
        }
    }

    public record ImportBlockCounters(ImportEntityType entityType, Map<ImportRowStatus, Long> rowsByStatus) {
    }

    public static ImportBatchResponse from(ImportBatch batch, List<ImportFile> files, List<ImportBlockCounters> counters,
            long graduationsPendingReview, String createdByName) {
        return new ImportBatchResponse(batch.getId(), batch.getName(), batch.getStatus(), batch.getCreatedAt(), createdByName,
                batch.getValidatedAt(), batch.getCommittedAt(), batch.getSealedAt(), files.stream().map(ImportFileResponse::from).toList(),
                counters, graduationsPendingReview);
    }
}

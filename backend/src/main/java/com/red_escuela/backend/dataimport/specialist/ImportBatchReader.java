package com.red_escuela.backend.dataimport.specialist;

import com.red_escuela.backend.dataimport.dto.ImportBatchResponse;
import com.red_escuela.backend.dataimport.dto.ImportBatchResponse.ImportBlockCounters;
import com.red_escuela.backend.dataimport.dto.ImportRowErrorResponse;
import com.red_escuela.backend.dataimport.entity.ImportBatch;
import com.red_escuela.backend.dataimport.domain.ImportEntityType;
import com.red_escuela.backend.dataimport.entity.ImportRow;
import com.red_escuela.backend.dataimport.entity.ImportRowError;
import com.red_escuela.backend.dataimport.entity.ImportRowStatus;
import com.red_escuela.backend.dataimport.exception.ImportBatchNotFoundException;
import com.red_escuela.backend.dataimport.repository.ImportBatchRepository;
import com.red_escuela.backend.dataimport.repository.ImportCreatedEntityRepository;
import com.red_escuela.backend.dataimport.repository.ImportFileRepository;
import com.red_escuela.backend.dataimport.repository.ImportRowRepository;
import com.red_escuela.backend.dataimport.repository.ImportRowStatusCount;
import com.red_escuela.backend.graduation.api.ImportedGraduationReviewQuery;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import com.red_escuela.backend.shared.pagination.PageResponse;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class ImportBatchReader {
    private static final List<ImportRowStatus> WITH_ISSUES = List.of(ImportRowStatus.ERROR, ImportRowStatus.CONFLICT,
            ImportRowStatus.FAILED);

    private final ImportBatchRepository batchRepository;
    private final ImportFileRepository fileRepository;
    private final ImportRowRepository rowRepository;
    private final ImportCreatedEntityRepository createdEntityRepository;
    private final ImportedGraduationReviewQuery graduationReviewQuery;
    private final PersonNameFinder personNames;

    public ImportBatchReader(ImportBatchRepository batchRepository, ImportFileRepository fileRepository,
            ImportRowRepository rowRepository, ImportCreatedEntityRepository createdEntityRepository,
            ImportedGraduationReviewQuery graduationReviewQuery,
            PersonNameFinder personNames) {
        this.personNames = personNames;
        this.createdEntityRepository = createdEntityRepository;
        this.graduationReviewQuery = graduationReviewQuery;
        this.batchRepository = batchRepository;
        this.fileRepository = fileRepository;
        this.rowRepository = rowRepository;
    }

    public ImportBatchResponse get(Long batchId) {
        return describe(findBatch(batchId), Map.of());
    }

    public ImportBatchResponse getWithCreator(Long batchId) {
        ImportBatch batch = findBatch(batchId);
        return describe(batch, creatorNamesOf(List.of(batch)));
    }

    private ImportBatch findBatch(Long batchId) {
        return batchRepository.findById(batchId).orElseThrow(() -> new ImportBatchNotFoundException(batchId));
    }

    public PageResponse<ImportBatchResponse> list(int page, int size) {
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), PageResponse.MAX_SIZE);
        Page<ImportBatch> batches = batchRepository.findAllByOrderByIdDesc(PageRequest.of(boundedPage, boundedSize));
        Map<Long, String> creatorNames = creatorNamesOf(batches.getContent());
        List<ImportBatchResponse> items = batches.getContent().stream().map(batch -> describe(batch, creatorNames)).toList();
        return new PageResponse<>(items, boundedPage, boundedSize, batches.getTotalElements());
    }

    public PageResponse<ImportRowErrorResponse> errors(Long batchId, int page, int size) {
        batchRepository.findById(batchId).orElseThrow(() -> new ImportBatchNotFoundException(batchId));
        int boundedPage = Math.max(page, 0);
        int boundedSize = Math.min(Math.max(size, 1), PageResponse.MAX_SIZE);
        long total = rowRepository.countByBatchIdAndStatusIn(batchId, WITH_ISSUES);
        List<ImportRowErrorResponse> items = new ArrayList<>();
        for (ImportRow row : rowRepository.findByBatchIdAndStatusInOrderByEntityTypeAscRowNumberAsc(batchId,
                WITH_ISSUES, PageRequest.of(boundedPage, boundedSize))) {
            for (ImportRowError error : row.getErrors()) {
                items.add(new ImportRowErrorResponse(row.getEntityType(), row.getRowNumber(), row.getStatus(),
                        error.column(), error.code(), error.message()));
            }
        }
        return new PageResponse<>(items, boundedPage, boundedSize, total);
    }

    private Map<Long, String> creatorNamesOf(List<ImportBatch> batches) {
        List<Long> creatorIds = batches.stream().map(ImportBatch::getCreatedByPersonId).filter(Objects::nonNull).distinct().toList();
        return personNames.findFullNamesByPersonId(creatorIds);
    }

    private ImportBatchResponse describe(ImportBatch batch, Map<Long, String> creatorNames) {
        Map<ImportEntityType, Map<ImportRowStatus, Long>> grouped = new EnumMap<>(ImportEntityType.class);
        for (ImportRowStatusCount count : rowRepository.countByStatus(batch.getId())) {
            grouped.computeIfAbsent(count.entityType(), type -> new EnumMap<>(ImportRowStatus.class))
                    .put(count.status(), count.total());
        }
        List<ImportBlockCounters> counters = grouped.entrySet().stream()
                .map(entry -> new ImportBlockCounters(entry.getKey(), entry.getValue())).toList();
        return ImportBatchResponse.from(batch, fileRepository.findByBatchIdOrderByEntityType(batch.getId()), counters,
                countGraduationsPendingReview(batch.getId(), grouped.containsKey(ImportEntityType.GRADUATIONS)),
                creatorNameOf(batch, creatorNames));
    }

    private String creatorNameOf(ImportBatch batch, Map<Long, String> creatorNames) {
        Long creatorId = batch.getCreatedByPersonId();
        return creatorId == null ? null : creatorNames.get(creatorId);
    }

    private long countGraduationsPendingReview(Long batchId, boolean batchHasGraduations) {
        if (!batchHasGraduations) {
            return 0;
        }
        return graduationReviewQuery.countPendingReview(
                createdEntityRepository.findEntityIdsByBatchIdAndEntityType(batchId, ImportEntityType.GRADUATIONS));
    }
}

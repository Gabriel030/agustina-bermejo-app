package com.red_escuela.backend.dataimport.api;

import com.red_escuela.backend.dataimport.entity.ImportBatchStatus;
import com.red_escuela.backend.dataimport.repository.ImportBatchRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Transactional(readOnly = true)
public class SealedImportBatchCounter {

    private final ImportBatchRepository repository;

    public SealedImportBatchCounter(ImportBatchRepository repository) {
        this.repository = repository;
    }

    public long countSealed() {
        return repository.countByStatus(ImportBatchStatus.SEALED);
    }
}

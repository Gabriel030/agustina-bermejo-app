package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstituteFeatureChangeEntry;
import com.red_escuela.backend.platform.specialist.InstituteFeatureChangeEntryReader;
import com.red_escuela.backend.shared.UseCase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@UseCase
public class ListInstituteFeatureChangesService implements ListInstituteFeatureChangesUseCase {

    private final InstituteFeatureChangeEntryReader entryReader;

    public ListInstituteFeatureChangesService(InstituteFeatureChangeEntryReader entryReader) {
        this.entryReader = entryReader;
    }

    @Override
    public Page<InstituteFeatureChangeEntry> listInstituteFeatureChanges(Long instituteId, Pageable pageable) {
        return entryReader.readHistory(instituteId, pageable);
    }
}

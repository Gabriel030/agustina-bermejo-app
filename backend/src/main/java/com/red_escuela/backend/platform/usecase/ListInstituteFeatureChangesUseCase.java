package com.red_escuela.backend.platform.usecase;

import com.red_escuela.backend.platform.domain.InstituteFeatureChangeEntry;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ListInstituteFeatureChangesUseCase {

    Page<InstituteFeatureChangeEntry> listInstituteFeatureChanges(Long instituteId, Pageable pageable);
}

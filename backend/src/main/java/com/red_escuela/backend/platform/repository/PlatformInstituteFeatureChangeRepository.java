package com.red_escuela.backend.platform.repository;

import com.red_escuela.backend.platform.domain.InstituteFeatureChangeStatus;
import com.red_escuela.backend.platform.entity.PlatformInstituteFeatureChange;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PlatformInstituteFeatureChangeRepository extends JpaRepository<PlatformInstituteFeatureChange, Long> {

    List<PlatformInstituteFeatureChange> findByInstituteIdAndStatusOrderByIdAsc(Long instituteId, InstituteFeatureChangeStatus status);

    List<PlatformInstituteFeatureChange> findByInstituteIdInAndStatusOrderByIdAsc(Collection<Long> instituteIds, InstituteFeatureChangeStatus status);

    Optional<PlatformInstituteFeatureChange> findByInstituteIdAndCodeAndStatus(Long instituteId, String code, InstituteFeatureChangeStatus status);

    Optional<PlatformInstituteFeatureChange> findByIdAndInstituteIdAndStatus(Long id, Long instituteId, InstituteFeatureChangeStatus status);

    Page<PlatformInstituteFeatureChange> findByInstituteId(Long instituteId, Pageable pageable);
}

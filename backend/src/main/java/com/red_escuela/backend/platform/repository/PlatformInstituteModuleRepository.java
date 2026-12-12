package com.red_escuela.backend.platform.repository;

import com.red_escuela.backend.platform.entity.PlatformInstituteModule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface PlatformInstituteModuleRepository extends JpaRepository<PlatformInstituteModule, Long> {

    List<PlatformInstituteModule> findByInstituteId(Long instituteId);

    List<PlatformInstituteModule> findByInstituteIdIn(Collection<Long> instituteIds);
}

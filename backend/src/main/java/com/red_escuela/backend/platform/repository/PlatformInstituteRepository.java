package com.red_escuela.backend.platform.repository;

import com.red_escuela.backend.platform.domain.InstituteEnvironment;
import com.red_escuela.backend.platform.entity.PlatformInstitute;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PlatformInstituteRepository extends JpaRepository<PlatformInstitute, Long> {

    boolean existsByNameIgnoreCaseAndEnvironment(String name, InstituteEnvironment environment);

    List<PlatformInstitute> findByEnvironment(InstituteEnvironment environment, Sort sort);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from PlatformInstitute i where i.id = :id")
    Optional<PlatformInstitute> findByIdForUpdate(@Param("id") Long id);
}

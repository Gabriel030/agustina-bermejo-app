package com.red_escuela.backend.platform.repository;

import com.red_escuela.backend.platform.entity.PlatformInstanceSample;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;

public interface PlatformInstanceSampleRepository extends JpaRepository<PlatformInstanceSample, Long> {

    boolean existsByInstituteIdAndSampledAt(Long instituteId, LocalDateTime sampledAt);
}

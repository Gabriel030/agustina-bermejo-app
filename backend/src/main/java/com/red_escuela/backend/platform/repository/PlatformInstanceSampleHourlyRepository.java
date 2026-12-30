package com.red_escuela.backend.platform.repository;

import com.red_escuela.backend.platform.entity.PlatformInstanceSampleHourly;
import com.red_escuela.backend.platform.entity.PlatformInstanceSampleHourlyId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface PlatformInstanceSampleHourlyRepository extends JpaRepository<PlatformInstanceSampleHourly, PlatformInstanceSampleHourlyId> {

    @Query("select hourly from PlatformInstanceSampleHourly hourly where hourly.instituteId = :instituteId and hourly.hourStart >= :from and hourly.hourStart < :to")
    List<PlatformInstanceSampleHourly> findBetween(
            @Param("instituteId") Long instituteId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);
}

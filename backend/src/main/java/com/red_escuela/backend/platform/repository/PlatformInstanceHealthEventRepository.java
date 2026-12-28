package com.red_escuela.backend.platform.repository;

import com.red_escuela.backend.platform.entity.PlatformInstanceHealthEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PlatformInstanceHealthEventRepository extends JpaRepository<PlatformInstanceHealthEvent, Long> {

    List<PlatformInstanceHealthEvent> findTop10ByInstituteIdOrderByAtDescIdDesc(Long instituteId);

    List<PlatformInstanceHealthEvent> findByInstituteIdAndAtGreaterThanEqualOrderByAtAscIdAsc(Long instituteId, LocalDateTime from);

    Optional<PlatformInstanceHealthEvent> findFirstByInstituteIdAndAtLessThanOrderByAtDescIdDesc(Long instituteId, LocalDateTime before);
}

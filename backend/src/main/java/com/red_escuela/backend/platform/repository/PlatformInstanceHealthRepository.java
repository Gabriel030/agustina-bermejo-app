package com.red_escuela.backend.platform.repository;

import com.red_escuela.backend.platform.entity.PlatformInstanceHealth;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlatformInstanceHealthRepository extends JpaRepository<PlatformInstanceHealth, Long> {
}

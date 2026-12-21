package com.red_escuela.backend.platform.repository;

import com.red_escuela.backend.platform.entity.PlatformInstituteAdmin;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlatformInstituteAdminRepository extends JpaRepository<PlatformInstituteAdmin, PlatformInstituteAdmin.Key> {

    List<PlatformInstituteAdmin> findByInstituteIdOrderByFullNameAsc(Long instituteId);
}

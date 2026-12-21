package com.red_escuela.backend.platform.repository;

import com.red_escuela.backend.platform.domain.AdminCommandStatus;
import com.red_escuela.backend.platform.entity.PlatformInstituteAdminCommand;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlatformInstituteAdminCommandRepository extends JpaRepository<PlatformInstituteAdminCommand, Long> {

    List<PlatformInstituteAdminCommand> findByInstituteIdAndStatusOrderByIdAsc(Long instituteId, AdminCommandStatus status);

    List<PlatformInstituteAdminCommand> findTop20ByInstituteIdOrderByIdDesc(Long instituteId);

    boolean existsByInstituteIdAndEmailIgnoreCaseAndStatusAndType(
            Long instituteId, String email, AdminCommandStatus status, com.red_escuela.backend.platform.domain.AdminCommandType type);
}

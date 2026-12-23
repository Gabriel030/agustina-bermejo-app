package com.red_escuela.backend.platform.repository;

import com.red_escuela.backend.platform.domain.BrandingImageKind;
import com.red_escuela.backend.platform.domain.BrandingCommandStatus;
import com.red_escuela.backend.platform.entity.PlatformInstituteBrandingCommand;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PlatformInstituteBrandingCommandRepository extends JpaRepository<PlatformInstituteBrandingCommand, Long> {

    List<PlatformInstituteBrandingCommand> findByInstituteIdAndStatusOrderByIdAsc(Long instituteId, BrandingCommandStatus status);

    Optional<PlatformInstituteBrandingCommand> findFirstByInstituteIdAndKindOrderByIdDesc(Long instituteId, BrandingImageKind kind);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from PlatformInstituteBrandingCommand c where c.instituteId = :instituteId and c.kind = :kind and c.status = :status")
    int deleteByInstituteIdAndKindAndStatus(
            @Param("instituteId") Long instituteId, @Param("kind") BrandingImageKind kind, @Param("status") BrandingCommandStatus status);
}

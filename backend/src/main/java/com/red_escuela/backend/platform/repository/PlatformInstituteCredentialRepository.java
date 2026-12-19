package com.red_escuela.backend.platform.repository;

import com.red_escuela.backend.platform.entity.PlatformInstituteCredential;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PlatformInstituteCredentialRepository extends JpaRepository<PlatformInstituteCredential, Long> {

    Optional<PlatformInstituteCredential> findByTokenHashAndRevokedAtIsNull(String tokenHash);

    List<PlatformInstituteCredential> findByInstituteIdAndRevokedAtIsNull(Long instituteId);
}

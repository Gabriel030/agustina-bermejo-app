package com.red_escuela.backend.identity.repository;

import com.red_escuela.backend.identity.entity.InstitutionBranding;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InstitutionBrandingRepository extends JpaRepository<InstitutionBranding, String> {
}

package com.red_escuela.backend.academicstructure.repository;

import com.red_escuela.backend.academicstructure.entity.AcademicResolution;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AcademicResolutionRepository extends JpaRepository<AcademicResolution, Long> {

    List<AcademicResolution> findAllByOrderByEffectiveFromDescIdDesc();

    Optional<AcademicResolution> findByIssuerAndNumber(String issuer, String number);
}

package com.red_escuela.backend.graduation.certificate.intermediatetitle.repository;

import com.red_escuela.backend.graduation.certificate.intermediatetitle.entity.IntermediateTitlePartialTranscript;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface IntermediateTitlePartialTranscriptRepository extends JpaRepository<IntermediateTitlePartialTranscript, Long> {

    boolean existsByCode(String code);

    Optional<IntermediateTitlePartialTranscript> findByCertificateId(Long certificateId);
}

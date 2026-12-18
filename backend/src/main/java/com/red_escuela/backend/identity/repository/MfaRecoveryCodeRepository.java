package com.red_escuela.backend.identity.repository;

import com.red_escuela.backend.identity.entity.MfaRecoveryCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface MfaRecoveryCodeRepository extends JpaRepository<MfaRecoveryCode, Long> {

    Optional<MfaRecoveryCode> findFirstByPersonIdAndCodeHashAndUsedAtIsNull(Long personId, String codeHash);

    void deleteByPersonId(Long personId);

    long countByPersonIdAndUsedAtIsNull(Long personId);

    long countByPersonId(Long personId);
}

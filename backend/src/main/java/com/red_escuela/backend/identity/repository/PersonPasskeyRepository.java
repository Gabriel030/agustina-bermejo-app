package com.red_escuela.backend.identity.repository;

import com.red_escuela.backend.identity.entity.PersonPasskey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PersonPasskeyRepository extends JpaRepository<PersonPasskey, Long> {

    List<PersonPasskey> findByPersonIdAndRpIdAndRevokedAtIsNull(Long personId, String rpId);

    Optional<PersonPasskey> findByCredentialIdAndRpIdAndRevokedAtIsNull(byte[] credentialId, String rpId);
}

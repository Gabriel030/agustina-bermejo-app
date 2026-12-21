package com.red_escuela.backend.identity.repository;

import com.red_escuela.backend.identity.entity.PersonPasskey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PersonPasskeyRepository extends JpaRepository<PersonPasskey, Long> {

    List<PersonPasskey> findByPersonIdAndRpIdAndRevokedAtIsNull(Long personId, String rpId);

    List<PersonPasskey> findByPersonIdAndRevokedAtIsNull(Long personId);

    long countByPersonIdAndRpIdAndRevokedAtIsNull(Long personId, String rpId);

    boolean existsByCredentialId(byte[] credentialId);

    Optional<PersonPasskey> findByIdAndPersonId(Long id, Long personId);

    @Query("select count(p) > 0 from PersonPasskey p where p.personId = :personId and lower(p.deviceName) = lower(:deviceName) "
            + "and p.revokedAt is null and (:excludedId is null or p.id <> :excludedId)")
    boolean existsActiveWithName(@Param("personId") Long personId, @Param("deviceName") String deviceName,
                                 @Param("excludedId") Long excludedId);

    Optional<PersonPasskey> findByCredentialIdAndRpIdAndRevokedAtIsNull(byte[] credentialId, String rpId);
}

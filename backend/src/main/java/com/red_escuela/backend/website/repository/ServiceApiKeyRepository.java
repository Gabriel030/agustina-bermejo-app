package com.red_escuela.backend.website.repository;

import com.red_escuela.backend.website.domain.ServiceKeyScope;
import com.red_escuela.backend.website.entity.ServiceApiKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ServiceApiKeyRepository extends JpaRepository<ServiceApiKey, Long> {

    Optional<ServiceApiKey> findByKeyId(String keyId);

    List<ServiceApiKey> findAllByOrderByCreatedAtDescIdDesc();

    long countByScopeAndRevokedAtIsNullAndExpiresAtAfter(ServiceKeyScope scope, LocalDateTime moment);

    @Query(value = "select 1 from pg_advisory_xact_lock(hashtext('service_api_key:' || :scope))", nativeQuery = true)
    int lockIssuanceOfScope(@Param("scope") String scope);

    @Modifying
    @Query("update ServiceApiKey k set k.lastUsedAt = :now where k.id = :id and (k.lastUsedAt is null or k.lastUsedAt <= :staleBefore)")
    int markUsed(@Param("id") Long id, @Param("now") LocalDateTime now, @Param("staleBefore") LocalDateTime staleBefore);
}

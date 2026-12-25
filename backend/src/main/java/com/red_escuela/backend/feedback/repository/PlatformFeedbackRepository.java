package com.red_escuela.backend.feedback.repository;

import com.red_escuela.backend.feedback.domain.PlatformFeedbackInstituteFacet;
import com.red_escuela.backend.feedback.domain.PlatformFeedbackScreenFacet;
import com.red_escuela.backend.feedback.entity.PlatformFeedback;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PlatformFeedbackRepository extends JpaRepository<PlatformFeedback, UUID>, JpaSpecificationExecutor<PlatformFeedback> {

    Optional<PlatformFeedback> findByInstituteIdAndExternalId(Long instituteId, UUID externalId);

    boolean existsByInstituteIdAndExternalId(Long instituteId, UUID externalId);

    long countByInstituteIdAndReceivedAtGreaterThanEqual(Long instituteId, Instant receivedAtFrom);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select f from PlatformFeedback f where f.id = :id")
    Optional<PlatformFeedback> findByIdForUpdate(@Param("id") UUID id);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update PlatformFeedback f set f.status = com.red_escuela.backend.feedback.domain.PlatformFeedbackStatus.SEEN, f.statusChangedAt = :changedAt "
            + "where f.id = :id and f.status = com.red_escuela.backend.feedback.domain.PlatformFeedbackStatus.NEW and f.statusChangedAt is null")
    int markSeenWhenNew(@Param("id") UUID id, @Param("changedAt") Instant changedAt);

    @Query("select distinct new com.red_escuela.backend.feedback.domain.PlatformFeedbackScreenFacet(f.screenPattern, coalesce(f.screenName, f.screenPattern)) "
            + "from PlatformFeedback f where f.screenPattern is not null")
    List<PlatformFeedbackScreenFacet> findScreenFacets();

    @Query("select distinct f.instituteId from PlatformFeedback f")
    List<Long> findDistinctInstituteIds();

    @Query("select distinct f.activeRole from PlatformFeedback f order by f.activeRole")
    List<String> findDistinctActiveRoles();

    @Query("select f.id from PlatformFeedback f where "
            + "(f.status = com.red_escuela.backend.feedback.domain.PlatformFeedbackStatus.RESOLVED and f.statusChangedAt <= :cutoff) or "
            + "(f.status <> com.red_escuela.backend.feedback.domain.PlatformFeedbackStatus.RESOLVED and f.receivedAt <= :cutoff) "
            + "order by f.receivedAt")
    List<UUID> findIdsToPurgeUpTo(@Param("cutoff") Instant cutoff, Pageable pageable);
}

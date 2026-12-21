package com.red_escuela.backend.identity.repository;

import com.red_escuela.backend.identity.entity.PasskeyChallenge;
import com.red_escuela.backend.identity.entity.PasskeyChallengePurpose;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface PasskeyChallengeRepository extends JpaRepository<PasskeyChallenge, Long> {

    Optional<PasskeyChallenge> findByTokenHash(String tokenHash);

    @Modifying
    @Query("update PasskeyChallenge c set c.consumedAt = :now where c.tokenHash = :tokenHash and c.purpose = :purpose "
            + "and c.consumedAt is null and c.expiresAt > :now")
    int markAsConsumed(@Param("tokenHash") String tokenHash, @Param("purpose") PasskeyChallengePurpose purpose,
                       @Param("now") LocalDateTime now);
}

package com.red_escuela.backend.platform.repository;

import com.red_escuela.backend.platform.entity.PlatformOutboundMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PlatformOutboundMessageRepository extends JpaRepository<PlatformOutboundMessage, Long> {

    String NOT_REJECTED = "(m.lastError is null or m.lastError not like 'REJECTED:%')";

    Optional<PlatformOutboundMessage> findByMessageId(UUID messageId);

    List<PlatformOutboundMessage> findByMessageIdIn(Collection<UUID> messageIds);

    @Query("select m from PlatformOutboundMessage m where m.sentAt is null and m.nextAttemptAt <= :now and " + NOT_REJECTED + " order by m.nextAttemptAt, m.id")
    List<PlatformOutboundMessage> findDispatchable(@Param("now") LocalDateTime now, Pageable limit);

    @Query("select count(m) from PlatformOutboundMessage m where m.sentAt is null and " + NOT_REJECTED)
    long countPending();

    @Query("select min(m.createdAt) from PlatformOutboundMessage m where m.sentAt is null and " + NOT_REJECTED)
    Optional<LocalDateTime> findOldestPendingCreatedAt();
}

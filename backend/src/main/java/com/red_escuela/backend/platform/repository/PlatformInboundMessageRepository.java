package com.red_escuela.backend.platform.repository;

import com.red_escuela.backend.platform.entity.PlatformInboundMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.UUID;

public interface PlatformInboundMessageRepository extends JpaRepository<PlatformInboundMessage, Long> {

    @Modifying
    @Query(value = """
            insert into platform_inbound_message (institute_id, message_id, type, schema_version, created_at, received_at, status, payload)
            values (:instituteId, :messageId, :type, :schemaVersion, :createdAt, :receivedAt, :status, cast(:payload as jsonb))
            on conflict (institute_id, message_id) do nothing
            """, nativeQuery = true)
    int insertIfAbsent(
            @Param("instituteId") Long instituteId,
            @Param("messageId") UUID messageId,
            @Param("type") String type,
            @Param("schemaVersion") int schemaVersion,
            @Param("createdAt") LocalDateTime createdAt,
            @Param("receivedAt") LocalDateTime receivedAt,
            @Param("status") String status,
            @Param("payload") String payload);
}

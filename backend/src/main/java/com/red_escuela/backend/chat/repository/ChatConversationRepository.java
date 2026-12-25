package com.red_escuela.backend.chat.repository;

import com.red_escuela.backend.chat.entity.ChatConversation;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ChatConversationRepository extends JpaRepository<ChatConversation, Long> {

    @Query(value = "select count(*) from (select pg_advisory_xact_lock(hashtext(:pairKey))) as acquired", nativeQuery = true)
    long lockPairKey(@Param("pairKey") String pairKey);

    Optional<ChatConversation> findByDirectPairKey(String directPairKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from ChatConversation c where c.id = :id")
    Optional<ChatConversation> findByIdForUpdate(@Param("id") Long id);

    @Query(value = "select c from ChatConversation c join ChatConversationParticipant p on p.conversationId = c.id "
            + "where p.personId = :personId order by c.lastActivityAt desc, c.id desc",
            countQuery = "select count(c) from ChatConversation c join ChatConversationParticipant p on p.conversationId = c.id "
                    + "where p.personId = :personId")
    Page<ChatConversation> findPageByParticipant(@Param("personId") Long personId, Pageable pageable);
}

package com.red_escuela.backend.chat.repository;

import com.red_escuela.backend.chat.entity.ChatMessage;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {

    Optional<ChatMessage> findByConversationIdAndSenderPersonIdAndClientKey(Long conversationId, Long senderPersonId, String clientKey);

    List<ChatMessage> findByConversationIdAndNumberGreaterThanOrderByNumberAsc(Long conversationId, long number, Pageable pageable);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update ChatMessage m set m.readAt = :readAt where m.conversationId = :conversationId and m.number <= :upToNumber "
            + "and m.senderPersonId <> :readerPersonId and m.readAt is null")
    int markAsReadUpTo(@Param("conversationId") Long conversationId, @Param("upToNumber") long upToNumber,
                       @Param("readerPersonId") Long readerPersonId, @Param("readAt") Instant readAt);

    @Query("select max(m.number) from ChatMessage m where m.conversationId = :conversationId and m.senderPersonId = :senderPersonId "
            + "and m.readAt is not null")
    Optional<Long> findHighestReadNumberSentBy(@Param("conversationId") Long conversationId, @Param("senderPersonId") Long senderPersonId);

    @Query("select count(m) from ChatMessage m where m.conversationId = :conversationId and m.senderPersonId <> :personId and m.readAt is null")
    long countUnreadInConversation(@Param("conversationId") Long conversationId, @Param("personId") Long personId);

    @Query("select count(m) from ChatMessage m join ChatConversationParticipant p on p.conversationId = m.conversationId "
            + "where p.personId = :personId and m.senderPersonId <> :personId and m.readAt is null")
    long countUnreadFor(@Param("personId") Long personId);

    @Query("select m.conversationId as conversationId, count(m) as unreadCount from ChatMessage m "
            + "where m.conversationId in :conversationIds and m.senderPersonId <> :personId and m.readAt is null group by m.conversationId")
    List<UnreadCountRow> countUnreadByConversation(@Param("conversationIds") Collection<Long> conversationIds, @Param("personId") Long personId);

    @Query("select m from ChatMessage m join ChatConversation c on c.id = m.conversationId "
            + "where m.conversationId in :conversationIds and m.number = c.lastMessageNumber")
    List<ChatMessage> findLastMessagesOf(@Param("conversationIds") Collection<Long> conversationIds);
}

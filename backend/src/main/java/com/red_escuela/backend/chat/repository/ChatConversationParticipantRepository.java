package com.red_escuela.backend.chat.repository;

import com.red_escuela.backend.chat.entity.ChatConversationParticipant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface ChatConversationParticipantRepository extends JpaRepository<ChatConversationParticipant, Long> {

    boolean existsByConversationIdAndPersonId(Long conversationId, Long personId);

    List<ChatConversationParticipant> findByConversationIdIn(Collection<Long> conversationIds);
}

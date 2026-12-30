package com.red_escuela.backend.chat.specialist;

import com.red_escuela.backend.chat.exception.ChatConversationNotFoundException;
import com.red_escuela.backend.chat.repository.ChatConversationParticipantRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ConversationParticipationChecker {

    private final ChatConversationParticipantRepository participantRepository;

    public ConversationParticipationChecker(ChatConversationParticipantRepository participantRepository) {
        this.participantRepository = participantRepository;
    }

    @Transactional(readOnly = true)
    public void requireParticipant(Long conversationId, Long personId) {
        if (!participantRepository.existsByConversationIdAndPersonId(conversationId, personId)) {
            throw new ChatConversationNotFoundException(conversationId);
        }
    }
}

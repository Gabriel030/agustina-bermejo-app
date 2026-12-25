package com.red_escuela.backend.chat.service;

import com.red_escuela.backend.chat.repository.ChatMessageRepository;
import com.red_escuela.backend.chat.specialist.ConversationParticipationChecker;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Service
public class MarkMessagesAsReadTransaction {

    private final ChatMessageRepository messageRepository;
    private final ConversationParticipationChecker participationChecker;
    private final Clock clock;

    public MarkMessagesAsReadTransaction(ChatMessageRepository messageRepository, ConversationParticipationChecker participationChecker,
                                         Clock clock) {
        this.messageRepository = messageRepository;
        this.participationChecker = participationChecker;
        this.clock = clock;
    }

    @Transactional
    public long markMessagesAsRead(Long conversationId, Long readerPersonId, long upToNumber) {
        participationChecker.requireParticipant(conversationId, readerPersonId);
        messageRepository.markAsReadUpTo(conversationId, upToNumber, readerPersonId, clock.instant());
        return messageRepository.countUnreadInConversation(conversationId, readerPersonId);
    }
}

package com.red_escuela.backend.chat.service;

import com.red_escuela.backend.chat.domain.ChatMessageView;
import com.red_escuela.backend.chat.domain.SentMessage;
import com.red_escuela.backend.chat.entity.ChatConversation;
import com.red_escuela.backend.chat.entity.ChatMessage;
import com.red_escuela.backend.chat.exception.ChatConversationNotFoundException;
import com.red_escuela.backend.chat.repository.ChatConversationRepository;
import com.red_escuela.backend.chat.repository.ChatMessageRepository;
import com.red_escuela.backend.chat.specialist.ConversationParticipationChecker;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

@Service
public class SendMessageTransaction {

    private final ChatConversationRepository conversationRepository;
    private final ChatMessageRepository messageRepository;
    private final ConversationParticipationChecker participationChecker;
    private final Clock clock;

    public SendMessageTransaction(ChatConversationRepository conversationRepository, ChatMessageRepository messageRepository,
                                  ConversationParticipationChecker participationChecker, Clock clock) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.participationChecker = participationChecker;
        this.clock = clock;
    }

    @Transactional
    public SentMessage sendMessage(Long conversationId, Long senderPersonId, String clientKey, String body) {
        ChatConversation conversation = conversationRepository.findByIdForUpdate(conversationId)
                .orElseThrow(() -> new ChatConversationNotFoundException(conversationId));
        participationChecker.requireParticipant(conversationId, senderPersonId);
        Optional<ChatMessage> alreadyReceived = messageRepository
                .findByConversationIdAndSenderPersonIdAndClientKey(conversationId, senderPersonId, clientKey);
        if (alreadyReceived.isPresent()) {
            return SentMessage.existing(ChatMessageView.from(alreadyReceived.get()));
        }
        Instant sentAt = clock.instant();
        long number = conversation.assignNextMessageNumber(sentAt);
        ChatMessage message = messageRepository.save(ChatMessage.builder()
                .conversationId(conversationId)
                .number(number)
                .senderPersonId(senderPersonId)
                .clientKey(clientKey)
                .body(body)
                .sentAt(sentAt)
                .build());
        return SentMessage.created(ChatMessageView.from(message));
    }
}

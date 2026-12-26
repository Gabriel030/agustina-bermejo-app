package com.red_escuela.backend.chat.specialist;

import com.red_escuela.backend.chat.domain.ChatMessageView;
import com.red_escuela.backend.chat.domain.ConversationMessages;
import com.red_escuela.backend.chat.entity.ChatConversation;
import com.red_escuela.backend.chat.exception.ChatConversationNotFoundException;
import com.red_escuela.backend.chat.policy.ChatPollingPolicy;
import com.red_escuela.backend.chat.repository.ChatConversationRepository;
import com.red_escuela.backend.chat.repository.ChatMessageRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class ConversationMessageReader {

    private final ChatConversationRepository conversationRepository;
    private final ChatMessageRepository messageRepository;

    public ConversationMessageReader(ChatConversationRepository conversationRepository, ChatMessageRepository messageRepository) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
    }

    @Transactional(readOnly = true)
    public ConversationMessages readMessagesAfter(Long conversationId, Long viewerPersonId, long afterNumber, int limit) {
        ChatConversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ChatConversationNotFoundException(conversationId));
        int boundedLimit = ChatPollingPolicy.boundedMessageLimit(limit);
        List<ChatMessageView> messages = messageRepository
                .findByConversationIdAndNumberGreaterThanOrderByNumberAsc(conversationId, Math.max(afterNumber, 0), PageRequest.of(0, boundedLimit))
                .stream()
                .map(ChatMessageView::from)
                .toList();
        long readByPeerUpToNumber = messageRepository.findHighestReadNumberSentBy(conversationId, viewerPersonId).orElse(0L);
        return new ConversationMessages(messages, conversation.getLastMessageNumber(), readByPeerUpToNumber);
    }
}

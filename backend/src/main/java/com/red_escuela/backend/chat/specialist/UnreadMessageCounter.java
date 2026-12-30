package com.red_escuela.backend.chat.specialist;

import com.red_escuela.backend.chat.repository.ChatMessageRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class UnreadMessageCounter {

    private final ChatMessageRepository messageRepository;

    public UnreadMessageCounter(ChatMessageRepository messageRepository) {
        this.messageRepository = messageRepository;
    }

    @Transactional(readOnly = true)
    public long countUnreadMessagesOf(Long personId) {
        return messageRepository.countUnreadFor(personId);
    }
}

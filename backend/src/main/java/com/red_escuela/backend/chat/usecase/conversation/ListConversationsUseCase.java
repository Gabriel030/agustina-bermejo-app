package com.red_escuela.backend.chat.usecase.conversation;

import com.red_escuela.backend.chat.domain.ConversationSummary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface ListConversationsUseCase {

    Page<ConversationSummary> listConversations(Pageable pageable);
}

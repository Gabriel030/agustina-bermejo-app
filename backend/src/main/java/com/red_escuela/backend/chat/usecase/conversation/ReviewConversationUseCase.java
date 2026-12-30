package com.red_escuela.backend.chat.usecase.conversation;

import com.red_escuela.backend.chat.domain.ConversationMessages;

public interface ReviewConversationUseCase {

    ConversationMessages reviewConversation(ReviewConversationCommand command);
}

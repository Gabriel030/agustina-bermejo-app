package com.red_escuela.backend.chat.usecase.message;

import com.red_escuela.backend.chat.domain.ConversationMessages;

public interface ListMessagesUseCase {

    ConversationMessages listMessages(ListMessagesCommand command);
}

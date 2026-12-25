package com.red_escuela.backend.chat.usecase.conversation;

import com.red_escuela.backend.chat.domain.StartedConversationSummary;
import com.red_escuela.backend.chat.dto.StartConversationRequest;

public interface StartConversationUseCase {

    StartedConversationSummary startConversation(StartConversationRequest request);
}

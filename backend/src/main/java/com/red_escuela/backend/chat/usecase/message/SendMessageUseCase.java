package com.red_escuela.backend.chat.usecase.message;

import com.red_escuela.backend.chat.domain.SentMessage;

public interface SendMessageUseCase {

    SentMessage sendMessage(SendMessageCommand command);
}

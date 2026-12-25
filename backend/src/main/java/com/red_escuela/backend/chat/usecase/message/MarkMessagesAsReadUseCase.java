package com.red_escuela.backend.chat.usecase.message;

public interface MarkMessagesAsReadUseCase {

    long markMessagesAsRead(MarkMessagesAsReadCommand command);
}

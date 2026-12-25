package com.red_escuela.backend.chat.usecase.message;

import com.red_escuela.backend.chat.service.MarkMessagesAsReadTransaction;
import com.red_escuela.backend.chat.specialist.ChatActorResolver;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class MarkMessagesAsReadService implements MarkMessagesAsReadUseCase {

    private final ChatActorResolver chatActorResolver;
    private final MarkMessagesAsReadTransaction markMessagesAsReadTransaction;

    public MarkMessagesAsReadService(ChatActorResolver chatActorResolver, MarkMessagesAsReadTransaction markMessagesAsReadTransaction) {
        this.chatActorResolver = chatActorResolver;
        this.markMessagesAsReadTransaction = markMessagesAsReadTransaction;
    }

    @Override
    public long markMessagesAsRead(MarkMessagesAsReadCommand command) {
        return markMessagesAsReadTransaction.markMessagesAsRead(command.conversationId(), chatActorResolver.currentPersonId(), command.upToNumber());
    }
}

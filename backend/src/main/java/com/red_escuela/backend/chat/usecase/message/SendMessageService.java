package com.red_escuela.backend.chat.usecase.message;

import com.red_escuela.backend.chat.domain.SentMessage;
import com.red_escuela.backend.chat.dto.SendChatMessageRequest;
import com.red_escuela.backend.chat.service.SendMessageTransaction;
import com.red_escuela.backend.chat.specialist.ChatActorResolver;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class SendMessageService implements SendMessageUseCase {

    private final ChatActorResolver chatActorResolver;
    private final SendMessageTransaction sendMessageTransaction;

    public SendMessageService(ChatActorResolver chatActorResolver, SendMessageTransaction sendMessageTransaction) {
        this.chatActorResolver = chatActorResolver;
        this.sendMessageTransaction = sendMessageTransaction;
    }

    @Override
    public SentMessage sendMessage(SendMessageCommand command) {
        SendChatMessageRequest request = command.request();
        return sendMessageTransaction.sendMessage(command.conversationId(), chatActorResolver.currentPersonId(), request.clientKey(), request.body());
    }
}

package com.red_escuela.backend.chat.usecase.message;

import com.red_escuela.backend.chat.domain.ConversationMessages;
import com.red_escuela.backend.chat.specialist.ChatActorResolver;
import com.red_escuela.backend.chat.specialist.ConversationMessageReader;
import com.red_escuela.backend.chat.specialist.ConversationParticipationChecker;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class ListMessagesService implements ListMessagesUseCase {

    private final ChatActorResolver chatActorResolver;
    private final ConversationParticipationChecker participationChecker;
    private final ConversationMessageReader messageReader;

    public ListMessagesService(ChatActorResolver chatActorResolver, ConversationParticipationChecker participationChecker,
                               ConversationMessageReader messageReader) {
        this.chatActorResolver = chatActorResolver;
        this.participationChecker = participationChecker;
        this.messageReader = messageReader;
    }

    @Override
    public ConversationMessages listMessages(ListMessagesCommand command) {
        Long viewerPersonId = chatActorResolver.currentPersonId();
        participationChecker.requireParticipant(command.conversationId(), viewerPersonId);
        return messageReader.readMessagesAfter(command.conversationId(), viewerPersonId, command.afterNumber(), command.limit());
    }
}

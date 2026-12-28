package com.red_escuela.backend.chat.usecase.conversation;

import com.red_escuela.backend.chat.domain.ConversationSummary;
import com.red_escuela.backend.chat.domain.StartedConversation;
import com.red_escuela.backend.chat.domain.StartedConversationSummary;
import com.red_escuela.backend.chat.dto.StartConversationRequest;
import com.red_escuela.backend.chat.service.StartConversationTransaction;
import com.red_escuela.backend.chat.specialist.ChatActorResolver;
import com.red_escuela.backend.chat.specialist.ConversationSummaryReader;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class StartConversationService implements StartConversationUseCase {

    private final ChatActorResolver chatActorResolver;
    private final StartConversationTransaction startConversationTransaction;
    private final ConversationSummaryReader conversationSummaryReader;

    public StartConversationService(ChatActorResolver chatActorResolver, StartConversationTransaction startConversationTransaction,
                                    ConversationSummaryReader conversationSummaryReader) {
        this.chatActorResolver = chatActorResolver;
        this.startConversationTransaction = startConversationTransaction;
        this.conversationSummaryReader = conversationSummaryReader;
    }

    @Override
    public StartedConversationSummary startConversation(StartConversationRequest request) {
        Long initiatorPersonId = chatActorResolver.currentPersonId();
        StartedConversation started = startConversationTransaction.startConversation(initiatorPersonId, request.participantPersonId());
        ConversationSummary summary = conversationSummaryReader.findOneOf(started.conversationId(), initiatorPersonId);
        return new StartedConversationSummary(summary, started.created());
    }
}

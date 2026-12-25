package com.red_escuela.backend.chat.usecase.conversation;

import com.red_escuela.backend.chat.domain.ConversationSummary;
import com.red_escuela.backend.chat.specialist.ChatActorResolver;
import com.red_escuela.backend.chat.specialist.ConversationSummaryReader;
import com.red_escuela.backend.shared.UseCase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@UseCase
public class ListConversationsService implements ListConversationsUseCase {

    private final ChatActorResolver chatActorResolver;
    private final ConversationSummaryReader conversationSummaryReader;

    public ListConversationsService(ChatActorResolver chatActorResolver, ConversationSummaryReader conversationSummaryReader) {
        this.chatActorResolver = chatActorResolver;
        this.conversationSummaryReader = conversationSummaryReader;
    }

    @Override
    public Page<ConversationSummary> listConversations(Pageable pageable) {
        return conversationSummaryReader.findPageOf(chatActorResolver.currentPersonId(), pageable);
    }
}

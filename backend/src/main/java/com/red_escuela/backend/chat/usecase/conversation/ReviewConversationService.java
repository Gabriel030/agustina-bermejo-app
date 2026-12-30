package com.red_escuela.backend.chat.usecase.conversation;

import com.red_escuela.backend.chat.domain.ConversationMessages;
import com.red_escuela.backend.chat.dto.ReviewConversationRequest;
import com.red_escuela.backend.chat.policy.ChatPollingPolicy;
import com.red_escuela.backend.chat.policy.ChatReviewPolicy;
import com.red_escuela.backend.chat.service.ReviewConversationTransaction;
import com.red_escuela.backend.chat.specialist.ChatActorResolver;
import com.red_escuela.backend.shared.UseCase;

import java.util.Optional;

@UseCase
public class ReviewConversationService implements ReviewConversationUseCase {

    private final ChatActorResolver chatActorResolver;
    private final ReviewConversationTransaction reviewConversationTransaction;

    public ReviewConversationService(ChatActorResolver chatActorResolver, ReviewConversationTransaction reviewConversationTransaction) {
        this.chatActorResolver = chatActorResolver;
        this.reviewConversationTransaction = reviewConversationTransaction;
    }

    @Override
    public ConversationMessages reviewConversation(ReviewConversationCommand command) {
        ReviewConversationRequest request = command.request();
        String reason = ChatReviewPolicy.requireValidReason(request.reason());
        long afterNumber = Optional.ofNullable(request.afterNumber()).orElse(0L);
        int limit = Optional.ofNullable(request.limit()).orElse(ChatPollingPolicy.DEFAULT_MESSAGE_LIMIT);
        return reviewConversationTransaction.reviewConversation(command.conversationId(), chatActorResolver.currentPersonId(), reason, afterNumber, limit);
    }
}

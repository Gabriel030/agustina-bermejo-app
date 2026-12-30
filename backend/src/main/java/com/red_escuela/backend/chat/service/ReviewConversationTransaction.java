package com.red_escuela.backend.chat.service;

import com.red_escuela.backend.chat.domain.ConversationMessages;
import com.red_escuela.backend.chat.entity.ChatConversationReview;
import com.red_escuela.backend.chat.exception.ChatConversationNotFoundException;
import com.red_escuela.backend.chat.repository.ChatConversationRepository;
import com.red_escuela.backend.chat.repository.ChatConversationReviewRepository;
import com.red_escuela.backend.chat.specialist.ConversationMessageReader;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;

@Service
public class ReviewConversationTransaction {

    private final ChatConversationRepository conversationRepository;
    private final ChatConversationReviewRepository reviewRepository;
    private final ConversationMessageReader messageReader;
    private final Clock clock;

    public ReviewConversationTransaction(ChatConversationRepository conversationRepository,
                                         ChatConversationReviewRepository reviewRepository,
                                         ConversationMessageReader messageReader, Clock clock) {
        this.conversationRepository = conversationRepository;
        this.reviewRepository = reviewRepository;
        this.messageReader = messageReader;
        this.clock = clock;
    }

    @Transactional
    public ConversationMessages reviewConversation(Long conversationId, Long reviewerPersonId, String reason, long afterNumber, int limit) {
        if (!conversationRepository.existsById(conversationId)) {
            throw new ChatConversationNotFoundException(conversationId);
        }
        reviewRepository.save(ChatConversationReview.builder()
                .conversationId(conversationId)
                .reviewerPersonId(reviewerPersonId)
                .reason(reason.strip())
                .reviewedAt(clock.instant())
                .build());
        return messageReader.readMessagesAfter(conversationId, reviewerPersonId, afterNumber, limit);
    }
}

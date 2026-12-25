package com.red_escuela.backend.chat.service;

import com.red_escuela.backend.chat.domain.ChatDirectPairKey;
import com.red_escuela.backend.chat.domain.StartedConversation;
import com.red_escuela.backend.chat.entity.ChatConversation;
import com.red_escuela.backend.chat.entity.ChatConversationParticipant;
import com.red_escuela.backend.chat.policy.ChatReachPolicy;
import com.red_escuela.backend.chat.repository.ChatConversationParticipantRepository;
import com.red_escuela.backend.chat.repository.ChatConversationRepository;
import com.red_escuela.backend.chat.specialist.ChatReachFactsFinder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class StartConversationTransaction {

    private final ChatConversationRepository conversationRepository;
    private final ChatConversationParticipantRepository participantRepository;
    private final ChatReachFactsFinder reachFactsFinder;
    private final Clock clock;

    public StartConversationTransaction(ChatConversationRepository conversationRepository,
                                        ChatConversationParticipantRepository participantRepository,
                                        ChatReachFactsFinder reachFactsFinder, Clock clock) {
        this.conversationRepository = conversationRepository;
        this.participantRepository = participantRepository;
        this.reachFactsFinder = reachFactsFinder;
        this.clock = clock;
    }

    @Transactional
    public StartedConversation startConversation(Long initiatorPersonId, Long targetPersonId) {
        String pairKey = ChatDirectPairKey.of(initiatorPersonId, targetPersonId);
        conversationRepository.lockPairKey(pairKey);
        Optional<ChatConversation> existing = conversationRepository.findByDirectPairKey(pairKey);
        if (existing.isPresent()) {
            return new StartedConversation(existing.get().getId(), false);
        }
        ChatReachPolicy.requireCanStartConversation(reachFactsFinder.findFacts(initiatorPersonId, targetPersonId));
        Instant now = clock.instant();
        ChatConversation conversation = conversationRepository.save(ChatConversation.builder()
                .directPairKey(pairKey)
                .lastActivityAt(now)
                .createdByPersonId(initiatorPersonId)
                .createdAt(now)
                .build());
        participantRepository.saveAll(List.of(participantOf(conversation, initiatorPersonId, now), participantOf(conversation, targetPersonId, now)));
        return new StartedConversation(conversation.getId(), true);
    }

    private static ChatConversationParticipant participantOf(ChatConversation conversation, Long personId, Instant joinedAt) {
        return ChatConversationParticipant.builder().conversationId(conversation.getId()).personId(personId).joinedAt(joinedAt).build();
    }
}

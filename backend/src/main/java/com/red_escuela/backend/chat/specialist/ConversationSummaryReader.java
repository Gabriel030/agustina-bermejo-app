package com.red_escuela.backend.chat.specialist;

import com.red_escuela.backend.chat.domain.ChatMessageView;
import com.red_escuela.backend.chat.domain.ConversationSummary;
import com.red_escuela.backend.chat.entity.ChatConversation;
import com.red_escuela.backend.chat.entity.ChatConversationParticipant;
import com.red_escuela.backend.chat.entity.ChatMessage;
import com.red_escuela.backend.chat.exception.ChatConversationNotFoundException;
import com.red_escuela.backend.chat.policy.ChatPollingPolicy;
import com.red_escuela.backend.chat.repository.ChatConversationParticipantRepository;
import com.red_escuela.backend.chat.repository.ChatConversationRepository;
import com.red_escuela.backend.chat.repository.ChatMessageRepository;
import com.red_escuela.backend.chat.repository.UnreadCountRow;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class ConversationSummaryReader {

    private final ChatConversationRepository conversationRepository;
    private final ChatConversationParticipantRepository participantRepository;
    private final ChatMessageRepository messageRepository;
    private final PersonNameFinder personNameFinder;

    public ConversationSummaryReader(ChatConversationRepository conversationRepository,
                                     ChatConversationParticipantRepository participantRepository,
                                     ChatMessageRepository messageRepository, PersonNameFinder personNameFinder) {
        this.conversationRepository = conversationRepository;
        this.participantRepository = participantRepository;
        this.messageRepository = messageRepository;
        this.personNameFinder = personNameFinder;
    }

    @Transactional(readOnly = true)
    public Page<ConversationSummary> findPageOf(Long personId, Pageable pageable) {
        int pageSize = ChatPollingPolicy.boundedConversationPageSize(pageable.getPageSize());
        Page<ChatConversation> page = conversationRepository.findPageByParticipant(personId, PageRequest.of(pageable.getPageNumber(), pageSize));
        return new PageImpl<>(summarize(page.getContent(), personId), page.getPageable(), page.getTotalElements());
    }

    @Transactional(readOnly = true)
    public ConversationSummary findOneOf(Long conversationId, Long personId) {
        ChatConversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ChatConversationNotFoundException(conversationId));
        return summarize(List.of(conversation), personId).get(0);
    }

    private List<ConversationSummary> summarize(List<ChatConversation> conversations, Long personId) {
        if (conversations.isEmpty()) {
            return List.of();
        }
        List<Long> conversationIds = conversations.stream().map(ChatConversation::getId).toList();
        Map<Long, Long> peerByConversation = participantRepository.findByConversationIdIn(conversationIds).stream()
                .filter(participant -> !participant.getPersonId().equals(personId))
                .collect(Collectors.toMap(ChatConversationParticipant::getConversationId, ChatConversationParticipant::getPersonId));
        Map<Long, String> namesByPerson = personNameFinder.findFullNamesByPersonId(peerByConversation.values());
        Map<Long, Long> unreadByConversation = messageRepository.countUnreadByConversation(conversationIds, personId).stream()
                .collect(Collectors.toMap(UnreadCountRow::getConversationId, UnreadCountRow::getUnreadCount));
        Map<Long, ChatMessageView> lastMessageByConversation = messageRepository.findLastMessagesOf(conversationIds).stream()
                .collect(Collectors.toMap(ChatMessage::getConversationId, ChatMessageView::from));
        return conversations.stream()
                .map(conversation -> toSummary(conversation, peerByConversation, namesByPerson, unreadByConversation, lastMessageByConversation))
                .toList();
    }

    private static ConversationSummary toSummary(ChatConversation conversation, Map<Long, Long> peerByConversation,
                                                 Map<Long, String> namesByPerson, Map<Long, Long> unreadByConversation,
                                                 Map<Long, ChatMessageView> lastMessageByConversation) {
        Long peerPersonId = peerByConversation.get(conversation.getId());
        return new ConversationSummary(conversation.getId(), peerPersonId, namesByPerson.get(peerPersonId),
                lastMessageByConversation.get(conversation.getId()), unreadByConversation.getOrDefault(conversation.getId(), 0L),
                conversation.getLastMessageNumber(), conversation.getLastActivityAt());
    }
}

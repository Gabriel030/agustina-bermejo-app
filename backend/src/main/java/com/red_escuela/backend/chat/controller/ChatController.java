package com.red_escuela.backend.chat.controller;

import com.red_escuela.backend.chat.domain.SentMessage;
import com.red_escuela.backend.chat.domain.StartedConversationSummary;
import com.red_escuela.backend.chat.dto.ChatMessageResponse;
import com.red_escuela.backend.chat.dto.ChatMessagesResponse;
import com.red_escuela.backend.chat.dto.ConversationResponse;
import com.red_escuela.backend.chat.dto.MarkMessagesAsReadRequest;
import com.red_escuela.backend.chat.dto.ReviewConversationRequest;
import com.red_escuela.backend.chat.dto.SendChatMessageRequest;
import com.red_escuela.backend.chat.dto.StartConversationRequest;
import com.red_escuela.backend.chat.dto.UnreadMessagesResponse;
import com.red_escuela.backend.chat.policy.ChatPollingPolicy;
import com.red_escuela.backend.chat.usecase.conversation.CountUnreadMessagesUseCase;
import com.red_escuela.backend.chat.usecase.conversation.ListConversationsUseCase;
import com.red_escuela.backend.chat.usecase.conversation.ReviewConversationCommand;
import com.red_escuela.backend.chat.usecase.conversation.ReviewConversationUseCase;
import com.red_escuela.backend.chat.usecase.conversation.StartConversationUseCase;
import com.red_escuela.backend.chat.usecase.message.ListMessagesCommand;
import com.red_escuela.backend.chat.usecase.message.ListMessagesUseCase;
import com.red_escuela.backend.chat.usecase.message.MarkMessagesAsReadCommand;
import com.red_escuela.backend.chat.usecase.message.MarkMessagesAsReadUseCase;
import com.red_escuela.backend.chat.usecase.message.SendMessageCommand;
import com.red_escuela.backend.chat.usecase.message.SendMessageUseCase;
import com.red_escuela.backend.shared.module.RequiresModule;
import com.red_escuela.backend.shared.permission.RequiresPermission;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RequiresModule(RequiresModule.CHAT)
@RequiresPermission(code = "chat.use")
@RestController
@RequestMapping("/conversations")
public class ChatController {

    private final StartConversationUseCase startConversationUseCase;
    private final ListConversationsUseCase listConversationsUseCase;
    private final CountUnreadMessagesUseCase countUnreadMessagesUseCase;
    private final ListMessagesUseCase listMessagesUseCase;
    private final SendMessageUseCase sendMessageUseCase;
    private final MarkMessagesAsReadUseCase markMessagesAsReadUseCase;
    private final ReviewConversationUseCase reviewConversationUseCase;

    public ChatController(StartConversationUseCase startConversationUseCase, ListConversationsUseCase listConversationsUseCase,
                          CountUnreadMessagesUseCase countUnreadMessagesUseCase, ListMessagesUseCase listMessagesUseCase,
                          SendMessageUseCase sendMessageUseCase, MarkMessagesAsReadUseCase markMessagesAsReadUseCase,
                          ReviewConversationUseCase reviewConversationUseCase) {
        this.startConversationUseCase = startConversationUseCase;
        this.listConversationsUseCase = listConversationsUseCase;
        this.countUnreadMessagesUseCase = countUnreadMessagesUseCase;
        this.listMessagesUseCase = listMessagesUseCase;
        this.sendMessageUseCase = sendMessageUseCase;
        this.markMessagesAsReadUseCase = markMessagesAsReadUseCase;
        this.reviewConversationUseCase = reviewConversationUseCase;
    }

    @PostMapping
    public ResponseEntity<ConversationResponse> startConversation(@Valid @RequestBody StartConversationRequest request) {
        StartedConversationSummary started = startConversationUseCase.startConversation(request);
        HttpStatus status = started.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(ConversationResponse.from(started.conversation()));
    }

    @GetMapping
    public Page<ConversationResponse> listConversations(@PageableDefault(size = 20) Pageable pageable) {
        return listConversationsUseCase.listConversations(pageable).map(ConversationResponse::from);
    }

    @GetMapping("/unread-count")
    public UnreadMessagesResponse countUnreadMessages() {
        return new UnreadMessagesResponse(countUnreadMessagesUseCase.countUnreadMessages());
    }

    @GetMapping("/{conversationId}/messages")
    public ChatMessagesResponse listMessages(@PathVariable Long conversationId,
                                             @RequestParam(defaultValue = "0") long afterNumber,
                                             @RequestParam(defaultValue = "" + ChatPollingPolicy.DEFAULT_MESSAGE_LIMIT) int limit) {
        return ChatMessagesResponse.from(listMessagesUseCase.listMessages(new ListMessagesCommand(conversationId, afterNumber, limit)));
    }

    @PostMapping("/{conversationId}/messages")
    public ResponseEntity<ChatMessageResponse> sendMessage(@PathVariable Long conversationId, @Valid @RequestBody SendChatMessageRequest request) {
        SentMessage sent = sendMessageUseCase.sendMessage(new SendMessageCommand(conversationId, request));
        HttpStatus status = sent.alreadyReceived() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(ChatMessageResponse.from(sent.message()));
    }

    @PostMapping("/{conversationId}/read")
    public UnreadMessagesResponse markMessagesAsRead(@PathVariable Long conversationId, @Valid @RequestBody MarkMessagesAsReadRequest request) {
        long unreadCount = markMessagesAsReadUseCase.markMessagesAsRead(new MarkMessagesAsReadCommand(conversationId, request.upToNumber()));
        return new UnreadMessagesResponse(unreadCount);
    }

    @RequiresPermission(code = "chat.review_conversation")
    @PostMapping("/{conversationId}/reviews")
    public ChatMessagesResponse reviewConversation(@PathVariable Long conversationId, @Valid @RequestBody ReviewConversationRequest request) {
        return ChatMessagesResponse.from(reviewConversationUseCase.reviewConversation(new ReviewConversationCommand(conversationId, request)));
    }
}

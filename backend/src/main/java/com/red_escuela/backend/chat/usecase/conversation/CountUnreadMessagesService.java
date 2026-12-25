package com.red_escuela.backend.chat.usecase.conversation;

import com.red_escuela.backend.chat.specialist.ChatActorResolver;
import com.red_escuela.backend.chat.specialist.UnreadMessageCounter;
import com.red_escuela.backend.shared.UseCase;

@UseCase
public class CountUnreadMessagesService implements CountUnreadMessagesUseCase {

    private final ChatActorResolver chatActorResolver;
    private final UnreadMessageCounter unreadMessageCounter;

    public CountUnreadMessagesService(ChatActorResolver chatActorResolver, UnreadMessageCounter unreadMessageCounter) {
        this.chatActorResolver = chatActorResolver;
        this.unreadMessageCounter = unreadMessageCounter;
    }

    @Override
    public long countUnreadMessages() {
        return unreadMessageCounter.countUnreadMessagesOf(chatActorResolver.currentPersonId());
    }
}

package com.red_escuela.backend.chat.repository;

public interface UnreadCountRow {

    Long getConversationId();

    long getUnreadCount();
}

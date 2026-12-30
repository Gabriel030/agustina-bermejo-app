package com.red_escuela.backend.chat.repository;

import com.red_escuela.backend.chat.entity.ChatConversationReview;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatConversationReviewRepository extends JpaRepository<ChatConversationReview, Long> {
}

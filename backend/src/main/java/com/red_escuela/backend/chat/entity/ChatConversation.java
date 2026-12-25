package com.red_escuela.backend.chat.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "chat_conversation")
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class ChatConversation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "direct_pair_key", nullable = false, updatable = false, length = 41)
    private String directPairKey;

    @Column(name = "last_message_number", nullable = false)
    @Builder.Default
    private long lastMessageNumber = 0;

    @Column(name = "last_activity_at", nullable = false)
    private Instant lastActivityAt;

    @Column(name = "created_by_person_id", nullable = false, updatable = false)
    private Long createdByPersonId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public long assignNextMessageNumber(Instant sentAt) {
        lastMessageNumber = lastMessageNumber + 1;
        lastActivityAt = sentAt;
        return lastMessageNumber;
    }
}

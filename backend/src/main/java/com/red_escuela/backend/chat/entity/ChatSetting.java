package com.red_escuela.backend.chat.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "chat_setting")
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class ChatSetting {

    public static final short SINGLETON_ID = 1;

    @Id
    @Column(name = "id")
    @Builder.Default
    private Short id = SINGLETON_ID;

    @Column(name = "students_can_start_conversations", nullable = false)
    @Builder.Default
    private boolean studentsCanStartConversations = true;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "updated_by_id")
    private Long updatedById;
}

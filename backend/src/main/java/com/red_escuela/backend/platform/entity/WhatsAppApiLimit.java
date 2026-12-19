package com.red_escuela.backend.platform.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "whatsapp_api_limit")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WhatsAppApiLimit {

    @Id
    @Column(name = "id", nullable = false)
    private Short id;

    @Column(name = "daily_limit")
    private Integer dailyLimit;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "updated_by_id")
    private Long updatedById;

    public void changeTo(int newDailyLimit, LocalDateTime changedAt, Long actorPersonId) {
        this.dailyLimit = newDailyLimit;
        this.updatedAt = changedAt;
        this.updatedById = actorPersonId;
    }
}

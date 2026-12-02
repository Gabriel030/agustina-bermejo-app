package com.red_escuela.backend.notification.delivery.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@Entity
@Table(name = "whatsapp_event_cursor")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WhatsAppEventCursor {

    public static final short SINGLE_ROW_ID = 1;

    @Id
    private short id;

    @Column(name = "last_event_at", nullable = false)
    private Instant lastEventAt;

    public static WhatsAppEventCursor startingAt(Instant lastEventAt) {
        WhatsAppEventCursor cursor = new WhatsAppEventCursor();
        cursor.id = SINGLE_ROW_ID;
        cursor.lastEventAt = lastEventAt;
        return cursor;
    }

    public void advanceTo(Instant eventAt) {
        if (eventAt.isAfter(lastEventAt)) {
            this.lastEventAt = eventAt;
        }
    }
}

package com.red_escuela.backend.notification.delivery.specialist;

import com.red_escuela.backend.notification.delivery.entity.WhatsAppEventCursor;
import com.red_escuela.backend.notification.delivery.repository.WhatsAppEventCursorRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Component
public class WhatsAppEventCursorKeeper {

    private final WhatsAppEventCursorRepository cursorRepository;

    public WhatsAppEventCursorKeeper(WhatsAppEventCursorRepository cursorRepository) {
        this.cursorRepository = cursorRepository;
    }

    @Transactional(readOnly = true)
    public Optional<Instant> findLastEventAt() {
        return cursorRepository.findById(WhatsAppEventCursor.SINGLE_ROW_ID).map(WhatsAppEventCursor::getLastEventAt);
    }

    @Transactional
    public void advanceTo(Instant eventAt) {
        cursorRepository.findById(WhatsAppEventCursor.SINGLE_ROW_ID).ifPresentOrElse(
                cursor -> cursor.advanceTo(eventAt),
                () -> cursorRepository.save(WhatsAppEventCursor.startingAt(eventAt)));
    }
}

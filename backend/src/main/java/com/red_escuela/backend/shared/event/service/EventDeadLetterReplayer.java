package com.red_escuela.backend.shared.event.service;

import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditRecord;
import com.red_escuela.backend.shared.audit.service.AuditTrail;
import com.red_escuela.backend.shared.event.EventDeadLetterEntry;
import com.red_escuela.backend.shared.event.EventDeadLetterNotFoundException;
import com.red_escuela.backend.shared.event.EventDeadLetterReasonInvalidException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Component
public class EventDeadLetterReplayer {

    public static final int MIN_REASON_LENGTH = 5;
    public static final int MAX_REASON_LENGTH = 500;
    static final int LIST_LIMIT = 200;

    private static final String COLUMNS = "publication_id, listener_id, event_type, attempts, publication_date, dead_lettered_at";
    private static final RowMapper<EventDeadLetterEntry> ROW_MAPPER = (rs, rowNum) -> new EventDeadLetterEntry(
            rs.getObject("publication_id", UUID.class), rs.getString("listener_id"), rs.getString("event_type"),
            rs.getInt("attempts"), rs.getObject("publication_date", OffsetDateTime.class),
            rs.getObject("dead_lettered_at", OffsetDateTime.class));

    private final JdbcTemplate jdbcTemplate;
    private final AuditTrail auditTrail;

    public EventDeadLetterReplayer(JdbcTemplate jdbcTemplate, AuditTrail auditTrail) {
        this.jdbcTemplate = jdbcTemplate;
        this.auditTrail = auditTrail;
    }

    @Transactional(readOnly = true)
    public List<EventDeadLetterEntry> list() {
        return jdbcTemplate.query("select " + COLUMNS + " from event_publication_dead_letter order by dead_lettered_at desc, publication_id limit " + LIST_LIMIT,
                ROW_MAPPER);
    }

    @Transactional
    public EventDeadLetterEntry replay(UUID publicationId, String reason) {
        String cleanReason = reason == null ? "" : reason.strip();
        if (cleanReason.length() < MIN_REASON_LENGTH || cleanReason.length() > MAX_REASON_LENGTH) {
            throw new EventDeadLetterReasonInvalidException();
        }
        List<EventDeadLetterEntry> locked = jdbcTemplate.query(
                "select " + COLUMNS + " from event_publication_dead_letter where publication_id = ? for update", ROW_MAPPER, publicationId);
        if (locked.isEmpty()) {
            throw new EventDeadLetterNotFoundException(publicationId);
        }
        EventDeadLetterEntry entry = locked.get(0);
        jdbcTemplate.update("""
                insert into event_publication (id, listener_id, event_type, serialized_event, publication_date, completion_date, status, completion_attempts)
                select publication_id, listener_id, event_type, serialized_event, publication_date, null, 'PUBLISHED', 0
                from event_publication_dead_letter where publication_id = ?
                """, publicationId);
        jdbcTemplate.update("delete from event_publication_dead_letter where publication_id = ?", publicationId);
        auditTrail.record(new AuditRecord(AuditAction.EVENT_DEAD_LETTER_REPLAYED, AuditEntityType.EVENT_PUBLICATION,
                publicationId.getLeastSignificantBits() & Long.MAX_VALUE,
                publicationId.toString(), "attempts=" + entry.attempts(), cleanReason));
        return entry;
    }
}

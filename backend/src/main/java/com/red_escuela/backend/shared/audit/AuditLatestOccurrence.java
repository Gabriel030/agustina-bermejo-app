package com.red_escuela.backend.shared.audit;

import java.time.LocalDateTime;

public interface AuditLatestOccurrence {

    Long getEntityId();

    LocalDateTime getOccurredAt();
}

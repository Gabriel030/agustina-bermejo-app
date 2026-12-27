package com.red_escuela.backend.identity.repository;

import java.time.LocalDateTime;

public interface PersonLastSession {

    Long getPersonId();

    LocalDateTime getLastSessionAt();
}

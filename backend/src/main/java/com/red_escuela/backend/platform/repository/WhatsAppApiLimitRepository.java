package com.red_escuela.backend.platform.repository;

import com.red_escuela.backend.platform.entity.WhatsAppApiLimit;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface WhatsAppApiLimitRepository extends JpaRepository<WhatsAppApiLimit, Short> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from WhatsAppApiLimit l where l.id = 1")
    Optional<WhatsAppApiLimit> findForUpdate();
}

package com.red_escuela.backend.notification.delivery.suppression.repository;

import com.red_escuela.backend.notification.delivery.suppression.entity.SuppressedEmailAddress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.Set;

public interface SuppressedEmailAddressRepository extends JpaRepository<SuppressedEmailAddress, Long> {

    @Query("select s.email from SuppressedEmailAddress s where s.email in :emails")
    Set<String> findSuppressedEmails(@Param("emails") Collection<String> emails);

    @Modifying
    @Query(value = "insert into suppressed_email_address (email, reason, suppressed_at) values (:email, :reason, :suppressedAt) "
            + "on conflict (email) do nothing", nativeQuery = true)
    int insertIfAbsent(@Param("email") String email, @Param("reason") String reason, @Param("suppressedAt") Instant suppressedAt);
}

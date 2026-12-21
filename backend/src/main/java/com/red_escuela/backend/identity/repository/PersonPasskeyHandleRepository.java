package com.red_escuela.backend.identity.repository;

import com.red_escuela.backend.identity.entity.PersonPasskeyHandle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface PersonPasskeyHandleRepository extends JpaRepository<PersonPasskeyHandle, Long> {

    Optional<PersonPasskeyHandle> findByUserHandle(byte[] userHandle);

    @Modifying(flushAutomatically = true)
    @Query(value = "insert into person_passkey_handle (person_id, user_handle, require_mfa_code, created_at, last_password_login_at) "
            + "values (:personId, :userHandle, false, :createdAt, :createdAt) on conflict (person_id) do nothing", nativeQuery = true)
    int insertIfAbsent(@Param("personId") Long personId, @Param("userHandle") byte[] userHandle,
                       @Param("createdAt") LocalDateTime createdAt);

    @Modifying(flushAutomatically = true)
    @Query("update PersonPasskeyHandle h set h.lastPasswordLoginAt = :at where h.personId = :personId")
    int markPasswordLogin(@Param("personId") Long personId, @Param("at") LocalDateTime at);
}

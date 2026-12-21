package com.red_escuela.backend.identity.repository;

import com.red_escuela.backend.identity.entity.PersonPasskeyHandle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PersonPasskeyHandleRepository extends JpaRepository<PersonPasskeyHandle, Long> {

    Optional<PersonPasskeyHandle> findByUserHandle(byte[] userHandle);
}

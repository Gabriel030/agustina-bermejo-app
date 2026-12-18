package com.red_escuela.backend.identity.repository;

import com.red_escuela.backend.identity.entity.PersonMfa;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PersonMfaRepository extends JpaRepository<PersonMfa, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from PersonMfa m where m.personId = :personId")
    Optional<PersonMfa> lockByPersonId(@Param("personId") Long personId);
}

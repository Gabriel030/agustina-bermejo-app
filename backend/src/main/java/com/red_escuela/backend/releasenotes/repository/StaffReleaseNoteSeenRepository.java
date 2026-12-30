package com.red_escuela.backend.releasenotes.repository;

import com.red_escuela.backend.releasenotes.entity.StaffReleaseNoteSeen;
import com.red_escuela.backend.releasenotes.entity.StaffReleaseNoteSeenKey;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface StaffReleaseNoteSeenRepository extends JpaRepository<StaffReleaseNoteSeen, StaffReleaseNoteSeenKey> {

    @Modifying
    @Query(value = """
            insert into staff_release_note_seen (person_id, role, last_seen_release, updated_at)
            values (:personId, :role, :release, :now)
            on conflict (person_id, role) do update
            set last_seen_release = greatest(staff_release_note_seen.last_seen_release, excluded.last_seen_release),
                updated_at = excluded.updated_at
            """, nativeQuery = true)
    void raiseLastSeenRelease(@Param("personId") Long personId, @Param("role") String role, @Param("release") int release, @Param("now") Instant now);
}

package com.red_escuela.backend.releasenotes.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "staff_release_note_seen")
@IdClass(StaffReleaseNoteSeenKey.class)
@NoArgsConstructor
@Getter
public class StaffReleaseNoteSeen {

    @Id
    @Column(name = "person_id", nullable = false, updatable = false)
    private Long personId;

    @Id
    @Column(name = "role", nullable = false, updatable = false, length = 30)
    private String role;

    @Column(name = "last_seen_release", nullable = false)
    private int lastSeenRelease;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}

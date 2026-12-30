package com.red_escuela.backend.organization.entity;

import com.red_escuela.backend.shared.time.ApplicationTime;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "person_area")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PersonArea {

    @EmbeddedId
    private PersonAreaId id;

    @Column(name = "granted_by")
    private Long grantedBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public static PersonArea grant(Long personId, Long areaId, Long grantedBy) {
        PersonArea personArea = new PersonArea();
        personArea.id = PersonAreaId.of(personId, areaId);
        personArea.grantedBy = grantedBy;
        personArea.createdAt = ApplicationTime.now();
        return personArea;
    }
}

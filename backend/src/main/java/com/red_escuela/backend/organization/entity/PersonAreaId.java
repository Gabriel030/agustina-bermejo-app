package com.red_escuela.backend.organization.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PersonAreaId implements Serializable {

    @Column(name = "person_id", nullable = false)
    private Long personId;

    @Column(name = "area_id", nullable = false)
    private Long areaId;

    public static PersonAreaId of(Long personId, Long areaId) {
        PersonAreaId id = new PersonAreaId();
        id.personId = personId;
        id.areaId = areaId;
        return id;
    }
}

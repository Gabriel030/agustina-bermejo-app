package com.red_escuela.backend.identity.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class RoleManagesId {

    @Column(name = "actor_role_id", nullable = false)
    private Long actorRoleId;

    @Column(name = "target_role_id", nullable = false)
    private Long targetRoleId;
}

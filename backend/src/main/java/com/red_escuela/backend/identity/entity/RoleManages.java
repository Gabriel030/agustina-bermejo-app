package com.red_escuela.backend.identity.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "role_manages")
@NoArgsConstructor
@AllArgsConstructor
@Getter
public class RoleManages {

    @EmbeddedId
    private RoleManagesId id;

    @Column(name = "can_assign", nullable = false)
    private boolean canAssign;
}

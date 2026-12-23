package com.red_escuela.backend.identity.entity;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "role_base_permission")
@NoArgsConstructor
@AllArgsConstructor
@Getter
public class RoleBasePermission {

    @EmbeddedId
    private RoleBasePermissionId id;
}

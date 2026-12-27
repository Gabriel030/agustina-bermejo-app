package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.entity.MoneyAccess;
import com.red_escuela.backend.identity.entity.Role;

public record RoleResponse(String code, String label, int displayOrder, boolean system, boolean staff, boolean teaches,
                           boolean admitsPreceptorAssignment, boolean assignableAsOwner, MoneyAccess moneyAccess) {

    public static RoleResponse from(Role role) {
        return new RoleResponse(role.getName(), role.getLabel(), role.getDisplayOrder(), role.isSystem(), role.isStaff(),
                role.isTeaches(), role.isAdmitsPreceptorAssignment(), role.isAssignableAsOwner(), role.getMoneyAccess());
    }
}

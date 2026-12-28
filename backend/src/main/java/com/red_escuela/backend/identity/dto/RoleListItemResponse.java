package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.entity.MoneyAccess;

public record RoleListItemResponse(String code, String label, int displayOrder, boolean system, boolean staff, boolean teaches,
                                   boolean admitsPreceptorAssignment, boolean assignableAsOwner, MoneyAccess moneyAccess,
                                   long personCount) {

    public static RoleListItemResponse of(RoleResponse role, long personCount) {
        return new RoleListItemResponse(role.code(), role.label(), role.displayOrder(), role.system(), role.staff(), role.teaches(),
                role.admitsPreceptorAssignment(), role.assignableAsOwner(), role.moneyAccess(), personCount);
    }
}

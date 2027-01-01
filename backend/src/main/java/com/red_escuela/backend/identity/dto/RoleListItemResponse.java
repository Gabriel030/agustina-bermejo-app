package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.entity.MoneyAccess;
import com.red_escuela.backend.identity.entity.Role;

public record RoleListItemResponse(String code, String label, int displayOrder, boolean system, boolean staff, boolean teaches,
                                   boolean admitsPreceptorAssignment, boolean assignableAsOwner, MoneyAccess moneyAccess,
                                   long personCount, String description, long version, int addedCount, int removedCount) {
    public static RoleListItemResponse of(Role role, long personCount, RolePermissionDifference difference) {
        return new RoleListItemResponse(role.getName(), role.getLabel(), role.getDisplayOrder(), role.isSystem(), role.isStaff(),
                role.isTeaches(), role.isAdmitsPreceptorAssignment(), role.isAssignableAsOwner(), role.getMoneyAccess(),
                personCount, role.getDescription(), role.getVersion(), difference.added().size(), difference.removed().size());
    }
}

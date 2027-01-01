package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.MoneyAccess;
import com.red_escuela.backend.identity.entity.Permission;
import com.red_escuela.backend.identity.entity.Role;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class NoticePermissionEligibilityTest {

    @Test
    void moneyNoticesRequireARoleWithMoneyAccess() {
        Permission collection = permission("notice.collection_supervision");

        assertThat(PermissionRoleEligibility.isEligible(collection, role(MoneyAccess.NONE))).isFalse();
        assertThat(PermissionRoleEligibility.isEligible(collection, role(MoneyAccess.OPERATIONAL))).isTrue();
    }

    @Test
    void otherNoticesAreEligibleForAnyRole() {
        assertThat(PermissionRoleEligibility.isEligible(permission("notice.closure_secretariat"), role(MoneyAccess.NONE))).isTrue();
    }

    private static Permission permission(String code) {
        Permission permission = new Permission();
        permission.setCode(code);
        permission.setModule("notice");
        return permission;
    }

    private static Role role(MoneyAccess moneyAccess) {
        Role role = new Role();
        role.setMoneyAccess(moneyAccess);
        return role;
    }
}

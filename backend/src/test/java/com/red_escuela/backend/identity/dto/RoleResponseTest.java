package com.red_escuela.backend.identity.dto;

import com.red_escuela.backend.identity.entity.MoneyAccess;
import com.red_escuela.backend.identity.entity.Role;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RoleResponseTest {

    @Test
    void givenRoleWithTraits_whenMappingToResponse_thenCodeLabelOrderAndTraitsArePreserved() {
        Role role = new Role();
        role.setName("PRECEPTOR");
        role.setLabel("Preceptor");
        role.setDisplayOrder(40);
        role.setStaff(true);
        role.setAdmitsPreceptorAssignment(true);
        role.setMoneyAccess(MoneyAccess.OPERATIONAL);

        RoleResponse response = RoleResponse.from(role);

        assertThat(response).isEqualTo(new RoleResponse("PRECEPTOR", "Preceptor", 40, false, true, false, true, false, MoneyAccess.OPERATIONAL));
    }
}

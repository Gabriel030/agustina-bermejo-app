package com.red_escuela.backend.identity.specialist;

import com.red_escuela.backend.identity.entity.MoneyAccess;
import com.red_escuela.backend.identity.entity.Permission;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("migration")
class PermissionRoleEligibilityMoneyAccessMigrationTest {

    private static final Set<String> FINANCE_ONLY_CODES = Set.of(
            "billing.read_student_billing", "billing.read_student_billing_overview", "billing.read_bank_transfer_receipts");

    @Test
    void givenSeededMoneyAccess_whenAskingBillingEligibility_thenOperationalAndFinanceRolesAreEligibleForBillingPermissions() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("691")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            Map<String, String> moneyAccessByRole = moneyAccessByRole(jdbc);
            List<Permission> billingPermissions = billingPermissions(jdbc).stream()
                    .filter(permission -> !FINANCE_ONLY_CODES.contains(permission.getCode()))
                    .toList();

            assertThat(billingPermissions).isNotEmpty();
            moneyAccessByRole.forEach((roleName, moneyAccess) -> {
                boolean expected = !"NONE".equals(moneyAccess);
                billingPermissions.forEach(permission ->
                        assertThat(PermissionRoleEligibility.isEligible(permission, roleWith(roleName, moneyAccess)))
                                .as("%s on %s", roleName, permission.getCode())
                                .isEqualTo(expected));
            });
        }
    }

    @Test
    void givenSeededMoneyAccess_whenAskingFinanceEligibility_thenOnlyFinanceRolesAreEligibleForTheFinanceReads() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo("691")) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            Map<String, String> moneyAccessByRole = moneyAccessByRole(jdbc);
            List<Permission> financePermissions = billingPermissions(jdbc).stream()
                    .filter(permission -> FINANCE_ONLY_CODES.contains(permission.getCode()))
                    .toList();

            assertThat(financePermissions).hasSize(FINANCE_ONLY_CODES.size());
            moneyAccessByRole.forEach((roleName, moneyAccess) -> {
                boolean expected = "FINANCE".equals(moneyAccess);
                financePermissions.forEach(permission ->
                        assertThat(PermissionRoleEligibility.isEligible(permission, roleWith(roleName, moneyAccess)))
                                .as("%s on %s", roleName, permission.getCode())
                                .isEqualTo(expected));
            });
        }
    }

    private Role roleWith(String roleName, String moneyAccess) {
        Role role = new Role();
        role.setName(roleName);
        role.setMoneyAccess(MoneyAccess.valueOf(moneyAccess));
        return role;
    }

    private Map<String, String> moneyAccessByRole(JdbcTemplate jdbc) {
        Map<String, String> moneyAccessByRole = new HashMap<>();
        jdbc.query("select name, money_access from role", resultSet -> {
            moneyAccessByRole.put(resultSet.getString("name"), resultSet.getString("money_access"));
        });
        return moneyAccessByRole;
    }

    private List<Permission> billingPermissions(JdbcTemplate jdbc) {
        return jdbc.query("select code, module from permission where module = 'billing'", (resultSet, rowNumber) ->
                Permission.builder().code(resultSet.getString("code")).module(resultSet.getString("module")).build());
    }
}

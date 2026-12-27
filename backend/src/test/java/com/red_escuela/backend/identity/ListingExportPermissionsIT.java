package com.red_escuela.backend.identity;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class ListingExportPermissionsIT extends AbstractIntegrationTest {

    private static final List<String> EXPORT_CODES = List.of("identity.export_students", "enrollment.export_prospects",
            "enrollment.export_program_applications");

    @Autowired
    private JdbcTemplate jdbc;

    private List<String> rolesHolding(String code) {
        return jdbc.queryForList("select role_permission.role from role_permission join permission on permission.id = role_permission.permission_id where permission.code = ? order by 1",
                String.class, code);
    }

    @Test
    void onlyAdministrativeSubdirectorAndDirectorHoldTheListingExportPermissions() {
        EXPORT_CODES.forEach(code -> assertThat(rolesHolding(code)).as(code).containsExactly("ADMINISTRATIVO", "DIRECTOR", "SUBDIRECTOR"));
    }

    @Test
    void onlyTheDirectorHoldsThePersonalDataExportPermissionAndItIsSensitive() {
        assertThat(rolesHolding("identity.export_personal_data")).containsExactly("DIRECTOR");
        assertThat(jdbc.queryForObject("select sensitive from permission where code = 'identity.export_personal_data'", Boolean.class)).isTrue();
    }

    @Test
    void theListingExportPermissionsThemselvesAreNotSensitive() {
        assertThat(jdbc.queryForList("select code from permission where sensitive and code like '%export%'", String.class))
                .containsExactly("identity.export_personal_data");
    }
}

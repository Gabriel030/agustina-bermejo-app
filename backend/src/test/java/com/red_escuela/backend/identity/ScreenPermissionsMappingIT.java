package com.red_escuela.backend.identity;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class ScreenPermissionsMappingIT extends AbstractIntegrationTest {

    private static final Path MAPPING = Path.of("..", "frontend", "src", "routes", "screenPermissions.json");

    @Autowired
    JdbcTemplate jdbcTemplate;

    private Set<String> mappedCodes() throws IOException {
        Set<String> codes = new TreeSet<>();
        JsonNode screens = new ObjectMapper().readTree(MAPPING.toFile()).get("screens");
        screens.forEach(entry -> {
            entry.path("codes").forEach(code -> codes.add(code.asText()));
            entry.path("byRole").forEach(roleCodes -> roleCodes.forEach(code -> codes.add(code.asText())));
        });
        return codes;
    }

    @Test
    void everyMappedPermissionExistsInTheCatalog() throws IOException {
        List<String> catalog = jdbcTemplate.queryForList("select code from permission", String.class);

        List<String> unknown = new ArrayList<>(mappedCodes());
        unknown.removeAll(catalog);

        assertThat(unknown).isEmpty();
    }

    @Test
    void directorHoldsEveryMappedPermissionSoItsMenuStaysComplete() throws IOException {
        List<String> directorCodes = jdbcTemplate.queryForList(
                "select p.code from role_permission rp join permission p on p.id = rp.permission_id where rp.role = 'DIRECTOR'", String.class);

        List<String> missing = new ArrayList<>(mappedCodes());
        missing.removeAll(directorCodes);

        assertThat(missing).isEmpty();
    }
}

package com.red_escuela.backend.identity;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class ScreenPermissionsMappingIT extends AbstractIntegrationTest {

    private static final Path FEATURES = Path.of("..", "frontend", "src", "features");
    private static final Pattern DECLARATION = Pattern.compile("(?:permission: |anyOf: \\[)('[^\\]}]*?')(?:, trail|, element|]|,\\s*\\n)");
    private static final Pattern CODE = Pattern.compile("'([a-z_-]+(?:\\.[a-z_-]+)+)'");

    @Autowired
    JdbcTemplate jdbcTemplate;

    private Set<String> mappedCodes() throws IOException {
        Set<String> codes = new TreeSet<>();
        for (Path routes : routeFiles()) {
            Matcher declaration = DECLARATION.matcher(Files.readString(routes));
            while (declaration.find()) {
                Matcher code = CODE.matcher(declaration.group(1));
                while (code.find()) {
                    codes.add(code.group(1));
                }
            }
        }
        assertThat(codes).isNotEmpty();
        return codes;
    }

    private List<Path> routeFiles() throws IOException {
        try (Stream<Path> features = Files.list(FEATURES)) {
            return features.map(feature -> feature.resolve("routes.jsx")).filter(Files::exists).toList();
        }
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

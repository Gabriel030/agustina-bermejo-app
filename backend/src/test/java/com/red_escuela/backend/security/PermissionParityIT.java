package com.red_escuela.backend.security;

import com.red_escuela.backend.shared.permission.PermissionSnapshotCache;
import com.red_escuela.backend.testsupport.SlowTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SlowTest(reason = "recorre todos los endpoints por rol en LEGACY y en ENFORCE contra el contexto completo")
@Transactional(propagation = Propagation.NOT_SUPPORTED)
class PermissionParityIT extends AuthorizationMatrixSupport {

    private static final Path EXCEPTIONS = Path.of("src", "test", "resources", "security", "permission-parity-exceptions.csv");
    private static final List<MatrixRole> ROLES_UNDER_PARITY = List.of(
            MatrixRole.DIRECTOR, MatrixRole.SUBDIRECTOR, MatrixRole.ADMINISTRATIVO,
            MatrixRole.PRECEPTOR, MatrixRole.DOCENTE, MatrixRole.ALUMNO);

    enum Outcome {
        DENIED, ALLOWED;

        static Outcome of(int status) {
            return status == 401 || status == 403 ? DENIED : ALLOWED;
        }
    }

    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private PermissionSnapshotCache cache;
    @Autowired
    private PlatformTransactionManager transactionManager;

    private List<Map<String, Object>> originalModes;

    @AfterEach
    void restoreOriginalModes() {
        jdbcTemplate.update("delete from permission_module_mode");
        if (originalModes != null) {
            originalModes.forEach(row -> jdbcTemplate.update(
                    "insert into permission_module_mode (role, module, mode) values (?, ?, ?)",
                    row.get("role"), row.get("module"), row.get("mode")));
        }
        cache.invalidate();
    }

    @Test
    void everyEndpointHasTheSameAuthorizationOutcomeInLegacyAndEnforceForEveryRole() {
        originalModes = jdbcTemplate.queryForList("select role, module, mode from permission_module_mode");
        List<AuthorizationMatrixRow> matrixRows = AuthorizationMatrixFile.read();
        Set<String> publicEndpoints = matrixRows.stream()
                .filter(row -> row.anonymous() == AccessExpectation.PUBLIC)
                .map(AuthorizationMatrixRow::key)
                .collect(Collectors.toSet());
        List<MappedEndpoint> endpoints = mappedEndpoints().stream()
                .filter(endpoint -> !publicEndpoints.contains(endpoint.key()))
                .filter(endpoint -> LegacyRolesParityScope.comparesLegacyAgainstEnforce(endpoint.handler()))
                .toList();
        Map<String, String> bodiesByKey = matrixRows.stream()
                .filter(row -> row.body() != null)
                .collect(Collectors.toMap(AuthorizationMatrixRow::key, AuthorizationMatrixRow::body, (first, second) -> first));
        assertThat(endpoints).isNotEmpty();

        setEveryModuleMode("LEGACY");
        Map<String, Outcome> legacy = outcomesOf(endpoints, bodiesByKey);
        setEveryModuleMode("ENFORCE");
        Map<String, Outcome> enforce = outcomesOf(endpoints, bodiesByKey);

        Set<String> discrepancies = new TreeSet<>();
        legacy.forEach((cell, legacyOutcome) -> {
            Outcome enforceOutcome = enforce.get(cell);
            if (legacyOutcome != enforceOutcome) {
                discrepancies.add(cell + "," + legacyOutcome + "," + enforceOutcome);
            }
        });

        Set<String> declared = declaredExceptions();
        Set<String> undeclared = new TreeSet<>(discrepancies);
        undeclared.removeAll(declared);
        Set<String> expired = new TreeSet<>(declared);
        expired.removeAll(discrepancies);
        assertThat(undeclared).as("discrepancias LEGACY vs ENFORCE no declaradas").isEmpty();
        assertThat(expired).as("excepciones declaradas que ya no ocurren").isEmpty();
    }

    @Test
    void grantingAPermissionOfTheSeedChangesTheEnforceOutcome() throws Exception {
        originalModes = jdbcTemplate.queryForList("select role, module, mode from permission_module_mode");
        setEveryModuleMode("ENFORCE");
        MappedEndpoint endpoint = mappedEndpoints().stream()
                .filter(candidate -> candidate.key().equals("GET /institute-settings"))
                .findFirst().orElseThrow();

        int before = statusOf(endpoint, "", MatrixRole.PRECEPTOR);
        jdbcTemplate.update("insert into role_permission (role, permission_id) select 'PRECEPTOR', id from permission where code = 'platform.read_institute_settings'");
        cache.invalidate();
        int after = statusOf(endpoint, "", MatrixRole.PRECEPTOR);
        jdbcTemplate.update("delete from role_permission where role = 'PRECEPTOR' and permission_id in (select id from permission where code = 'platform.read_institute_settings')");

        assertThat(Outcome.of(before)).isEqualTo(Outcome.DENIED);
        assertThat(Outcome.of(after)).isNotEqualTo(Outcome.DENIED);
    }

    private Map<String, Outcome> outcomesOf(List<MappedEndpoint> endpoints, Map<String, String> bodiesByKey) {
        Map<String, Outcome> outcomes = new TreeMap<>();
        TransactionTemplate rolledBack = new TransactionTemplate(transactionManager);
        for (MappedEndpoint endpoint : endpoints) {
            String body = bodiesByKey.getOrDefault(endpoint.key(), "");
            for (MatrixRole role : ROLES_UNDER_PARITY) {
                Integer status = rolledBack.execute(transaction -> {
                    transaction.setRollbackOnly();
                    return requestStatus(endpoint, body, role);
                });
                outcomes.put(role + "," + endpoint.key(), Outcome.of(status));
            }
        }
        return outcomes;
    }

    private int requestStatus(MappedEndpoint endpoint, String body, MatrixRole role) {
        try {
            return statusOf(endpoint, body, role);
        } catch (Exception failure) {
            throw new IllegalStateException(role + " " + endpoint.key(), failure);
        }
    }

    private void setEveryModuleMode(String mode) {
        jdbcTemplate.update("delete from permission_module_mode");
        List<String> modules = jdbcTemplate.queryForList("select distinct module from permission", String.class);
        for (MatrixRole role : ROLES_UNDER_PARITY) {
            for (String module : modules) {
                jdbcTemplate.update("insert into permission_module_mode (role, module, mode) values (?, ?, ?)", role.name(), module, mode);
            }
        }
        cache.invalidate();
    }

    private static Set<String> declaredExceptions() {
        List<String> lines;
        try {
            lines = Files.readAllLines(EXCEPTIONS);
        } catch (IOException failure) {
            throw new UncheckedIOException(failure);
        }
        assertThat(lines).isNotEmpty();
        assertThat(lines.get(0)).isEqualTo("role,endpoint,legacy,enforce,issue");
        List<String> declared = new ArrayList<>();
        for (String line : lines.subList(1, lines.size())) {
            if (line.isBlank()) {
                continue;
            }
            int lastComma = line.lastIndexOf(',');
            String issue = line.substring(lastComma + 1).trim();
            assertThat(issue).as("la excepcion exige un issue: %s", line).matches("#\\d+");
            declared.add(line.substring(0, lastComma));
        }
        return declared.stream().collect(Collectors.toCollection(TreeSet::new));
    }
}

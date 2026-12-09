package com.red_escuela.backend.schema;

import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import com.red_escuela.backend.testsupport.SlowTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

@SlowTest(reason = "Migrates real databases to run the release scripts against the schema they are meant for")
@Tag("migration")
class ReleaseScriptsMigrationTest {

    private static final Path PRE_MIGRATION_CHECKS = Path.of("..", "docs", "release", "pre-migration-checks.sql");
    private static final Path LEGACY_SAMPLE_DATA = Path.of("..", "docs", "release", "legacy-sample-data.sql");
    private static final Pattern BLOCK_HEADER = Pattern.compile("^select :current_version < (\\d+) as run_block \\\\gset$");
    private static final int MINIMUM_VERSIONED_BLOCKS = 21;
    private static final String SAMPLE_DATA_BASE_VERSION = "445";

    @Test
    void preMigrationChecksRunAgainstTheSchemaEachBlockTargets() {
        Map<Integer, List<String>> blocks = versionedBlocksOf(readLines(PRE_MIGRATION_CHECKS));
        assertThat(blocks).hasSizeGreaterThanOrEqualTo(MINIMUM_VERSIONED_BLOCKS);
        List<String> failures = new ArrayList<>();
        for (Map.Entry<Integer, List<String>> block : blocks.entrySet()) {
            String version = String.valueOf(latestVersionBefore(block.getKey()));
            try (MigrationTestDatabase database = MigrationTestDatabase.migratedTo(version)) {
                runReadOnly(database, block.getValue(), "V" + block.getKey(), failures);
            }
        }
        assertThat(failures).isEmpty();
    }

    @Test
    void preMigrationChecksAlwaysRunBlocksRunAgainstTheBaseAndTheLatestSchema() {
        List<String> alwaysRun = alwaysRunStatementsOf(readLines(PRE_MIGRATION_CHECKS));
        assertThat(alwaysRun).isNotEmpty();
        List<String> failures = new ArrayList<>();
        for (String version : List.of(SAMPLE_DATA_BASE_VERSION, latestMigrationVersion())) {
            try (MigrationTestDatabase database = MigrationTestDatabase.migratedTo(version)) {
                runReadOnly(database, alwaysRun, "always-run@V" + version, failures);
            }
        }
        assertThat(failures).isEmpty();
    }

    @Test
    void legacySampleDataLoadsIntoTheLatestSchema() throws SQLException {
        List<String> statements = statementsOf(readLines(LEGACY_SAMPLE_DATA)).stream()
                .filter(statement -> !statement.equalsIgnoreCase("begin") && !statement.equalsIgnoreCase("commit"))
                .toList();
        assertThat(statements).isNotEmpty();
        try (MigrationTestDatabase database = MigrationTestDatabase.migratedTo(latestMigrationVersion());
             Connection connection = database.getConnection()) {
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                for (String sql : statements) {
                    try {
                        statement.execute(sql);
                    } catch (SQLException e) {
                        throw new AssertionError("legacy-sample-data.sql statement failed: " + sql + " -> " + e.getMessage(), e);
                    }
                }
                try (ResultSet rows = statement.executeQuery("select count(*) from person where id between 9001 and 9999")) {
                    rows.next();
                    assertThat(rows.getInt(1)).isPositive();
                }
            } finally {
                connection.rollback();
            }
        }
    }

    @Test
    void v528BlockListsGridEditsOfBothAuditActionsSensitiveGrantsAndSeedDifferences() throws SQLException {
        List<String> statements = versionedBlocksOf(readLines(PRE_MIGRATION_CHECKS)).get(528);
        assertThat(statements).hasSize(5);
        try (MigrationTestDatabase database = MigrationTestDatabase.migratedTo(String.valueOf(latestVersionBefore(528)));
             Connection connection = database.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("insert into permission_module_mode (role, module, mode) values ('DOCENTE', 'announcement', 'ENFORCE'), ('PRECEPTOR', 'billing', 'SHADOW')");
            statement.execute("delete from role_permission where role = 'DOCENTE' and permission_id = (select id from permission where code = 'announcement.update')");
            statement.execute("insert into role_permission (role, permission_id) select 'PRECEPTOR', id from permission where code = 'billing.cancel_invoice'");
            statement.execute("insert into audit_log (occurred_at, action, entity_type, entity_id, before_value, after_value, reason) "
                    + "select now() - interval '2 minute', 'PERMISSION_GRID_CHANGED', 'PERMISSION', id, 'DOCENTE:GRANTED', 'DOCENTE:DENIED', 'quitar' from permission where code = 'announcement.update'");
            statement.execute("insert into audit_log (occurred_at, action, entity_type, entity_id, before_value, after_value, reason) "
                    + "select now() - interval '1 minute', 'PERMISSION_SENSITIVE_CHANGED', 'PERMISSION', id, 'billing.cancel_invoice:PRECEPTOR:DENIED', 'billing.cancel_invoice:PRECEPTOR:GRANTED', 'conceder' from permission where code = 'billing.cancel_invoice'");
            statement.execute("insert into audit_log (occurred_at, action, entity_type, entity_id, before_value, after_value, reason) "
                    + "select now(), 'PERMISSION_SENSITIVE_CHANGED', 'PERMISSION', id, 'billing.read_debtors:DENIED', 'billing.read_debtors:GRANTED', 'rol omitido' from permission where code = 'billing.read_debtors'");
            statement.execute("insert into audit_log (occurred_at, action, entity_type, entity_id, before_value, after_value, reason) "
                    + "values (now(), 'PERMISSION_GRID_CHANGED', 'PERMISSION', 1, 'Cambio de modo DOCENTE/announcement: LEGACY', 'Cambio de modo DOCENTE/announcement: ENFORCE', 'modo')");

            List<List<String>> modes = rowsOf(statement, statements.get(0));
            List<List<String>> edits = rowsOf(statement, statements.get(1));
            List<List<String>> sensitive = rowsOf(statement, statements.get(2));
            List<List<String>> differences = rowsOf(statement, statements.get(4));

            assertThat(modes).containsExactly(List.of("PRECEPTOR", "billing", "SHADOW"));
            assertThat(edits).hasSize(3);
            assertThat(edits).anySatisfy(row -> assertThat(row).startsWith("URGENTE", "billing", "billing.cancel_invoice").contains("PRECEPTOR", "GRANTED", "PERMISSION_SENSITIVE_CHANGED"));
            assertThat(edits).anySatisfy(row -> assertThat(row).startsWith("URGENTE", "billing", "billing.read_debtors").contains("GRANTED", "PERMISSION_SENSITIVE_CHANGED"));
            assertThat(edits).anySatisfy(row -> assertThat(row).startsWith("ya en ENFORCE", "announcement", "announcement.update").contains("DOCENTE", "DENIED", "PERMISSION_GRID_CHANGED"));
            assertThat(sensitive).anySatisfy(row -> assertThat(row).startsWith("billing", "PRECEPTOR", "SHADOW", "1", "billing.cancel_invoice"));
            assertThat(differences).anySatisfy(row -> assertThat(row).startsWith("REVOCADA_RESPECTO_DE_LA_SIEMBRA", "DOCENTE", "announcement", "announcement.update"));
            assertThat(differences).anySatisfy(row -> assertThat(row).startsWith("CONCEDIDA_RESPECTO_DE_LA_SIEMBRA", "PRECEPTOR", "billing", "billing.cancel_invoice"));
            assertThat(differences).hasSize(2);
            rowsOf(statement, statements.get(3));
        }
    }

    private static List<List<String>> rowsOf(Statement statement, String sql) throws SQLException {
        List<List<String>> rows = new ArrayList<>();
        try (ResultSet result = statement.executeQuery(sql)) {
            int columns = result.getMetaData().getColumnCount();
            while (result.next()) {
                List<String> row = new ArrayList<>();
                for (int column = 1; column <= columns; column++) {
                    row.add(result.getString(column));
                }
                rows.add(row);
            }
        }
        return rows;
    }

    private static void runReadOnly(DataSource dataSource, List<String> statements, String label, List<String> failures) {
        try (Connection connection = dataSource.getConnection()) {
            connection.setReadOnly(true);
            connection.setAutoCommit(true);
            for (String sql : statements) {
                try (Statement statement = connection.createStatement()) {
                    statement.execute(sql);
                } catch (SQLException e) {
                    failures.add("[" + label + "] " + e.getMessage() + " <- " + sql.lines().findFirst().orElse(""));
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Map<Integer, List<String>> versionedBlocksOf(List<String> lines) {
        Map<Integer, List<String>> blocks = new TreeMap<>(Comparator.naturalOrder());
        Integer threshold = null;
        List<String> body = new ArrayList<>();
        for (String line : lines) {
            Matcher header = BLOCK_HEADER.matcher(line.trim());
            if (header.matches()) {
                threshold = Integer.parseInt(header.group(1));
                body = new ArrayList<>();
            } else if (threshold != null && line.trim().equals("\\endif")) {
                blocks.computeIfAbsent(threshold, key -> new ArrayList<>()).addAll(statementsOf(body));
                threshold = null;
            } else if (threshold != null) {
                body.add(line);
            }
        }
        return blocks;
    }

    private static List<String> alwaysRunStatementsOf(List<String> lines) {
        List<String> outside = new ArrayList<>();
        boolean inBlock = false;
        for (String line : lines) {
            if (BLOCK_HEADER.matcher(line.trim()).matches()) {
                inBlock = true;
            } else if (inBlock && line.trim().equals("\\endif")) {
                inBlock = false;
            } else if (!inBlock && !line.contains(":current_version") && !line.contains("\\gset")) {
                outside.add(line);
            }
        }
        return statementsOf(outside);
    }

    static List<String> statementsOf(List<String> lines) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean insideDollarQuote = false;
        for (String line : lines) {
            String trimmed = line.trim();
            if (current.isEmpty() && (trimmed.isEmpty() || trimmed.startsWith("\\") || trimmed.startsWith("--"))) {
                continue;
            }
            current.append(line).append('\n');
            if (Pattern.compile("\\$\\$").matcher(line).results().count() % 2 == 1) {
                insideDollarQuote = !insideDollarQuote;
            }
            if (!insideDollarQuote && trimmed.endsWith(";")) {
                String sql = current.toString().trim();
                statements.add(sql.substring(0, sql.length() - 1));
                current.setLength(0);
            }
        }
        assertThat(current.toString().trim()).isEmpty();
        return statements;
    }

    private static List<String> readLines(Path path) {
        try {
            return Files.readAllLines(path);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String latestMigrationVersion() {
        return String.valueOf(migrationVersions().stream().max(Comparator.naturalOrder()).orElseThrow());
    }

    private static int latestVersionBefore(int threshold) {
        return migrationVersions().stream().filter(version -> version < threshold).max(Comparator.naturalOrder()).orElseThrow();
    }

    private static List<Integer> migrationVersions() {
        try {
            return Arrays.stream(new PathMatchingResourcePatternResolver().getResources("classpath:db/migration/V*__*.sql"))
                    .map(resource -> Integer.parseInt(resource.getFilename().substring(1, resource.getFilename().indexOf("__"))))
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

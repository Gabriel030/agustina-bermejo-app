package com.red_escuela.backend.organization;

import com.red_escuela.backend.testsupport.MigrationTestDatabase;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("migration")
class OrganizationModelMigrationTest {

    private static final Path MIGRATION_DIRECTORY = Path.of("src/main/resources/db/migration");
    private static final String MIGRATION_SUFFIX = "__organization_model.sql";
    private static final Path MIGRATION = migrationFile();
    private static final String TARGET_VERSION = versionOf(MIGRATION);
    private static final String PREVIOUS_VERSION = previousVersionOf(TARGET_VERSION);
    private static final Set<String> NEW_PERMISSIONS = Set.of(
            "organization.read_chart", "organization.manage_chart", "organization.access_all_areas", "organization.delegate");

    @Test
    void givenActiveStaffOfEveryStaffRole_whenMigrating_thenEachOneHoldsBothAreasAndNoSupervisor() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(PREVIOUS_VERSION)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            Long director = insertPerson(jdbc, "30000001", "ACTIVE", "DIRECTOR");
            Long teacher = insertPerson(jdbc, "30000002", "ACTIVE", "DOCENTE");
            Long preceptor = insertPerson(jdbc, "30000003", "ACTIVE", "PRECEPTOR");

            migrate(dataSource);

            for (Long staffId : List.of(director, teacher, preceptor)) {
                assertThat(areaCodesOf(jdbc, staffId)).containsExactly("COURSES", "PROGRAMS");
                assertThat(jdbc.queryForObject(
                        "select count(*) from person_supervisor where person_id = ? and supervisor_id is null", Integer.class, staffId))
                        .isEqualTo(1);
            }
        }
    }

    @Test
    void givenInactiveStaffAndStudents_whenMigrating_thenTheyReceiveNoAreaAndNoSupervisorRow() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(PREVIOUS_VERSION)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            Long inactiveTeacher = insertPerson(jdbc, "30000004", "INACTIVE", "DOCENTE");
            Long student = insertPerson(jdbc, "30000005", "ACTIVE", "ALUMNO");

            migrate(dataSource);

            for (Long outsiderId : List.of(inactiveTeacher, student)) {
                assertThat(areaCodesOf(jdbc, outsiderId)).isEmpty();
                assertThat(jdbc.queryForObject("select count(*) from person_supervisor where person_id = ?", Integer.class, outsiderId))
                        .isZero();
            }
        }
    }

    @Test
    void givenTheBackfillRanOnce_whenRunningItAgain_thenNothingIsDuplicatedAndNothingFails() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(PREVIOUS_VERSION)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            insertPerson(jdbc, "30000006", "ACTIVE", "DOCENTE");
            migrate(dataSource);
            Integer areasBefore = jdbc.queryForObject("select count(*) from person_area", Integer.class);
            Integer supervisorsBefore = jdbc.queryForObject("select count(*) from person_supervisor", Integer.class);

            backfillStatements().forEach(jdbc::execute);
            assertThat(backfillStatements()).hasSize(2);

            assertThat(jdbc.queryForObject("select count(*) from person_area", Integer.class)).isEqualTo(areasBefore);
            assertThat(jdbc.queryForObject("select count(*) from person_supervisor", Integer.class)).isEqualTo(supervisorsBefore);
        }
    }

    @Test
    void givenMigratedSchema_whenAPersonSupervisesItself_thenTheDatabaseRejectsIt() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(PREVIOUS_VERSION)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            Long person = insertPerson(jdbc, "30000007", "ACTIVE", "DOCENTE");
            migrate(dataSource);

            assertThatThrownBy(() -> jdbc.update("update person_supervisor set supervisor_id = person_id where person_id = ?", person))
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }

    @Test
    void givenMigratedSchema_whenReadingAreas_thenProgramsAndCoursesAreSeededInOrder() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(PREVIOUS_VERSION)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            migrate(dataSource);

            List<Map<String, Object>> areas = jdbc.queryForList("select code, label from org_area order by display_order");

            assertThat(areas).extracting(area -> area.get("code")).containsExactly("PROGRAMS", "COURSES");
            assertThat(areas).extracting(area -> area.get("label")).containsExactly("Carreras", "Cursos");
        }
    }

    @Test
    void givenSevenSeededRoles_whenMigrating_thenOnlyTheNewPermissionsAppearAndOnlyForTheDeclaredRoles() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(PREVIOUS_VERSION)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            Set<String> before = new TreeSet<>(jdbc.queryForList(pairsSql(), String.class));

            migrate(dataSource);

            Set<String> after = new TreeSet<>(jdbc.queryForList(pairsSql(), String.class));
            Set<String> added = new TreeSet<>(after);
            added.removeAll(before);
            Set<String> removed = new TreeSet<>(before);
            removed.removeAll(after);
            assertThat(removed).isEmpty();
            assertThat(added).containsExactlyInAnyOrder(
                    "DIRECTOR|organization.read_chart",
                    "DIRECTOR|organization.manage_chart",
                    "DIRECTOR|organization.delegate",
                    "DIRECTOR|organization.access_all_areas",
                    "SUBDIRECTOR|organization.access_all_areas",
                    "ADMINISTRATIVO|organization.access_all_areas");
        }
    }

    @Test
    void givenMigratedSchema_whenReadingTheNewPermissions_thenChartAdministrationIsFixedToTheDirector() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(PREVIOUS_VERSION)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            migrate(dataSource);

            List<Map<String, Object>> fixed = jdbc.queryForList("""
                    select code from permission
                    where module = 'organization' and fixed_to_director
                    order by code""");
            Set<String> catalog = new TreeSet<>(jdbc.queryForList("select code from permission where module = 'organization'", String.class));

            assertThat(fixed).extracting(row -> row.get("code")).containsExactly("organization.delegate", "organization.manage_chart");
            assertThat(catalog).isEqualTo(NEW_PERMISSIONS);
        }
    }

    @Test
    void givenMigratedSchema_whenNoRoleExistsYet_thenNoRoleWasCreatedOrChanged() {
        try (MigrationTestDatabase dataSource = MigrationTestDatabase.migratedTo(PREVIOUS_VERSION)) {
            JdbcTemplate jdbc = new JdbcTemplate(dataSource);
            Set<String> rolesBefore = new TreeSet<>(jdbc.queryForList("select name from role", String.class));

            migrate(dataSource);

            assertThat(new TreeSet<>(jdbc.queryForList("select name from role", String.class))).isEqualTo(rolesBefore);
        }
    }

    private static Path migrationFile() {
        try (Stream<Path> files = Files.list(MIGRATION_DIRECTORY)) {
            return files.filter(path -> path.getFileName().toString().endsWith(MIGRATION_SUFFIX)).findFirst().orElseThrow();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String versionOf(Path migration) {
        String name = migration.getFileName().toString();
        return name.substring(1, name.indexOf("__"));
    }

    private static String previousVersionOf(String version) {
        try (Stream<Path> files = Files.list(MIGRATION_DIRECTORY)) {
            return files.map(OrganizationModelMigrationTest::versionOf)
                    .map(Integer::parseInt)
                    .filter(candidate -> candidate < Integer.parseInt(version))
                    .max(Integer::compare)
                    .map(String::valueOf)
                    .orElseThrow();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private List<String> areaCodesOf(JdbcTemplate jdbc, Long personId) {
        return jdbc.queryForList("""
                select org_area.code from person_area
                join org_area on org_area.id = person_area.area_id
                where person_area.person_id = ? order by org_area.code""", String.class, personId);
    }

    private String pairsSql() {
        return """
                select role.name || '|' || permission.code
                from role_permission
                join role on role.id = role_permission.role_id
                join permission on permission.id = role_permission.permission_id""";
    }

    private List<String> backfillStatements() {
        String migration = readMigration();
        return Arrays.stream(migration.split(";"))
                .map(String::trim)
                .filter(statement -> statement.startsWith("insert into person_area") || statement.startsWith("insert into person_supervisor"))
                .toList();
    }

    private String readMigration() {
        try {
            return Files.readString(MIGRATION);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private Long insertPerson(JdbcTemplate jdbc, String dni, String status, String roleName) {
        jdbc.update("insert into address default values");
        Long addressId = jdbc.queryForObject("select max(id) from address", Long.class);
        jdbc.update("insert into person (name, last_name, dni, email, username, address_id, status) values ('Seed', 'Person', ?, ?, ?, ?, ?)",
                dni, dni + "@example.com", "seed." + dni, addressId, status);
        Long personId = jdbc.queryForObject("select max(id) from person", Long.class);
        jdbc.update("insert into person_role (person_id, role_id) select ?, id from role where name = ?", personId, roleName);
        return personId;
    }

    private void migrate(DataSource dataSource) {
        Flyway.configure().dataSource(dataSource).locations("classpath:db/migration").target(TARGET_VERSION).load().migrate();
    }
}

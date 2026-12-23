package com.red_escuela.backend.demo;

import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@TestPropertySource(properties = "demo.dataset=ci")
class DemoImportBatchesSeedIT extends AbstractFullDemoSeedIT {

    @Test
    void sevenBatchesCoverEveryStatusOfTheInitialImportList() {
        List<String> statuses = jdbcTemplate.queryForList(
                "select status from import_batch where name in (?, ?, ?, ?, ?, ?, ?) order by id", String.class, batchNames());

        assertThat(statuses).containsExactly("DRAFT", "COMMITTING", "VALIDATED", "VALIDATION_FAILED", "COMMITTED", "ROLLED_BACK", "SEALED");
    }

    @Test
    void batchesAreCreatedByTheDirectorAndExposeFileAndCounters() {
        Map<String, Object> failed = jdbcTemplate.queryForMap(
                "select b.created_by_person_id, f.original_name, f.row_count,"
                        + " (select count(*) from import_row r where r.batch_id = b.id and r.status = 'ERROR') as error_rows"
                        + " from import_batch b join import_file f on f.batch_id = b.id where b.name = 'Docentes 2026'");
        Long directorId = jdbcTemplate.queryForObject("select id from person where username = ?", Long.class, DemoPersona.DIRECTOR);

        assertThat(failed.get("created_by_person_id")).isEqualTo(directorId);
        assertThat(failed.get("original_name")).isEqualTo("docentes_2026.csv");
        assertThat(failed.get("row_count")).isEqualTo(15);
        assertThat(failed.get("error_rows")).isEqualTo(4L);
    }

    @Test
    void everyFileRowCountMatchesItsRows() {
        Integer mismatched = jdbcTemplate.queryForObject(
                "select count(*) from import_file f where f.row_count <> (select count(*) from import_row r where r.batch_id = f.batch_id)",
                Integer.class);

        assertThat(mismatched).isZero();
    }

    @Test
    void seedingAgainDoesNotDuplicateBatches() {
        seedAgain();

        assertThat(jdbcTemplate.queryForObject("select count(*) from import_batch where name in (?, ?, ?, ?, ?, ?, ?)", Integer.class, batchNames())).isEqualTo(7);
    }

    private Object[] batchNames() {
        return DemoImportBatchesSeedStep.BATCHES.stream().map(DemoImportBatchesSeedStep.BatchSpec::name).toArray();
    }
}

package com.red_escuela.backend.demo;

import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@Profile("demo")
public class DemoImportBatchesSeedStep implements DemoSeedStep {
    public static final int STEP_ORDER = 150;

    private static final String NO_ERRORS = null;
    private static final String ROW_ERROR = "[{\"field\":\"dni\",\"code\":\"REQUIRED\",\"message\":\"El DNI es obligatorio\"}]";
    private static final String BLANK_HASH = "0".repeat(64);

    static final List<BatchSpec> BATCHES = List.of(
            new BatchSpec("Preinscriptos 2027", "DRAFT", null, null, 0, "", 0, 12),
            new BatchSpec("Alumnos de cursos 2026", "COMMITTING", "PERSONS", "alumnos_cursos_2026.csv", 18, "PENDING", 0, 9),
            new BatchSpec("Materias del profesorado", "VALIDATED", "SUBJECTS", "materias_profesorado.csv", 24, "VALID", 0, 6),
            new BatchSpec("Docentes 2026", "VALIDATION_FAILED", "PERSONS", "docentes_2026.csv", 15, "VALID", 4, 4),
            new BatchSpec("Carreras vigentes", "COMMITTED", "PROGRAMS", "carreras_vigentes.csv", 7, "COMMITTED", 0, 3),
            new BatchSpec("Ciclos lectivos 2024", "ROLLED_BACK", "TERMS", "ciclos_2024.csv", 10, "COMMITTED", 0, 2),
            new BatchSpec("Comisiones 2025", "SEALED", "SECTIONS", "comisiones_2025.csv", 32, "COMMITTED", 0, 1));

    record BatchSpec(String name, String status, String entityType, String fileName, int rowCount, String rowStatus,
                     int errorRows, int createdDaysAgo) {
    }

    private final JdbcTemplate jdbcTemplate;

    public DemoImportBatchesSeedStep(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public int order() {
        return STEP_ORDER;
    }

    @Override
    public String label() {
        return "lotes de importación inicial";
    }

    @Override
    public void seed(DemoDataset dataset) {
        if (alreadySeeded()) {
            return;
        }
        long institutionId = jdbcTemplate.queryForObject("select id from institution order by id limit 1", Long.class);
        long directorId = jdbcTemplate.queryForObject("select id from person where username = ?", Long.class, DemoPersona.DIRECTOR);
        LocalDateTime now = ApplicationTime.now();
        BATCHES.forEach(spec -> seedBatch(spec, institutionId, directorId, now));
    }

    private boolean alreadySeeded() {
        String firstBatchName = BATCHES.get(0).name();
        Integer existing = jdbcTemplate.queryForObject("select count(*) from import_batch where name = ?", Integer.class, firstBatchName);
        return existing > 0;
    }

    private void seedBatch(BatchSpec spec, long institutionId, long directorId, LocalDateTime now) {
        LocalDateTime createdAt = now.minusDays(spec.createdDaysAgo()).withHour(10).withMinute(15).withSecond(0).withNano(0);
        boolean validated = !List.of("DRAFT", "COMMITTING").contains(spec.status());
        boolean committed = List.of("COMMITTED", "ROLLED_BACK", "SEALED").contains(spec.status());
        boolean sealed = "SEALED".equals(spec.status());
        long batchId = jdbcTemplate.queryForObject(
                "insert into import_batch (name, status, institution_id, created_by_person_id, created_at, validated_at, committed_at,"
                        + " sealed_at, sealed_by_person_id, billing_mode_at_commit) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) returning id",
                Long.class, spec.name(), spec.status(), institutionId, directorId, createdAt,
                validated ? createdAt.plusMinutes(5) : null, committed ? createdAt.plusMinutes(12) : null,
                sealed ? createdAt.plusHours(2) : null, sealed ? directorId : null, committed ? "OFF" : null);
        if (spec.entityType() != null) {
            seedFile(batchId, spec, createdAt);
            seedRows(batchId, spec);
        }
    }

    private void seedFile(long batchId, BatchSpec spec, LocalDateTime uploadedAt) {
        jdbcTemplate.update("insert into import_file (batch_id, entity_type, original_name, sha256, size_bytes, row_count, uploaded_at)"
                + " values (?, ?, ?, ?, ?, ?, ?)", batchId, spec.entityType(), spec.fileName(), BLANK_HASH,
                spec.rowCount() * 120L, spec.rowCount(), uploadedAt);
    }

    private void seedRows(long batchId, BatchSpec spec) {
        int validRows = spec.rowCount() - spec.errorRows();
        insertRows(batchId, spec, 1, validRows, spec.rowStatus(), NO_ERRORS);
        insertRows(batchId, spec, validRows + 1, spec.errorRows(), "ERROR", ROW_ERROR);
    }

    private void insertRows(long batchId, BatchSpec spec, int firstRowNumber, int count, String status, String errors) {
        jdbcTemplate.update("insert into import_row (batch_id, entity_type, row_number, natural_key, content_hash, payload, status, errors)"
                + " select ?, ?, n, 'demo-' || n, ?, '{}'::jsonb, ?, ?::jsonb from generate_series(?, ?) as n",
                batchId, spec.entityType(), BLANK_HASH, status, errors, firstRowNumber, firstRowNumber + count - 1);
    }
}

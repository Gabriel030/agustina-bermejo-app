package com.red_escuela.backend.dataimport;

import static org.assertj.core.api.Assertions.assertThat;

import com.red_escuela.backend.config.ConcurrentRace;
import com.red_escuela.backend.config.ConcurrentRace.Outcome;
import com.red_escuela.backend.dataimport.dto.ImportBatchResponse;
import com.red_escuela.backend.dataimport.usecase.RollbackImportBatchUseCase;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.RepeatedTest;
import org.springframework.beans.factory.annotation.Autowired;

class ImportRollbackConcurrencyIT extends AbstractDataImportIT {

    @Autowired
    private RollbackImportBatchUseCase rollbackBatch;

    private long batchId;
    private long firstDni;

    private void commitTwoPeople() throws Exception {
        firstDni = ThreadLocalRandom.current().nextLong(10_000_000L, 99_000_000L);
        HistoricalDatasetCsv csv = new HistoricalDatasetCsv(suffix, "RB" + suffix.substring(0, 4), year, firstDni, 1, 0);
        batchId = createBatch();
        upload(batchId, "PERSONS", csv.persons());
        validate(batchId);
        commit(batchId);
    }

    @RepeatedTest(10)
    void twoRollbacksOfTheSameBatchLeaveItRolledBackOnceWithASingleAuditEntry() throws Exception {
        commitTwoPeople();
        assertThat(importedPeople()).isEqualTo(2);

        Callable<ImportBatchResponse> first = ConcurrentRace.asActor(directorId, () -> rollbackBatch.rollback(batchId, "DESHACER"));
        Callable<ImportBatchResponse> second = ConcurrentRace.asActor(directorId, () -> rollbackBatch.rollback(batchId, "DESHACER"));

        List<Outcome<ImportBatchResponse>> outcomes = ConcurrentRace.run(List.of(first, second));

        assertThat(outcomes).filteredOn(Outcome::succeeded).isNotEmpty();
        assertThat(outcomes).filteredOn(outcome -> !outcome.succeeded()).extracting(outcome -> outcome.failure().getClass().getSimpleName())
                .isSubsetOf("ImportBatchStateInvalidException", "ImportAlreadyRunningException", "ObjectOptimisticLockingFailureException");
        assertThat(jdbc.queryForObject("select status from import_batch where id = ?", String.class, batchId)).isEqualTo("ROLLED_BACK");
        assertThat(importedPeople()).isZero();
        assertThat(jdbc.queryForObject("select count(*) from import_batch_event where batch_id = ? and type = 'ROLLED_BACK'", Integer.class, batchId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from import_batch_event where batch_id = ? and type = 'ROLLBACK_BLOCKED'", Integer.class, batchId)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'DATA_IMPORT_ROLLED_BACK' and entity_id = ?", Integer.class, batchId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from import_created_entity where batch_id = ?", Integer.class, batchId)).isZero();
    }

    private int importedPeople() {
        return jdbc.queryForObject("select count(*) from person where dni in (?, ?)", Integer.class, String.valueOf(firstDni), String.valueOf(firstDni + 1));
    }
}

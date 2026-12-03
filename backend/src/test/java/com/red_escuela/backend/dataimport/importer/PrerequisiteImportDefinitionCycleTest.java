package com.red_escuela.backend.dataimport.importer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.red_escuela.backend.academicstructure.api.HistoricalProgramRecorder;
import com.red_escuela.backend.dataimport.entity.ImportRowError;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

class PrerequisiteImportDefinitionCycleTest {

    private final PrerequisiteImportDefinition definition = new PrerequisiteImportDefinition(mock(HistoricalProgramRecorder.class));

    private static Map<String, String> row(String program, String subject, String prerequisite) {
        return Map.of("programName", program, "subjectCode", subject, "prerequisiteCode", prerequisite);
    }

    @Test
    void threeSubjectCycleFlagsEveryRowOfTheCycleWithTheSameError() {
        List<Map<String, String>> rows = List.of(row("P", "A", "B"), row("P", "B", "C"), row("P", "C", "A"));

        Map<Integer, List<ImportRowError>> errors = definition.validateAcrossRows(rows);

        assertThat(errors).containsOnlyKeys(0, 1, 2);
        assertThat(errors.get(1)).singleElement().satisfies(error -> {
            assertThat(error.column()).isEqualTo("prerequisiteCode");
            assertThat(error.code()).isEqualTo("PREREQUISITE_CYCLE");
            assertThat(error.message()).isEqualTo("Las correlativas forman un ciclo");
        });
    }

    @Test
    void twoSubjectCycleFlagsBothRows() {
        List<Map<String, String>> rows = List.of(row("P", "A", "B"), row("P", "B", "A"));

        assertThat(definition.validateAcrossRows(rows)).containsOnlyKeys(0, 1);
    }

    @Test
    void rowsHangingFromACycleWithoutBeingPartOfItAreNotFlagged() {
        List<Map<String, String>> rows = List.of(row("P", "A", "B"), row("P", "B", "A"), row("P", "D", "A"),
                row("P", "B", "E"));

        assertThat(definition.validateAcrossRows(rows)).containsOnlyKeys(0, 1);
    }

    @Test
    void diamondWithoutCycleHasNoErrors() {
        List<Map<String, String>> rows = List.of(row("P", "A", "B"), row("P", "A", "C"), row("P", "B", "D"),
                row("P", "C", "D"));

        assertThat(definition.validateAcrossRows(rows)).isEmpty();
    }

    @Test
    void cycleInOneProgramDoesNotAffectAnotherProgramWithTheSameCodes() {
        List<Map<String, String>> rows = List.of(row("P", "A", "B"), row("P", "B", "A"), row("Q", "A", "B"));

        assertThat(definition.validateAcrossRows(rows)).containsOnlyKeys(0, 1);
    }

    @Test
    void selfReferenceIsLeftToTheFormatValidation() {
        assertThat(definition.validateAcrossRows(List.of(row("P", "A", "A")))).isEmpty();
    }

    @Test
    void duplicatedRowsOfACycleAreAllFlagged() {
        List<Map<String, String>> rows = List.of(row("P", "A", "B"), row("P", "B", "A"), row("P", "A", "B"));

        assertThat(definition.validateAcrossRows(rows)).containsOnlyKeys(0, 1, 2);
    }

    @Test
    void realisticCurriculumOfFortySubjectsHasNoErrors() {
        List<Map<String, String>> rows = new ArrayList<>();
        for (int i = 2; i < 40; i++) {
            rows.add(row("P", String.format("%04d", i), String.format("%04d", i - 1)));
            rows.add(row("P", String.format("%04d", i), String.format("%04d", i - 2)));
        }

        assertThat(definition.validateAcrossRows(rows)).isEmpty();
    }

    @Test
    @Timeout(5)
    void longChainOfFiftyThousandRowsIsValidatedInOnePass() {
        List<Map<String, String>> rows = new ArrayList<>();
        for (int i = 0; i < 50_000; i++) {
            rows.add(row("P", String.format("%05d", i), String.format("%05d", i + 1)));
        }

        assertThat(definition.validateAcrossRows(rows)).isEmpty();
    }

    @Test
    @Timeout(5)
    void longChainClosedIntoACycleFlagsEveryRowWithoutOverflowingTheStack() {
        List<Map<String, String>> rows = new ArrayList<>();
        int size = 20_000;
        for (int i = 0; i < size; i++) {
            rows.add(row("P", String.format("%05d", i), String.format("%05d", (i + 1) % size)));
        }

        assertThat(definition.validateAcrossRows(rows)).hasSize(size);
    }
}

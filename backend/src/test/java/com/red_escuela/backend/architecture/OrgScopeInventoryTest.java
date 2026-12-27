package com.red_escuela.backend.architecture;

import com.red_escuela.backend.architecture.OrgScopeInventoryScanner.Endpoint;
import com.red_escuela.backend.architecture.OrgScopeInventoryScanner.Entity;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class OrgScopeInventoryTest {

    private static final Path INVENTORY = Path.of("src/test/resources/security/org-scope-inventory.csv");
    private static final Path GAPS = Path.of("src/test/resources/security/org-scope-gaps.txt");
    private static final String HEADER = "endpoint,family,entity,today";
    private static final Set<String> TODAY_VALUES = Set.of("NONE", "ROLE", "LINK");

    record InventoryRow(String endpoint, String family, String entity, String today) {
    }

    record Gap(String kind, Path file, String regex, String description) {
    }

    @Test
    void everyScopedGetHasAnInventoryRow() {
        Set<String> missing = endpointsWithoutRow(OrgScopeInventoryScanner.scanGetEndpoints(), rowKeys(readInventory()));

        assertThat(missing).as("GET de personas, alumnos, inscripciones, comisiones o cobros sin fila en org-scope-inventory.csv").isEmpty();
    }

    @Test
    void everyInventoryRowMatchesAnExistingScopedGet() {
        Set<String> scoped = OrgScopeInventoryScanner.scanGetEndpoints().stream()
                .filter(endpoint -> !OrgScopeInventoryScanner.entitiesOf(endpoint).isEmpty())
                .map(Endpoint::key)
                .collect(Collectors.toCollection(TreeSet::new));
        Set<String> orphanRows = new TreeSet<>(rowKeys(readInventory()));
        orphanRows.removeAll(scoped);

        assertThat(orphanRows).as("fila del inventario sin GET que la justifique").isEmpty();
    }

    @Test
    void inventoryRowsAgreeWithTheScanner() {
        List<InventoryRow> rows = readInventory();
        List<String> disagreements = OrgScopeInventoryScanner.scanGetEndpoints().stream()
                .filter(endpoint -> !OrgScopeInventoryScanner.entitiesOf(endpoint).isEmpty())
                .filter(endpoint -> !agrees(endpoint, rows))
                .map(Endpoint::key)
                .toList();

        assertThat(disagreements).as("filas cuyo family o entity no coincide con lo que devuelve el endpoint").isEmpty();
        assertThat(rows).allSatisfy(row -> assertThat(TODAY_VALUES).contains(row.today()));
    }

    @Test
    void inventoryHasNoDuplicatedRows() {
        List<String> keys = readInventory().stream().map(InventoryRow::endpoint).toList();

        assertThat(keys).doesNotHaveDuplicates();
    }

    @Test
    void everyDeclaredGapIsStillTrue() {
        List<String> staleGaps = staleGaps(readGaps(), OrgScopeInventoryTest::readSource);

        assertThat(staleGaps).as("brecha que dejó de ser cierta: borrá su línea de org-scope-gaps.txt").isEmpty();
    }

    @Test
    void aStudentGetWithoutRowIsReportedAsMissing() {
        Endpoint sabotage = new Endpoint("/sabotage/students", "SabotageController", "list", Set.of("StudentSabotageResponse"), true);

        Set<String> missing = endpointsWithoutRow(List.of(sabotage), rowKeys(readInventory()));

        assertThat(missing).containsExactly("GET /sabotage/students");
    }

    @Test
    void aGetOfAnUnrelatedEntityNeedsNoRow() {
        Endpoint unrelated = new Endpoint("/holidays", "HolidayController", "list", Set.of("HolidayResponse"), true);

        Set<String> missing = endpointsWithoutRow(List.of(unrelated), rowKeys(readInventory()));

        assertThat(missing).isEmpty();
    }

    @Test
    void aGapWhoseNeedleAppearedIsReportedAsStale() {
        Gap gap = new Gap("NOT_CONTAINS", Path.of("ListStaffService.java"), "OrgScope", "sin alcance");

        List<String> stale = staleGaps(List.of(gap), path -> "class ListStaffService { OrgScope scope; }");

        assertThat(stale).hasSize(1);
    }

    @Test
    void aGapWhoseFileAppearedIsReportedAsStale() {
        Gap gap = new Gap("FILE_ABSENT", Path.of("src/test/resources/security/org-scope-gaps.txt"), "", "no existe");

        List<String> stale = staleGaps(List.of(gap), path -> "");

        assertThat(stale).hasSize(1);
    }

    private static Set<String> endpointsWithoutRow(List<Endpoint> endpoints, Set<String> rowKeys) {
        return endpoints.stream()
                .filter(endpoint -> !OrgScopeInventoryScanner.entitiesOf(endpoint).isEmpty())
                .map(Endpoint::key)
                .filter(key -> !rowKeys.contains(key))
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private static Set<String> rowKeys(List<InventoryRow> rows) {
        return rows.stream().map(InventoryRow::endpoint).collect(Collectors.toCollection(TreeSet::new));
    }

    private static boolean agrees(Endpoint endpoint, List<InventoryRow> rows) {
        Set<Entity> entities = OrgScopeInventoryScanner.entitiesOf(endpoint);
        String entity = entities.stream().map(item -> item.name().toLowerCase()).collect(Collectors.joining("+"));
        String family = entities.stream().map(Entity::family).distinct().sorted().collect(Collectors.joining("+"));
        return rows.stream().anyMatch(row -> row.endpoint().equals(endpoint.key())
                && row.entity().equals(entity) && row.family().equals(family));
    }

    private static List<String> staleGaps(List<Gap> gaps, Function<Path, String> sourceOf) {
        return gaps.stream().filter(gap -> !isStillTrue(gap, sourceOf)).map(Gap::description).toList();
    }

    private static boolean isStillTrue(Gap gap, Function<Path, String> sourceOf) {
        return switch (gap.kind()) {
            case "FILE_ABSENT" -> !Files.exists(gap.file());
            case "NOT_CONTAINS" -> !Pattern.compile(gap.regex()).matcher(sourceOf.apply(gap.file())).find();
            default -> throw new IllegalStateException("Tipo de brecha desconocido: " + gap.kind());
        };
    }

    private static List<InventoryRow> readInventory() {
        List<String> lines = readLines(INVENTORY);
        assertThat(lines.get(0)).isEqualTo(HEADER);
        return lines.stream().skip(1).filter(line -> !line.isBlank()).map(OrgScopeInventoryTest::parseRow).toList();
    }

    private static InventoryRow parseRow(String line) {
        String[] columns = line.split(",", -1);
        assertThat(columns).as(line).hasSize(4);
        return new InventoryRow(columns[0], columns[1], columns[2], columns[3]);
    }

    private static List<Gap> readGaps() {
        return readLines(GAPS).stream().filter(line -> !line.isBlank()).map(OrgScopeInventoryTest::parseGap).toList();
    }

    private static Gap parseGap(String line) {
        String[] columns = line.split("\\|", -1);
        assertThat(columns).as(line).hasSize(4);
        return new Gap(columns[0], Path.of(columns[1]), columns[2], columns[3]);
    }

    private static List<String> readLines(Path path) {
        try {
            return Files.readAllLines(path);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static String readSource(Path path) {
        try {
            return Files.readString(path);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

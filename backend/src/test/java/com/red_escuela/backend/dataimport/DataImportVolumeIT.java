package com.red_escuela.backend.dataimport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.platform.infrastructure.FeatureSnapshotHolder;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.NightlyTest;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@ActiveProfiles("test")
class DataImportVolumeIT extends AbstractIntegrationTest {
    private static final List<String> SIDE_EFFECT_TABLES = List.of("notification", "notification_delivery",
            "event_publication", "event_publication_attempt", "event_publication_dead_letter", "invoice", "payment",
            "current_account_entry", "late_fee_charge", "chargeback", "graduation_certificate");
    private static final String SIDE_EFFECT_TABLE_PATTERN = "notification|invoice|payment|collection_reminder|whatsapp_event|current_account|late_fee|chargeback|event_publication|outbox|mail|delivery|graduation_certificate";
    private static final Set<String> RETAINED_AFTER_ROLLBACK = Set.of("audit_log", "program", "subject", "program_subject", "curriculum_plan",
            "program_cohort", "term", "price", "price_version", "price_version_status_change", "program_year_billing_template",
            "closure_report_number_counter");
    private static final int VOLUME_STUDENTS = Integer.getInteger("import.volume.students", 10_000);
    private static final int VOLUME_SECTIONS = 20;
    private static final int STUDENTS_PER_ENROLLMENT_BATCH = Integer.getInteger("import.volume.slice", 2_500);
    private static final int GRADED_STUDENTS = Math.min(300, VOLUME_STUDENTS);
    private static final int GRADED_SECTIONS = 4;
    private static final int CLASSES_PER_SECTION = 8;
    private static final long UPLOAD_CAP_MS = 30_000;
    private static final long VALIDATE_CAP_MS = 120_000;
    private static final long COMMIT_CAP_MS_PER_ROW = 10;
    private static final long ROLLBACK_MIN_CAP_MS = 60_000;
    private static final long ROLLBACK_CAP_MS_PER_ROW = 25;
    private static final long TOTAL_CAP_MS = 45 * 60_000L;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private TransactionTemplate transactions;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private FeatureSnapshotHolder snapshotHolder;

    private Long directorId;
    private String suffix;
    private int year;

    @BeforeEach
    void prepare() {
        jdbc.update("update platform_feature set enabled = false, mode = 'OFF' where code = 'BILLING'");
        snapshotHolder.refresh();
        cleanImportTables();
        suffix = UUID.randomUUID().toString().substring(0, 8);
        year = 2015 + ThreadLocalRandom.current().nextInt(1, 5);
        transactions.executeWithoutResult(status -> {
            if (jdbc.queryForObject("select count(*) from institution", Integer.class) == 0) {
                Institution institution = new Institution();
                institution.setName("Instituto de prueba");
                entityManager.persist(institution);
                entityManager.flush();
            }
            directorId = persistDirector().getId();
        });
    }

    @AfterEach
    void restore() {
        cleanImportTables();
        jdbc.update("update platform_feature set enabled = true, mode = 'FULL' where code = 'BILLING'");
        snapshotHolder.refresh();
    }

    private void cleanImportTables() {
        jdbc.update("delete from import_created_entity");
        jdbc.update("delete from import_row");
        jdbc.update("delete from import_file");
        jdbc.update("delete from import_batch_event");
        jdbc.update("delete from import_batch");
    }

    @Test
    void aBatchWithEveryEntityTypeCreatesNoNotificationsInvoicesAccountEntriesOrOutboxEvents() throws Exception {
        long firstDni = ThreadLocalRandom.current().nextLong(10_000_000L, 90_000_000L);
        HistoricalDatasetCsv csv = new HistoricalDatasetCsv(suffix, "ZS", year, firstDni, 3, 2);
        String completedStudent = csv.studentDni(2);
        Map<String, Long> sideEffects = counts(SIDE_EFFECT_TABLES);
        long personsBefore = count("person");
        long batchId = createBatch();
        upload(batchId, "PERSONS", csv.persons());
        upload(batchId, "PROGRAMS", csv.programs());
        upload(batchId, "SUBJECTS", csv.subjects());
        upload(batchId, "CURRICULUM", csv.curriculum());
        upload(batchId, "PREREQUISITES", csv.prerequisites());
        upload(batchId, "TERMS", csv.termsWithAnnualCycle());
        upload(batchId, "SECTIONS", csv.sections());
        upload(batchId, "PROGRAM_ENROLLMENTS", HistoricalDatasetCsv.PROGRAM_ENROLLMENT_HEADER
                + "DNI," + csv.studentDni(0) + "," + csv.program() + "," + year + "-03-01,ENROLLED,,," + year + ",FIRST\n"
                + "DNI," + csv.studentDni(1) + "," + csv.program() + "," + year + "-03-01,ENROLLED,,," + year + ",FIRST\n"
                + "DNI," + completedStudent + "," + csv.program() + "," + year + "-03-01,COMPLETED," + year + "-12-10,," + year + ",FIRST\n");
        upload(batchId, "SECTION_ENROLLMENTS", csv.sectionEnrollments(0, 2));
        upload(batchId, "GRADE_ITEMS", HistoricalDatasetCsv.GRADE_HEADER
                + "DNI," + csv.studentDni(0) + "," + csv.sectionCode(0) + ",EXAM,1," + year + "-05-12,8\n"
                + "DNI," + csv.studentDni(1) + "," + csv.sectionCode(1) + ",TP,1," + year + "-06-02,\"7,50\"\n");
        upload(batchId, "ATTENDANCES", HistoricalDatasetCsv.ATTENDANCE_HEADER
                + "DNI," + csv.studentDni(0) + "," + csv.sectionCode(0) + "," + year + "-03-18,PRESENT\n"
                + "DNI," + csv.studentDni(1) + "," + csv.sectionCode(1) + "," + year + "-03-25,ABSENT\n");
        upload(batchId, "GRADUATIONS", HistoricalDatasetCsv.GRADUATION_HEADER
                + "DNI," + completedStudent + "," + csv.program() + "," + year + "-12-10,REG-" + suffix + ",T-1\n");

        validate(batchId).andExpect(jsonPath("$.status").value("VALIDATED"));
        assertThat(counts(SIDE_EFFECT_TABLES)).isEqualTo(sideEffects);
        commit(batchId).andExpect(jsonPath("$.status").value("COMMITTED"));

        assertThat(count("person")).isEqualTo(personsBefore + 4);
        assertThat(jdbc.queryForObject("select count(*) from import_created_entity where batch_id = ?", Integer.class, batchId)).isGreaterThan(20);
        assertThat(jdbc.queryForObject("select count(distinct entity_type) from import_created_entity where batch_id = ?", Integer.class, batchId)).isEqualTo(12);
        assertThat(jdbc.queryForObject("select count(*) from graduation_request where registry_number = ?", Integer.class, "REG-" + suffix)).isEqualTo(1);
        assertThat(counts(SIDE_EFFECT_TABLES)).isEqualTo(sideEffects);

        postWithConfirmation(batchId, "rollback", "DESHACER").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ROLLED_BACK"));
        assertThat(count("person")).isEqualTo(personsBefore);
        assertThat(counts(SIDE_EFFECT_TABLES)).isEqualTo(sideEffects);
    }

    @NightlyTest(reason = "Importa 10.000 personas y 200.000 cursadas con notas y asistencias por HTTP real y mide tiempo y memoria; no se puede partir sin perder la medición de volumen")
    @Test
    void tenThousandPeopleAndTwoHundredThousandSectionEnrollmentsImportWithoutSideEffectsAndRollBack() throws Exception {
        long firstDni = ThreadLocalRandom.current().nextLong(10_000_000L, 60_000_000L);
        HistoricalDatasetCsv csv = new HistoricalDatasetCsv(suffix, "ZV", year, firstDni, VOLUME_STUDENTS, VOLUME_SECTIONS);
        List<String> sideEffectTables = sideEffectTables();
        Map<String, Long> sideEffects = counts(sideEffectTables);
        Map<String, Long> everything = counts(importableTables());
        long personsBefore = count("person");
        long sectionEnrollmentsBefore = count("subject_section_enrollment");
        PeakHeap heap = PeakHeap.start();
        long startedAt = System.nanoTime();
        long committedRows = 0;
        List<Long> batches = new ArrayList<>();

        long baseBatch = createBatch();
        batches.add(baseBatch);
        PeakHeap baseHeap = PeakHeap.start();
        timed("base upload", UPLOAD_CAP_MS, () -> {
            upload(baseBatch, "PERSONS", csv.persons());
            upload(baseBatch, "PROGRAMS", csv.programs());
            upload(baseBatch, "SUBJECTS", csv.subjects());
            upload(baseBatch, "CURRICULUM", csv.curriculum());
            upload(baseBatch, "TERMS", csv.termsWithAnnualCycle());
            upload(baseBatch, "SECTIONS", csv.sections());
            upload(baseBatch, "PROGRAM_ENROLLMENTS", csv.programEnrollments());
        });
        timed("base validate", VALIDATE_CAP_MS, () -> validate(baseBatch).andExpect(jsonPath("$.status").value("VALIDATED")));
        long baseRows = committedCapacity(baseBatch);
        timed("base commit", baseRows * COMMIT_CAP_MS_PER_ROW, () -> commit(baseBatch).andExpect(jsonPath("$.status").value("COMMITTED")));
        committedRows += baseRows;
        System.out.println("VOLUME peak heap MB base: " + baseHeap.stopAndReadMegabytes());
        assertThat(count("person")).isEqualTo(personsBefore + VOLUME_STUDENTS + 1);

        for (int first = 0; first < VOLUME_STUDENTS; first += STUDENTS_PER_ENROLLMENT_BATCH) {
            int from = first;
            int slice = Math.min(STUDENTS_PER_ENROLLMENT_BATCH, VOLUME_STUDENTS - first);
            long batchId = createBatch();
            batches.add(batchId);
            String label = "section enrollments from student " + from;
            PeakHeap batchHeap = PeakHeap.start();
            timed(label + " upload", UPLOAD_CAP_MS, () -> upload(batchId, "SECTION_ENROLLMENTS", csv.mixedSectionEnrollments(from, slice)));
            timed(label + " validate", VALIDATE_CAP_MS, () -> validate(batchId).andExpect(jsonPath("$.status").value("VALIDATED")));
            long rows = committedCapacity(batchId);
            assertThat(rows).isEqualTo((long) slice * VOLUME_SECTIONS);
            timed(label + " commit", rows * COMMIT_CAP_MS_PER_ROW, () -> commit(batchId).andExpect(jsonPath("$.status").value("COMMITTED")));
            committedRows += rows;
            System.out.println("VOLUME peak heap MB " + label + ": " + batchHeap.stopAndReadMegabytes());
        }

        for (String type : List.of("GRADE_ITEMS", "ATTENDANCES")) {
            String csvText = type.equals("GRADE_ITEMS") ? csv.gradeItems(0, GRADED_STUDENTS, GRADED_SECTIONS)
                    : csv.attendances(0, GRADED_STUDENTS, GRADED_SECTIONS, CLASSES_PER_SECTION);
            long batchId = createBatch();
            batches.add(batchId);
            PeakHeap typeHeap = PeakHeap.start();
            timed(type + " upload", UPLOAD_CAP_MS, () -> upload(batchId, type, csvText));
            timed(type + " validate", VALIDATE_CAP_MS, () -> validate(batchId).andExpect(jsonPath("$.status").value("VALIDATED")));
            long rows = committedCapacity(batchId);
            assertThat(rows).isGreaterThan(GRADED_STUDENTS);
            System.out.println("VOLUME " + type + " rows: " + rows);
            timed(type + " commit", rows * COMMIT_CAP_MS_PER_ROW, () -> commit(batchId).andExpect(jsonPath("$.status").value("COMMITTED")));
            committedRows += rows;
            System.out.println("VOLUME peak heap MB " + type + ": " + typeHeap.stopAndReadMegabytes());
        }

        assertThat(count("subject_section_enrollment")).isEqualTo(sectionEnrollmentsBefore + (long) VOLUME_STUDENTS * VOLUME_SECTIONS);
        assertThat(jdbc.queryForObject("select count(*) from import_row where status = 'COMMITTED' and batch_id in ("
                + batches.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(",")) + ")", Long.class)).isEqualTo(committedRows);
        assertThat(counts(sideEffectTables)).isEqualTo(sideEffects);
        System.out.println("VOLUME committed rows: " + committedRows);

        for (int i = batches.size() - 1; i >= 0; i--) {
            long batchId = batches.get(i);
            long rows = jdbc.queryForObject("select count(*) from import_row where batch_id = ? and status = 'COMMITTED'", Long.class, batchId);
            timed("rollback batch " + batchId + " rows " + rows, Math.max(ROLLBACK_MIN_CAP_MS, rows * ROLLBACK_CAP_MS_PER_ROW), () -> postWithConfirmation(batchId, "rollback", "DESHACER").andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("ROLLED_BACK")));
        }
        assertThat(count("person")).isEqualTo(personsBefore);
        assertThat(count("subject_section_enrollment")).isEqualTo(sectionEnrollmentsBefore);
        assertThat(counts(sideEffectTables)).isEqualTo(sideEffects);
        Map<String, Long> afterRollback = counts(importableTables());
        Set<String> changed = new java.util.TreeSet<>();
        afterRollback.forEach((table, rows) -> {
            if (!rows.equals(everything.get(table))) {
                changed.add(table);
            }
        });
        assertThat(changed).isSubsetOf(RETAINED_AFTER_ROLLBACK);
        long totalMs = (System.nanoTime() - startedAt) / 1_000_000;
        System.out.println("VOLUME total: " + totalMs + " ms; peak heap MB: " + heap.stopAndReadMegabytes());
        assertThat(totalMs).isLessThan(TOTAL_CAP_MS);
    }

    private long committedCapacity(long batchId) {
        return jdbc.queryForObject("select count(*) from import_row where batch_id = ? and status = 'VALID'", Long.class, batchId);
    }

    private List<String> sideEffectTables() {
        return publicTables().stream().filter(table -> table.matches(".*(" + SIDE_EFFECT_TABLE_PATTERN + ").*")).toList();
    }

    private List<String> importableTables() {
        return publicTables().stream().filter(table -> !table.startsWith("import_")).toList();
    }

    private List<String> publicTables() {
        return jdbc.queryForList("select table_name from information_schema.tables where table_schema = 'public' and table_type = 'BASE TABLE' order by table_name", String.class);
    }

    private interface Step {
        void run() throws Exception;
    }

    private static void timed(String label, long capMs, Step step) throws Exception {
        long start = System.nanoTime();
        step.run();
        long elapsedMs = (System.nanoTime() - start) / 1_000_000;
        System.out.println("VOLUME " + label + ": " + elapsedMs + " ms (cap " + capMs + " ms)");
        assertThat(elapsedMs).as(label).isLessThan(capMs);
    }

    private static final class PeakHeap {
        private final AtomicLong peakBytes = new AtomicLong();
        private final ScheduledExecutorService sampler = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task);
            thread.setDaemon(true);
            return thread;
        });

        static PeakHeap start() {
            PeakHeap heap = new PeakHeap();
            Runtime runtime = Runtime.getRuntime();
            heap.sampler.scheduleAtFixedRate(() -> heap.peakBytes.accumulateAndGet(runtime.totalMemory() - runtime.freeMemory(), Math::max),
                    0, 100, TimeUnit.MILLISECONDS);
            return heap;
        }

        long stopAndReadMegabytes() {
            sampler.shutdownNow();
            return peakBytes.get() / (1024 * 1024);
        }
    }

    private String directorToken() {
        return transactions.execute(status -> jwtService.generateAccessToken(entityManager.find(Person.class, directorId)));
    }

    private ResultActions validate(long batchId) throws Exception {
        ResultActions result = mockMvc.perform(post("/data-imports/" + batchId + "/validate").header("Authorization", "Bearer " + directorToken()))
                .andExpect(status().isOk());
        List<String> failures = jdbc.queryForList("select entity_type || ' ' || natural_key || ' ' || errors::text from import_row where batch_id = ? and status in ('ERROR', 'CONFLICT') limit 5",
                String.class, batchId);
        assertThat(failures).as("rows rejected in validation of batch " + batchId).isEmpty();
        return result;
    }

    private ResultActions commit(long batchId) throws Exception {
        return mockMvc.perform(post("/data-imports/" + batchId + "/commit").header("Authorization", "Bearer " + directorToken())
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isOk());
    }

    private ResultActions postWithConfirmation(long batchId, String action, String word) throws Exception {
        return mockMvc.perform(post("/data-imports/" + batchId + "/" + action).header("Authorization", "Bearer " + directorToken())
                .contentType(MediaType.APPLICATION_JSON).content("{\"confirmation\":\"" + word + "\"}"));
    }

    private long createBatch() throws Exception {
        MvcResult result = mockMvc.perform(post("/data-imports").header("Authorization", "Bearer " + directorToken())
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Volumen\"}"))
                .andExpect(status().isCreated()).andReturn();
        return com.jayway.jsonpath.JsonPath.parse(result.getResponse().getContentAsString()).read("$.id", Long.class);
    }

    private void upload(long batchId, String type, String csv) throws Exception {
        mockMvc.perform(multipart("/data-imports/" + batchId + "/files/" + type)
                .file(new MockMultipartFile("file", type + ".csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8)))
                .header("Authorization", "Bearer " + directorToken())).andExpect(status().isOk());
    }

    private long count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Long.class);
    }

    private Map<String, Long> counts(List<String> tables) {
        Map<String, Long> counts = new TreeMap<>();
        tables.forEach(table -> counts.put(table, count(table)));
        return counts;
    }

    private Person persistDirector() {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String unique = UUID.randomUUID().toString();
        person.setName("Persona");
        person.setLastname(unique);
        person.setDni(unique.substring(0, 12));
        person.setUsername("dataimport." + unique);
        person.setEmail("dataimport." + unique + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName("DIRECTOR").orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }
}

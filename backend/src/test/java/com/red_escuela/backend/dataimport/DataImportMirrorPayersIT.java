package com.red_escuela.backend.dataimport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@ActiveProfiles("test")
@Tag("D-564")
class DataImportMirrorPayersIT extends AbstractIntegrationTest {
    private static final String PERSON_HEADER = "documentType,dni,firstName,lastName,role,sex,birthDate,email,phone,nationality,street,city,province,postalCode,legacyFile,registeredAt,status,withdrawalDate,guardianFirstName,guardianLastName,guardianDocumentType,guardianDni,guardianRelationship,guardianPhone,guardianEmail,emergencyContactFirstName,emergencyContactLastName,emergencyContactRelationship,emergencyContactPhone\n";
    private static final String ENROLLMENT_HEADER = "documentType,dni,programName,enrollmentDate,status,completionDate,withdrawalDate,cohortYear,intake\n";
    private static final String MIRROR_HEADER = "dni,carrera,pagaPorFuera\n";
    private static final List<String> SIDE_EFFECT_TABLES = List.of("notification", "notification_delivery",
            "event_publication", "invoice", "payment", "current_account_entry", "credit_note", "student_current_account");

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

    private String directorToken;
    private String suffix;
    private String program;
    private String studentDni;
    private String otherDni;
    private int year;

    @BeforeEach
    void prepare() {
        jdbc.update("update platform_feature set enabled = false, mode = 'OFF' where code = 'BILLING'");
        snapshotHolder.refresh();
        cleanImportTables();
        suffix = UUID.randomUUID().toString().substring(0, 8);
        program = "Tecnicatura " + suffix;
        studentDni = uniqueDni();
        otherDni = uniqueDni();
        year = 2015 + ThreadLocalRandom.current().nextInt(1, 5);
        transactions.executeWithoutResult(status -> {
            if (jdbc.queryForObject("select count(*) from institution", Integer.class) == 0) {
                Institution institution = new Institution();
                institution.setName("Instituto de prueba");
                entityManager.persist(institution);
                entityManager.flush();
            }
            directorToken = jwtService.generateAccessToken(persistDirector());
        });
    }

    @AfterEach
    void restore() {
        cleanImportTables();
        jdbc.update("update platform_feature set enabled = true, mode = 'FULL' where code = 'BILLING'");
        snapshotHolder.refresh();
    }

    private void useBillingMode(String mode) {
        jdbc.update("update platform_feature set enabled = ?, mode = ? where code = 'BILLING'", !mode.equals("OFF"), mode);
        snapshotHolder.refresh();
    }

    private void cleanImportTables() {
        jdbc.update("delete from mirror_external_payer");
        jdbc.update("delete from import_created_entity");
        jdbc.update("delete from import_row");
        jdbc.update("delete from import_file");
        jdbc.update("delete from import_batch_event");
        jdbc.update("delete from import_batch");
    }

    @Test
    void marksImportedWithBillingOffAreAuditedMoveNoMoneyAndAreEndedNotDeletedOnRollback() throws Exception {
        long people = createBatch();
        uploadStudentAndEnrollment(people);
        validate(people).andExpect(jsonPath("$.status").value("VALIDATED"));
        commit(people).andExpect(jsonPath("$.status").value("COMMITTED"));
        Map<String, Long> sideEffects = counts(SIDE_EFFECT_TABLES);
        long batchId = createBatch();
        upload(batchId, "MIRROR_PAYERS", MIRROR_HEADER + studentDni + "," + program + ",SI\n" + studentDni + ",,SI\n" + otherDni + ",,NO\n");

        validate(batchId);
        assertThat(rowStatuses(batchId, "MIRROR_PAYERS")).containsExactly("VALID", "VALID", "CONFLICT");
        assertThat(count("mirror_external_payer")).isZero();
        commit(batchId, "{\"onlyValidRows\":true}").andExpect(jsonPath("$.status").value("COMMITTED"));

        assertThat(jdbc.queryForObject("select count(*) from mirror_external_payer where ended_at is null and marked_by_id is not null", Integer.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("select count(*) from mirror_external_payer where program_enrollment_id is not null", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'MIRROR_EXTERNAL_PAYER_MARKED' and before_value = 'NOT_MARKED' and after_value = 'MARKED' and actor_person_id is not null and entity_id in (select id from mirror_external_payer)", Integer.class)).isEqualTo(2);
        assertThat(counts(SIDE_EFFECT_TABLES)).isEqualTo(sideEffects);

        postWithConfirmation(batchId, "rollback", "DESHACER").andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ROLLED_BACK"));

        assertThat(count("mirror_external_payer")).isEqualTo(2);
        assertThat(jdbc.queryForObject("select count(*) from mirror_external_payer where ended_at is null", Integer.class)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'MIRROR_EXTERNAL_PAYER_UNMARKED' and before_value = 'MARKED' and after_value = 'NOT_MARKED' and entity_id in (select id from mirror_external_payer)", Integer.class)).isEqualTo(2);
        assertThat(counts(SIDE_EFFECT_TABLES)).isEqualTo(sideEffects);
    }

    @Test
    void theBatchCannotBeCreatedWhileBillingIsNotOff() throws Exception {
        for (String mode : List.of("MIRROR", "FULL")) {
            useBillingMode(mode);
            mockMvc.perform(post("/data-imports").header("Authorization", "Bearer " + directorToken)
                    .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Pagan por fuera\"}"))
                    .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("BILLING_MODE_NOT_OFF"));
        }
        assertThat(count("mirror_external_payer")).isZero();
    }

    @Test
    void invalidRowsAndAlreadyMarkedStudentsAreReportedPerRow() throws Exception {
        long people = createBatch();
        uploadStudentAndEnrollment(people);
        validate(people);
        commit(people).andExpect(jsonPath("$.status").value("COMMITTED"));
        long first = createBatch();
        upload(first, "MIRROR_PAYERS", MIRROR_HEADER + studentDni + ",,SI\n");
        validate(first);
        commit(first).andExpect(jsonPath("$.status").value("COMMITTED"));

        long second = createBatch();
        upload(second, "MIRROR_PAYERS", MIRROR_HEADER + studentDni + ",,SI\n" + uniqueDni() + ",,SI\n" + studentDni + ",Otra carrera " + suffix + ",SI\n"
                + otherDni + ",,QUIZAS\n" + uniqueDni() + ",,\n" + otherDni + "," + program + ",SI\n" + otherDni + "," + program + ",SI\n");
        validate(second);

        assertThat(rowStatuses(second, "MIRROR_PAYERS")).startsWith("UNCHANGED", "ERROR", "ERROR", "ERROR", "ERROR");
        assertThat(rowCodes(second, "MIRROR_PAYERS")).contains("STUDENT_NOT_FOUND", "PROGRAM_ENROLLMENT_NOT_FOUND", "PAGA_POR_FUERA_INVALID",
                "PAGA_POR_FUERA_REQUIRED", "MIRRORPAYER_DUPLICATED_IN_FILE");
        assertThat(count("mirror_external_payer")).isEqualTo(1);
    }

    private void uploadStudentAndEnrollment(long batchId) throws Exception {
        upload(batchId, "PERSONS", PERSON_HEADER
                + "DNI," + studentDni + ",Ana,Pérez,STUDENT,F,1990-01-01,ana." + suffix + "@example.com,3512345678,Argentina,Av. Colón 1,Córdoba,Córdoba,5000,," + year + "-03-01,ACTIVE,,,,,,,,,,,,\n"
                + "DNI," + otherDni + ",Luis,Gómez,STUDENT,M,1991-01-01,luis." + suffix + "@example.com,3512345679,Argentina,Av. Colón 2,Córdoba,Córdoba,5000,," + year + "-03-01,ACTIVE,,,,,,,,,,,,\n");
        upload(batchId, "PROGRAMS", "programName,level,totalYears,totalCreditsRequired,totalHours,teachingMode,status,listPrice,listEnrollmentFee,currency,graduationProfile\n"
                + program + ",UNDERGRADUATE,3,120,1800,IN_PERSON,ACTIVE,85000,40000,ARS,\n");
        upload(batchId, "TERMS", "year,termType,description,startDate,endDate,programName\n"
                + year + ",ANNUAL,Anual," + year + "-03-01,15/12/" + year + "," + program + "\n");
        upload(batchId, "PROGRAM_ENROLLMENTS", ENROLLMENT_HEADER
                + "DNI," + studentDni + "," + program + "," + year + "-03-01,ENROLLED,,," + year + ",FIRST\n");
    }

    private long count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Long.class);
    }

    private org.springframework.test.web.servlet.ResultActions validate(long batchId) throws Exception {
        return mockMvc.perform(post("/data-imports/" + batchId + "/validate").header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk());
    }

    private org.springframework.test.web.servlet.ResultActions commit(long batchId) throws Exception {
        return commit(batchId, "{}");
    }

    private org.springframework.test.web.servlet.ResultActions commit(long batchId, String body) throws Exception {
        return mockMvc.perform(post("/data-imports/" + batchId + "/commit").header("Authorization", "Bearer " + directorToken)
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
    }

    private org.springframework.test.web.servlet.ResultActions postWithConfirmation(long batchId, String action, String word) throws Exception {
        return mockMvc.perform(post("/data-imports/" + batchId + "/" + action).header("Authorization", "Bearer " + directorToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"confirmation\":\"" + word + "\"}"));
    }

    private long createBatch() throws Exception {
        MvcResult result = mockMvc.perform(post("/data-imports").header("Authorization", "Bearer " + directorToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Pagan por fuera\"}"))
                .andExpect(status().isCreated()).andReturn();
        return com.jayway.jsonpath.JsonPath.parse(result.getResponse().getContentAsString()).read("$.id", Long.class);
    }

    private void upload(long batchId, String type, String csv) throws Exception {
        mockMvc.perform(multipart("/data-imports/" + batchId + "/files/" + type)
                .file(new MockMultipartFile("file", type + ".csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8)))
                .header("Authorization", "Bearer " + directorToken)).andExpect(status().isOk());
    }

    private List<String> rowStatuses(long batchId, String type) {
        return jdbc.queryForList("select status from import_row where batch_id = ? and entity_type = ? order by row_number", String.class, batchId, type);
    }

    private List<String> rowCodes(long batchId, String type) {
        return jdbc.queryForList("select jsonb_array_elements(errors)->>'code' from import_row where batch_id = ? and entity_type = ?", String.class, batchId, type);
    }

    private Map<String, Long> counts(List<String> tables) {
        Map<String, Long> counts = new java.util.TreeMap<>();
        tables.forEach(table -> counts.put(table, count(table)));
        return counts;
    }

    private static String uniqueDni() {
        return String.valueOf(ThreadLocalRandom.current().nextLong(10_000_000L, 99_999_999L));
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

package com.red_escuela.backend.dataimport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.api.ProgramProgressReader;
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
class DataImportHistoryIT extends AbstractIntegrationTest {
    private static final String PERSON_HEADER = "documentType,dni,firstName,lastName,role,sex,birthDate,email,phone,nationality,street,city,province,postalCode,legacyFile,registeredAt,status,withdrawalDate,guardianFirstName,guardianLastName,guardianDocumentType,guardianDni,guardianRelationship,guardianPhone,guardianEmail,emergencyContactFirstName,emergencyContactLastName,emergencyContactRelationship,emergencyContactPhone\n";
    private static final List<String> SIDE_EFFECT_TABLES = List.of("notification", "notification_delivery",
            "event_publication", "invoice", "payment", "current_account_entry");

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
    @Autowired
    private ProgramProgressReader progressReader;

    private String directorToken;
    private String suffix;

    @BeforeEach
    void prepare() {
        jdbc.update("update platform_feature set enabled = false, mode = 'OFF' where code = 'BILLING'");
        snapshotHolder.refresh();
        cleanImportTables();
        suffix = UUID.randomUUID().toString().substring(0, 8);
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

    private void cleanImportTables() {
        jdbc.update("delete from import_created_entity");
        jdbc.update("delete from import_row");
        jdbc.update("delete from import_file");
        jdbc.update("delete from import_batch_event");
        jdbc.update("delete from import_batch");
    }

    @Test
    void importsCyclesSectionsEnrollmentsAndCoursesFeedingProgressAndClosureWithoutSideEffects() throws Exception {
        String program = "Tecnicatura " + suffix;
        String subject = "H" + suffix.substring(0, 3);
        String section = "SEC-" + suffix;
        String studentDni = uniqueDni();
        String teacherDni = uniqueDni();
        int year = 2015 + ThreadLocalRandom.current().nextInt(1, 5) ;
        Map<String, Long> before = sideEffectCounts();
        long batchId = createBatch();
        upload(batchId, "PERSONS", PERSON_HEADER
                + "DNI," + studentDni + ",Ana,Pérez,STUDENT,F,1990-01-01,ana." + suffix + "@example.com,3512345678,Argentina,Av. Colón 1,Córdoba,Córdoba,5000,," + year + "-03-01,ACTIVE,,,,,,,,,,,,\n"
                + "DNI," + teacherDni + ",Marta,Ríos,INSTRUCTOR,F,1978-11-30,marta." + suffix + "@example.com,3511112233,Argentina,Belgrano 77,Carlos Paz,Córdoba,5152,,,ACTIVE,,,,,,,,,,,,\n");
        upload(batchId, "PROGRAMS", "programName,level,totalYears,totalCreditsRequired,totalHours,teachingMode,status,listPrice,listEnrollmentFee,currency,graduationProfile\n"
                + program + ",UNDERGRADUATE,3,120,1800,IN_PERSON,ACTIVE,85000,40000,ARS,\n");
        upload(batchId, "SUBJECTS", "subjectCode,name,weeklyHours,gradeMode,maxFinalExamAttempts,status\n"
                + subject + ",Materia " + suffix + ",4,NUMERIC,3,ACTIVE\n");
        upload(batchId, "CURRICULUM", "programName,subjectCode,curricularYear,curricularTerm,credits,category,recurrence,sortOrder\n"
                + program + "," + subject + ",1,FIRST,6,MANDATORY,PROMOTIONAL,1\n");
        upload(batchId, "TERMS", "year,termType,description,startDate,endDate,programName\n"
                + year + ",FIRST_SEMESTER,Primer cuatrimestre," + year + "-03-15,15/07/" + year + "," + program + "\n"
                + year + ",ANNUAL,Anual," + year + "-03-01,15/12/" + year + "," + program + "\n");
        upload(batchId, "SECTIONS", "sectionCode,subjectCode,year,termType,name,shift,instructorDni,closedOn,actaNumber,actaBook,actaFolio,programName\n"
                + section + "," + subject + "," + year + ",FIRST_SEMESTER,Comisión A,MORNING," + teacherDni + "," + year + "-07-20,,Libro 7,Folio 45,\n");
        upload(batchId, "PROGRAM_ENROLLMENTS", "documentType,dni,programName,enrollmentDate,status,completionDate,withdrawalDate,cohortYear,intake\n"
                + "DNI," + studentDni + "," + program + "," + year + "-03-01,ENROLLED,,," + year + ",FIRST\n");
        upload(batchId, "SECTION_ENROLLMENTS", "documentType,dni,programName,sectionCode,attemptNumber,status,finalScore,finalGradeType,finalDate\n"
                + "DNI," + studentDni + "," + program + "," + section + ",1,APPROVED,\"8,50\",PROMOTION," + year + "-07-20\n");

        mockMvc.perform(post("/data-imports/" + batchId + "/validate").header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("VALIDATED"));
        assertThat(jdbc.queryForObject("select count(*) from subject_section where code = ?", Integer.class, section)).isZero();
        assertThat(sideEffectCounts()).isEqualTo(before);

        mockMvc.perform(post("/data-imports/" + batchId + "/commit").header("Authorization", "Bearer " + directorToken)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMMITTED"));

        assertThat(jdbc.queryForObject("select count(*) from program_enrollment where entry_year = ?", Integer.class, year)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from academic_offering_cycle c join program p on p.id = c.program_id where p.name = ? and c.status = 'CLOSED'",
                Integer.class, program)).isEqualTo(2);
        assertThat(jdbc.queryForObject("select t.status from term t join subject_section s on s.term_id = t.id where s.code = ?",
                String.class, section)).isEqualTo("INACTIVE");
        assertThat(jdbc.queryForObject("select count(*) from subject_section_instructor i join subject_section s on s.id = i.program_section_id where s.code = ?",
                Integer.class, section)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from commission_closure c join subject_section s on s.id = c.section_id where s.code = ? and c.status = 'CLOSED' and c.book = 'Libro 7' and c.report_number is not null",
                Integer.class, section)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from commission_closure_student cs join commission_closure c on c.id = cs.closure_id join subject_section s on s.id = c.section_id where s.code = ? and cs.final_condition = 'PROMOTES' and cs.promotion_grade = 8.50",
                Integer.class, section)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from subject_section_enrollment e join subject_section s on s.id = e.program_section_id where s.code = ? and e.status = 'APPROVED' and e.final_score_date = ?::date",
                Integer.class, section, year + "-07-20")).isEqualTo(1);
        Long programEnrollmentId = jdbc.queryForObject("select pe.id from program_enrollment pe join program p on p.id = pe.program_id where p.name = ?", Long.class, program);
        List<?> approved = transactions.execute(status -> progressReader.listApprovedSubjects(programEnrollmentId));
        assertThat(approved).hasSize(1);
        assertThat(sideEffectCounts()).isEqualTo(before);
    }

    @Test
    void freeSubjectIsStoredAsFailedWithObservationAndLegacyFileIsKept() throws Exception {
        String program = "Tecnicatura " + suffix;
        String subject = "L" + suffix.substring(0, 3);
        String section = "LIB-" + suffix;
        String studentDni = uniqueDni();
        int year = 2011;
        long batchId = createBatch();
        upload(batchId, "PERSONS", PERSON_HEADER
                + "DNI," + studentDni + ",Ana,Pérez,STUDENT,F,1990-01-01,ana." + suffix + "@example.com,3512345678,Argentina,Av. Colón 1,Córdoba,Córdoba,5000,L-4471," + year + "-03-01,ACTIVE,,,,,,,,,,,,\n");
        upload(batchId, "PROGRAMS", "programName,level,totalYears,totalCreditsRequired,totalHours,teachingMode,status,listPrice,listEnrollmentFee,currency,graduationProfile\n"
                + program + ",UNDERGRADUATE,3,120,1800,IN_PERSON,ACTIVE,85000,40000,ARS,\n");
        upload(batchId, "SUBJECTS", "subjectCode,name,weeklyHours,gradeMode,maxFinalExamAttempts,status\n"
                + subject + ",Materia " + suffix + ",4,NUMERIC,3,ACTIVE\n");
        upload(batchId, "CURRICULUM", "programName,subjectCode,curricularYear,curricularTerm,credits,category,recurrence,sortOrder\n"
                + program + "," + subject + ",1,FIRST,6,MANDATORY,PROMOTIONAL,1\n");
        upload(batchId, "TERMS", "year,termType,description,startDate,endDate,programName\n"
                + year + ",FIRST_SEMESTER,Primer cuatrimestre," + year + "-03-15,15/07/" + year + "," + program + "\n"
                + year + ",ANNUAL,Anual," + year + "-03-01,15/12/" + year + "," + program + "\n");
        upload(batchId, "SECTIONS", "sectionCode,subjectCode,year,termType,name,shift,instructorDni,closedOn,actaNumber,actaBook,actaFolio,programName\n"
                + section + "," + subject + "," + year + ",FIRST_SEMESTER,Comisión A,MORNING,," + year + "-07-20,,Libro 7,Folio 45,\n");
        upload(batchId, "PROGRAM_ENROLLMENTS", "documentType,dni,programName,enrollmentDate,status,completionDate,withdrawalDate,cohortYear,intake\n"
                + "DNI," + studentDni + "," + program + "," + year + "-03-01,ENROLLED,,," + year + ",FIRST\n");
        upload(batchId, "SECTION_ENROLLMENTS", "documentType,dni,programName,sectionCode,attemptNumber,status,finalScore,finalGradeType,finalDate\n"
                + "DNI," + studentDni + "," + program + "," + section + ",1,FREE,,,\n");

        mockMvc.perform(post("/data-imports/" + batchId + "/validate").header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("VALIDATED"));
        mockMvc.perform(post("/data-imports/" + batchId + "/commit").header("Authorization", "Bearer " + directorToken)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMMITTED"));

        assertThat(jdbc.queryForObject("select legacy_file from person where dni = ?", String.class, studentDni)).isEqualTo("L-4471");
        Map<String, Object> enrollment = jdbc.queryForMap("select e.status, e.final_score, e.observation from subject_section_enrollment e join subject_section s on s.id = e.program_section_id where s.code = ?", section);
        assertThat(enrollment.get("status")).isEqualTo("FAILED");
        assertThat(enrollment.get("final_score")).isNull();
        assertThat(enrollment.get("observation")).isEqualTo("Libre en el sistema anterior");
        assertThat(jdbc.queryForObject("select count(*) from commission_closure_student cs join commission_closure c on c.id = cs.closure_id join subject_section s on s.id = c.section_id where s.code = ? and cs.final_condition = 'FAILED'",
                Integer.class, section)).isEqualTo(1);
    }

    @Test
    void freeSubjectWithAGradeIsRejected() throws Exception {
        String studentDni = uniqueDni();
        long batchId = createBatch();
        upload(batchId, "SECTION_ENROLLMENTS", "documentType,dni,programName,sectionCode,attemptNumber,status,finalScore,finalGradeType,finalDate\n"
                + "DNI," + studentDni + ",Programa X,SEC-X,1,FREE,5,FINAL_EXAM,2020-07-20\n");

        mockMvc.perform(post("/data-imports/" + batchId + "/validate").header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("VALIDATION_FAILED"));
        mockMvc.perform(get("/data-imports/" + batchId + "/errors").header("Authorization", "Bearer " + directorToken))
                .andExpect(jsonPath("$.items[?(@.code == 'FINAL_SCORE_NOT_ALLOWED')]").isNotEmpty());
    }

    @Test
    void sectionPointingToAnUnknownCycleAndEnrollmentWithoutStudentAreReported() throws Exception {
        long batchId = createBatch();
        upload(batchId, "SECTIONS", "sectionCode,subjectCode,year,termType,name,shift,instructorDni,closedOn,actaNumber,actaBook,actaFolio,programName\n"
                + "X-" + suffix + ",ZZZ9,2009,FIRST_SEMESTER,Comisión A,,,2009-07-20,,,,\n");
        upload(batchId, "SECTION_ENROLLMENTS", "documentType,dni,programName,sectionCode,attemptNumber,status,finalScore,finalGradeType,finalDate\n"
                + "DNI,12345678,Carrera " + suffix + ",X-" + suffix + ",1,APPROVED,,,\n");

        mockMvc.perform(post("/data-imports/" + batchId + "/validate").header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("VALIDATION_FAILED"));

        assertThat(jdbc.queryForList("select jsonb_array_elements(errors)->>'code' from import_row where batch_id = ?",
                String.class, batchId)).contains("SUBJECT_NOT_FOUND", "TERM_NOT_FOUND", "PROGRAM_ENROLLMENT_NOT_FOUND",
                "FINAL_SCORE_REQUIRED", "FINAL_GRADE_TYPE_REQUIRED", "FINAL_DATE_REQUIRED");
    }

    @Test
    void enrollmentsReceiveInactiveCohortsByProgramYearAndIntakeWithoutBillingSideEffectsAndRollbackRetainsThem() throws Exception {
        String program = "Tecnicatura " + suffix;
        String firstDni = uniqueDni();
        String secondDni = uniqueDni();
        String thirdDni = uniqueDni();
        int year = 2015 + ThreadLocalRandom.current().nextInt(1, 5);
        Map<String, Long> before = sideEffectCounts();
        long batchId = createBatch();
        upload(batchId, "PERSONS", PERSON_HEADER
                + "DNI," + firstDni + ",Ana,Pérez,STUDENT,F,1990-01-01,a." + suffix + "@example.com,3512345678,Argentina,Av. Colón 1,Córdoba,Córdoba,5000,," + year + "-03-01,ACTIVE,,,,,,,,,,,,\n"
                + "DNI," + secondDni + ",Luis,Gómez,STUDENT,M,1991-01-01,b." + suffix + "@example.com,3512345679,Argentina,Av. Colón 2,Córdoba,Córdoba,5000,," + year + "-03-01,ACTIVE,,,,,,,,,,,,\n"
                + "DNI," + thirdDni + ",Eva,Sosa,STUDENT,F,1992-01-01,c." + suffix + "@example.com,3512345670,Argentina,Av. Colón 3,Córdoba,Córdoba,5000,," + year + "-08-01,ACTIVE,,,,,,,,,,,,\n");
        upload(batchId, "PROGRAMS", "programName,level,totalYears,totalCreditsRequired,totalHours,teachingMode,status,listPrice,listEnrollmentFee,currency,graduationProfile\n"
                + program + ",UNDERGRADUATE,3,120,1800,IN_PERSON,ACTIVE,85000,40000,ARS,\n");
        upload(batchId, "TERMS", "year,termType,description,startDate,endDate,programName\n"
                + year + ",ANNUAL,Anual," + year + "-03-01,15/12/" + year + "," + program + "\n");
        upload(batchId, "PROGRAM_ENROLLMENTS", "documentType,dni,programName,enrollmentDate,status,completionDate,withdrawalDate,cohortYear,intake\n"
                + "DNI," + firstDni + "," + program + "," + year + "-03-01,ENROLLED,,," + year + ",FIRST\n"
                + "DNI," + secondDni + "," + program + "," + year + "-03-05,ENROLLED,,," + year + ",first\n"
                + "DNI," + thirdDni + "," + program + "," + year + "-08-01,ENROLLED,,," + year + ",SECOND\n");
        mockMvc.perform(post("/data-imports/" + batchId + "/validate").header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("VALIDATED"));
        mockMvc.perform(post("/data-imports/" + batchId + "/commit").header("Authorization", "Bearer " + directorToken)
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("COMMITTED"));

        assertThat(jdbc.queryForObject("select count(*) from program_year_billing_template t join program p on p.id = t.program_id where p.name = ?", Integer.class, program)).isEqualTo(1);
        assertThat(jdbc.queryForList("select c.intake from program_cohort c join program_year_billing_template t on t.id = c.template_id join program p on p.id = t.program_id where p.name = ? order by c.intake",
                String.class, program)).containsExactly("FIRST", "SECOND");
        assertThat(jdbc.queryForObject("select count(*) from program_enrollment pe join program p on p.id = pe.program_id where p.name = ? and pe.program_cohort_id is not null and pe.entry_year = ?",
                Integer.class, program, year)).isEqualTo(3);
        assertThat(jdbc.queryForObject("select count(distinct pe.program_cohort_id) from program_enrollment pe join program p on p.id = pe.program_id where p.name = ?", Integer.class, program)).isEqualTo(2);
        assertThat(jdbc.queryForObject("select count(*) from configuration_version v where v.program_id = (select id from program where name = ?) or v.cohort_id in (select c.id from program_cohort c join program_year_billing_template t on t.id = c.template_id join program p on p.id = t.program_id where p.name = ?)", Integer.class, program, program)).isZero();
        Long enrollmentId = jdbc.queryForObject("select pe.id from program_enrollment pe join program p on p.id = pe.program_id join person per on per.id = (select s.person_id from student s where s.id = pe.student_id) where p.name = ? and per.dni = ?",
                Long.class, program, firstDni);
        Long templateId = transactions.execute(status -> {
            var enrollment = entityManager.find(com.red_escuela.backend.enrollment.entity.ProgramEnrollment.class, enrollmentId);
            assertThat(enrollment.getCurrentBillingTemplateId()).isNull();
            var template = entityManager.find(com.red_escuela.backend.billing.entity.ProgramYearBillingTemplate.class, enrollment.getProgramCohort().getTemplateId());
            assertThat(template.termYear()).isEqualTo(year);
            return template.getId();
        });
        assertThat(templateId).isNotNull();
        assertThat(sideEffectCounts()).isEqualTo(before);

        mockMvc.perform(post("/data-imports/" + batchId + "/rollback").header("Authorization", "Bearer " + directorToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"confirmation\":\"DESHACER\"}")).andExpect(status().isOk());
        assertThat(jdbc.queryForObject("select count(*) from program_enrollment pe join program p on p.id = pe.program_id where p.name = ?", Integer.class, program)).isZero();
        assertThat(jdbc.queryForObject("select count(*) from program_cohort where template_id = ?", Integer.class, templateId)).isEqualTo(2);
        assertThat(sideEffectCounts()).isEqualTo(before);
    }

    @Test
    void cohortYearRequiresIntakeAndAnAnnualCycleOfTheProgram() throws Exception {
        String program = "Carrera " + suffix;
        String dni = uniqueDni();
        int year = 2015 + ThreadLocalRandom.current().nextInt(1, 5);
        long batchId = createBatch();
        upload(batchId, "PROGRAM_ENROLLMENTS", "documentType,dni,programName,enrollmentDate,status,completionDate,withdrawalDate,cohortYear,intake\n"
                + "DNI," + dni + "," + program + "," + year + "-03-01,ENROLLED,,," + year + ",\n"
                + "DNI," + uniqueDni() + "," + program + "," + year + "-03-01,ENROLLED,,," + year + ",MARCH\n"
                + "DNI," + uniqueDni() + "," + program + "," + year + "-03-01,ENROLLED,,,,SECOND\n"
                + "DNI," + uniqueDni() + "," + program + "," + year + "-03-01,ENROLLED,,," + (java.time.LocalDate.now().getYear() + 1) + ",FIRST\n"
                + "DNI," + uniqueDni() + "," + program + "," + year + "-03-01,ENROLLED,,," + year + ",FIRST\n");

        mockMvc.perform(post("/data-imports/" + batchId + "/validate").header("Authorization", "Bearer " + directorToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("VALIDATION_FAILED"));

        assertThat(jdbc.queryForList("select jsonb_array_elements(errors)->>'code' from import_row where batch_id = ?",
                String.class, batchId)).contains("INTAKE_REQUIRED", "INTAKE_INVALID", "COHORT_YEAR_REQUIRED_WITH_INTAKE",
                "COHORT_YEAR_IN_FUTURE", "COHORT_ANNUAL_CYCLE_NOT_FOUND");
    }

    private long createBatch() throws Exception {
        MvcResult result = mockMvc.perform(post("/data-imports").header("Authorization", "Bearer " + directorToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Historial\"}"))
                .andExpect(status().isCreated()).andReturn();
        return com.jayway.jsonpath.JsonPath.parse(result.getResponse().getContentAsString()).read("$.id", Long.class);
    }

    private void upload(long batchId, String type, String csv) throws Exception {
        mockMvc.perform(multipart("/data-imports/" + batchId + "/files/" + type)
                .file(new MockMultipartFile("file", type + ".csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8)))
                .header("Authorization", "Bearer " + directorToken)).andExpect(status().isOk());
    }

    private Map<String, Long> sideEffectCounts() {
        Map<String, Long> counts = new java.util.TreeMap<>();
        SIDE_EFFECT_TABLES.forEach(table -> counts.put(table, jdbc.queryForObject("select count(*) from " + table, Long.class)));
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

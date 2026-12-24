package com.red_escuela.backend.graduation.certificate.intermediatetitle;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.jayway.jsonpath.DocumentContext;
import com.jayway.jsonpath.JsonPath;
import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanIntermediateTitle;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanIntermediateTitleRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.SubjectEquivalence;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.service.ProgramEnrollmentRaceFixtures;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.TermFixtures;
import com.red_escuela.backend.testsupport.TestCurriculumPlans;
import jakarta.persistence.EntityManager;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class IntermediateTitleCertificateHttpIT extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private ProgramSubjectRepository programSubjectRepository;
    @Autowired
    private CurriculumPlanIntermediateTitleRepository titleRepository;
    @Autowired
    private JdbcTemplate jdbc;
    @Value("${app.frontend.base-url}")
    private String frontendBaseUrl;

    private ProgramEnrollmentRaceFixtures fixtures;
    private ProgramEnrollment enrollment;
    private List<ProgramSubject> entries;
    private CurriculumPlanIntermediateTitle title;

    @BeforeEach
    void seed() {
        fixtures = new ProgramEnrollmentRaceFixtures(entityManager);
        CycleTestFixtures cycle = fixtures.cycle();
        Program program = cycle.program();
        cycle.subjectInPlanOf(program);
        cycle.subjectInPlanOf(program);
        cycle.subjectInPlanOf(program);
        entityManager.flush();
        CurriculumPlan plan = TestCurriculumPlans.planOf(program);
        entries = programSubjectRepository.findByPlanIdOrderById(plan.getId());
        title = titleRepository.save(CurriculumPlanIntermediateTitle.define(plan, "Técnico Superior en Gestión", LocalDate.of(2026, 1, 1),
                null, null, "Res. 1234/26", new LinkedHashSet<>(List.of(entries.get(0).getId(), entries.get(1).getId())),
                LocalDateTime.now()));
        enrollment = fixtures.programEnrollment(program);
        entityManager.flush();
    }

    private String staffToken(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setUsername("itc-" + roleName.toLowerCase() + "-" + System.nanoTime());
        person.setEmail(person.getUsername() + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
        entityManager.persist(person);
        entityManager.flush();
        return "Bearer " + jwtService.generateAccessToken(person);
    }

    private String studentToken(ProgramEnrollment owner) {
        Role role = roleRepository.findByName("ALUMNO").orElseThrow();
        owner.getStudent().getPerson().getRoles().add(role);
        entityManager.persist(owner.getStudent().getPerson());
        entityManager.flush();
        return "Bearer " + jwtService.generateAccessToken(owner.getStudent().getPerson());
    }

    private void approveByCoursework(ProgramSubject entry, LocalDate finalScoreDate) {
        Subject subject = entry.getSubject();
        Term term = TermFixtures.newTerm();
        term.setYear(2026);
        term.setDescription("2026-1C");
        term.setStatus(StatusType.ACTIVE);
        entityManager.persist(term);
        SubjectSection section = new SubjectSection();
        section.setName(subject.getName() + " - Com A");
        section.setSubject(subject);
        section.setTerm(term);
        section.setCapacity(30);
        section.setStatus(StatusType.ACTIVE);
        entityManager.persist(section);
        SubjectSectionEnrollment sectionEnrollment = new SubjectSectionEnrollment();
        sectionEnrollment.setStudent(enrollment.getStudent());
        sectionEnrollment.setProgramEnrollment(enrollment);
        sectionEnrollment.setSubjectSection(section);
        sectionEnrollment.setStatus(EnrollmentStatus.APPROVED);
        sectionEnrollment.setEnrolledAt(LocalDateTime.now());
        sectionEnrollment.setAttemptNumber(1);
        sectionEnrollment.setFinalScore(Grade.of(new BigDecimal("7.00")));
        sectionEnrollment.setFinalScoreDate(finalScoreDate);
        entityManager.persist(sectionEnrollment);
        entityManager.flush();
    }

    private void makeEligible() {
        approveByCoursework(entries.get(0), LocalDate.of(2026, 4, 1));
        approveByCoursework(entries.get(1), LocalDate.of(2026, 7, 15));
    }

private void approveByEquivalence(ProgramSubject entry, LocalDate recognizedOn) {
    SubjectEquivalence equivalence = new SubjectEquivalence();
    equivalence.setProgramEnrollment(enrollment);
    equivalence.setSubjectId(entry.getSubject().getId());
    equivalence.setOriginInstitution("Otra institución");
    equivalence.setOriginSubjectName("Materia de origen");
    equivalence.setOriginScore(Grade.of(new BigDecimal("9.00")));
    equivalence.setRecognizedOn(recognizedOn);
    equivalence.setResolutionNumber("R-1");
    equivalence.setReason("Equivalencia de prueba");
    equivalence.setRecordedById(enrollment.getStudent().getPerson().getId());
    equivalence.setRecordedAt(LocalDateTime.of(2026, 5, 20, 10, 0));
    entityManager.persist(equivalence);
    entityManager.flush();
}

private long studentRequestsWithPartialTranscript(String studentToken) throws Exception {
    return body(mockMvc.perform(post(ownRequestPath()).param("includePartialTranscript", "true").header("Authorization", studentToken))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.partialTranscriptRequested").value(true)))
            .read("$.id", Number.class).longValue();
}

private String textOf(byte[] pdf) throws Exception {
    try (PDDocument document = Loader.loadPDF(pdf)) {
        return new PDFTextStripper().getText(document);
    }
}

private void makeEligibleWithOneSubjectByEquivalence() {
    approveByCoursework(entries.get(0), LocalDate.of(2026, 4, 1));
    approveByEquivalence(entries.get(1), LocalDate.of(2026, 5, 20));
    approveByCoursework(entries.get(2), LocalDate.of(2026, 8, 1));
}

    private String ownRequestPath() {
        return "/me/program-enrollments/" + enrollment.getId() + "/intermediate-titles/" + title.getId() + "/certificate-requests";
    }

    private DocumentContext body(ResultActions result) throws Exception {
        return JsonPath.parse(result.andReturn().getResponse().getContentAsString());
    }

    private long studentRequests(String studentToken) throws Exception {
        long id = body(mockMvc.perform(post(ownRequestPath()).header("Authorization", studentToken))
                .andExpect(status().isCreated())).read("$.id", Number.class).longValue();
        return id;
    }

    private DocumentContext approve(long requestId) throws Exception {
        return body(mockMvc.perform(post("/intermediate-title-certificate-requests/{id}/approve", requestId)
                .header("Authorization", staffToken("ADMINISTRATIVO"))).andExpect(status().isOk()));
    }

    private String decodeQr(byte[] pdf) throws Exception {
        try (PDDocument document = Loader.loadPDF(pdf)) {
            BufferedImage image = new PDFRenderer(document).renderImageWithDPI(0, 300);
            int[] pixels = image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
            return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(
                    new RGBLuminanceSource(image.getWidth(), image.getHeight(), pixels)))).getText();
        }
    }

    @Test
    void studentRequestsSecretariaApprovesAndTheCertificateIsPubliclyVerifiableWithAQrPdf() throws Exception {
        makeEligible();
        String student = studentToken(enrollment);

        long requestId = studentRequests(student);
        mockMvc.perform(get("/intermediate-title-certificate-requests").param("status", "PENDING")
                        .header("Authorization", staffToken("DIRECTOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(requestId))
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[0].channel").value("STUDENT"))
                .andExpect(jsonPath("$[0].titleName").value("Técnico Superior en Gestión"));
        DocumentContext certificate = approve(requestId);

        assertThat(certificate.read("$.status", String.class)).isEqualTo("VALID");
        assertThat(certificate.read("$.resolution", String.class)).isEqualTo("Res. 1234/26");
        assertThat(certificate.read("$.eligibleSince", String.class)).isEqualTo("2026-07-15");
        String code = certificate.read("$.code", String.class);
        mockMvc.perform(get("/public/documents/{code}", code))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentType").value("INTERMEDIATE_TITLE_CERTIFICATE"))
                .andExpect(jsonPath("$.status").value("VALID"))
                .andExpect(jsonPath("$.expiresAt").doesNotExist());
        byte[] pdf = mockMvc.perform(get("/me/intermediate-title-certificates/{id}/pdf", certificate.read("$.id", Number.class).longValue())
                        .header("Authorization", student))
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();
        try (PDDocument document = Loader.loadPDF(pdf)) {
            String text = new PDFTextStripper().getText(document);
            assertThat(text).contains("CERTIFICADO DE TÍTULO INTERMEDIO").contains("Técnico Superior en Gestión").contains("Res. 1234/26");
        }
        assertThat(decodeQr(pdf)).isEqualTo(frontendBaseUrl.replaceAll("/$", "") + "/verificar/" + code);
        mockMvc.perform(get("/me/intermediate-title-certificate-requests").header("Authorization", student))
                .andExpect(jsonPath("$[0].status").value("APPROVED"))
                .andExpect(jsonPath("$[0].certificateId").value(certificate.read("$.id", Number.class).longValue()));
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'INTERMEDIATE_TITLE_CERT_ISSUED' and entity_id = ?",
                Integer.class, certificate.read("$.id", Number.class).longValue())).isEqualTo(1);
        assertThat(jdbc.queryForObject("select program_enrollment_id from intermediate_title_certificate", Long.class)).isEqualTo(enrollment.getId());
        assertThat(jdbc.queryForObject("select status from program_enrollment where id = ?", String.class, enrollment.getId())).isEqualTo("ENROLLED");
    }

    @Test
    void notEligibleStudentGets422AndNothingIsStored() throws Exception {
        approveByCoursework(entries.get(0), LocalDate.of(2026, 4, 1));

        mockMvc.perform(post(ownRequestPath()).header("Authorization", studentToken(enrollment)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INTERMEDIATE_TITLE_NOT_ELIGIBLE"));

        assertThat(jdbc.queryForObject("select count(*) from intermediate_title_certificate_request", Integer.class)).isZero();
    }

    @Test
    void secondRequestWhileOnePendingAndRequestAfterIssuanceAreBothConflicts() throws Exception {
        makeEligible();
        String student = studentToken(enrollment);
        long requestId = studentRequests(student);

        mockMvc.perform(post(ownRequestPath()).header("Authorization", student))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INTERMEDIATE_TITLE_CERTIFICATE_REQUEST_ALREADY_OPEN"));
        approve(requestId);
        mockMvc.perform(post(ownRequestPath()).header("Authorization", student))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INTERMEDIATE_TITLE_CERTIFICATE_ALREADY_ISSUED"));
        mockMvc.perform(post("/intermediate-title-certificate-requests/{id}/approve", requestId)
                        .header("Authorization", staffToken("DIRECTOR")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INTERMEDIATE_TITLE_CERTIFICATE_REQUEST_NOT_PENDING"));
    }

    @Test
    void rejectionNeedsAReasonStoresItAndLetsTheStudentAskAgain() throws Exception {
        makeEligible();
        String student = studentToken(enrollment);
        long requestId = studentRequests(student);
        String director = staffToken("DIRECTOR");

        mockMvc.perform(post("/intermediate-title-certificate-requests/{id}/reject", requestId).header("Authorization", director)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\" \"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/intermediate-title-certificate-requests/{id}/reject", requestId).header("Authorization", director)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Falta doc\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/intermediate-title-certificate-requests/{id}/reject", requestId).header("Authorization", director)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Falta documentación\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason").value("Falta documentación"));

        studentRequests(student);
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'INTERMEDIATE_TITLE_CERT_REJECTED' and entity_id = ?",
                Integer.class, requestId)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from intermediate_title_certificate", Integer.class)).isZero();
    }

    @Test
    void anotherStudentGets404OnRequestPdfAndTheirListStaysEmpty() throws Exception {
        makeEligible();
        ProgramEnrollment stranger = fixtures.programEnrollment(enrollment.getProgram());
        entityManager.flush();
        String owner = studentToken(enrollment);
        long requestId = studentRequests(owner);
        long certificateId = approve(requestId).read("$.id", Number.class).longValue();
        String strangerToken = studentToken(stranger);

        mockMvc.perform(post(ownRequestPath()).header("Authorization", strangerToken)).andExpect(status().isNotFound());
        mockMvc.perform(get("/me/intermediate-title-certificates/{id}/pdf", certificateId).header("Authorization", strangerToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/me/intermediate-title-certificate-requests").header("Authorization", strangerToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void secretariaCanStartTheRequestOnBehalfOfTheStudentAndStudentsAndTeachersCannotUseStaffRoutes() throws Exception {
        makeEligible();
        String path = "/program-enrollments/" + enrollment.getId() + "/intermediate-titles/" + title.getId() + "/certificate-requests";

        mockMvc.perform(post(path).header("Authorization", studentToken(enrollment))).andExpect(status().isForbidden());
        mockMvc.perform(post(path).header("Authorization", staffToken("DOCENTE"))).andExpect(status().isForbidden());
        mockMvc.perform(get("/intermediate-title-certificate-requests").header("Authorization", staffToken("DOCENTE")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post(path).header("Authorization", staffToken("ADMINISTRATIVO")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.channel").value("STAFF"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void revokingMakesTheDocumentRevokedPublicallyBlocksTheDownloadAndAllowsANewRequest() throws Exception {
        makeEligible();
        String student = studentToken(enrollment);
        DocumentContext certificate = approve(studentRequests(student));
        long certificateId = certificate.read("$.id", Number.class).longValue();
        String director = staffToken("DIRECTOR");

        mockMvc.perform(post("/intermediate-title-certificates/{id}/revoke", certificateId).header("Authorization", director)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Emitido por error\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("REVOKED"));

        mockMvc.perform(get("/public/documents/{code}", certificate.read("$.code", String.class)))
                .andExpect(jsonPath("$.status").value("REVOKED"));
        mockMvc.perform(get("/me/intermediate-title-certificates/{id}/pdf", certificateId).header("Authorization", student))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/intermediate-title-certificates/{id}/revoke", certificateId).header("Authorization", director)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Otra vez\"}"))
                .andExpect(status().isConflict());
        studentRequests(student);
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'INTERMEDIATE_TITLE_CERT_REVOKED' and entity_id = ?",
                Integer.class, certificateId)).isEqualTo(1);
    }

    @Test
    void approvalChecksEligibilityAgainAndATitleOutsideThePlanIs422() throws Exception {
        makeEligible();
        String student = studentToken(enrollment);
        long requestId = studentRequests(student);
        jdbc.update("update subject_section_enrollment set status = 'FAILED' where program_enrollment_id = ?", enrollment.getId());
        entityManager.clear();

        mockMvc.perform(post("/intermediate-title-certificate-requests/{id}/approve", requestId)
                        .header("Authorization", staffToken("DIRECTOR")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INTERMEDIATE_TITLE_NOT_ELIGIBLE"));
        mockMvc.perform(post("/me/program-enrollments/{id}/intermediate-titles/{titleId}/certificate-requests", enrollment.getId(), 999999L)
                        .header("Authorization", student))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("INTERMEDIATE_TITLE_NOT_IN_PLAN"));
    }

    @Test
    void partialTranscriptListsOnlyTheTitleSubjectsWithGradeDateAndConditionAndIsADownloadApartFromTheCertificate() throws Exception {
        makeEligibleWithOneSubjectByEquivalence();
        String student = studentToken(enrollment);
        long requestId = studentRequestsWithPartialTranscript(student);

        long certificateId = approve(requestId).read("$.id", Number.class).longValue();

        byte[] transcriptPdf = mockMvc.perform(get("/me/intermediate-title-certificates/{id}/partial-transcript/pdf", certificateId)
                        .header("Authorization", student))
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn().getResponse().getContentAsByteArray();
        String transcript = textOf(transcriptPdf);
        assertThat(transcript).contains("ANALÍTICO PARCIAL").contains(entries.get(0).getSubject().getName())
                .contains(entries.get(1).getSubject().getName()).doesNotContain(entries.get(2).getSubject().getName())
                .contains("01/04/2026").contains("20/05/2026").contains("7,00").contains("9,00")
                .contains("Aprobada").contains("Por equivalencia")
                .contains("Este documento no reemplaza el título oficial").contains("Resolución oficial del título: Res. 1234/26");
        byte[] certificatePdf = mockMvc.perform(get("/me/intermediate-title-certificates/{id}/pdf", certificateId)
                        .header("Authorization", student))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(textOf(certificatePdf)).contains("CERTIFICADO DE TÍTULO INTERMEDIO").doesNotContain("ANALÍTICO PARCIAL");
    }

    @Test
    void partialTranscriptHasItsOwnVerifiableCodeAndAuditTrail() throws Exception {
        makeEligible();
        String student = studentToken(enrollment);
        long certificateId = approve(studentRequestsWithPartialTranscript(student)).read("$.id", Number.class).longValue();

        byte[] pdf = mockMvc.perform(get("/intermediate-title-certificates/{id}/partial-transcript/pdf", certificateId)
                        .header("Authorization", staffToken("ADMINISTRATIVO")))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();

        String transcriptCode = decodeQr(pdf).substring(decodeQr(pdf).lastIndexOf('/') + 1);
        mockMvc.perform(get("/public/documents/{code}", transcriptCode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentType").value("PARTIAL_TRANSCRIPT"))
                .andExpect(jsonPath("$.status").value("VALID"));
        assertThat(jdbc.queryForObject("select count(*) from audit_log where action = 'PARTIAL_TRANSCRIPT_ISSUED'", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select count(*) from intermediate_title_partial_transcript where certificate_id = ?", Integer.class,
                certificateId)).isEqualTo(1);
    }

    @Test
    void withoutTheOptionTheCertificateIsDeliveredAloneAndThereIsNoPartialTranscript() throws Exception {
        makeEligible();
        String student = studentToken(enrollment);
        mockMvc.perform(post(ownRequestPath()).header("Authorization", student))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.partialTranscriptRequested").value(false));
        long certificateId = approve(body(mockMvc.perform(get("/me/intermediate-title-certificate-requests").header("Authorization", student)))
                .read("$[0].id", Number.class).longValue()).read("$.id", Number.class).longValue();

        mockMvc.perform(get("/me/intermediate-title-certificates/{id}/pdf", certificateId).header("Authorization", student))
                .andExpect(status().isOk());
        mockMvc.perform(get("/me/intermediate-title-certificates/{id}/partial-transcript/pdf", certificateId).header("Authorization", student))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("PARTIAL_TRANSCRIPT_NOT_FOUND"));
        assertThat(jdbc.queryForObject("select count(*) from intermediate_title_partial_transcript", Integer.class)).isZero();
    }

    @Test
    void revokingTheCertificateAlsoRevokesThePartialTranscript() throws Exception {
        makeEligible();
        String student = studentToken(enrollment);
        DocumentContext certificate = approve(studentRequestsWithPartialTranscript(student));
        long certificateId = certificate.read("$.id", Number.class).longValue();
        byte[] pdf = mockMvc.perform(get("/me/intermediate-title-certificates/{id}/partial-transcript/pdf", certificateId)
                        .header("Authorization", student)).andReturn().getResponse().getContentAsByteArray();
        String qr = decodeQr(pdf);
        String transcriptCode = qr.substring(qr.lastIndexOf('/') + 1);

        mockMvc.perform(post("/intermediate-title-certificates/{id}/revoke", certificateId).header("Authorization", staffToken("DIRECTOR"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Emitido por error\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/public/documents/{code}", transcriptCode)).andExpect(jsonPath("$.status").value("REVOKED"));
        mockMvc.perform(get("/me/intermediate-title-certificates/{id}/partial-transcript/pdf", certificateId).header("Authorization", student))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/intermediate-title-certificates/{id}/partial-transcript/pdf", certificateId)
                        .header("Authorization", staffToken("DIRECTOR")))
                .andExpect(status().isNotFound());
    }

    @Test
    void anotherStudentAndNonStaffRolesCannotDownloadThePartialTranscript() throws Exception {
        makeEligible();
        ProgramEnrollment stranger = fixtures.programEnrollment(enrollment.getProgram());
        entityManager.flush();
        String owner = studentToken(enrollment);
        long certificateId = approve(studentRequestsWithPartialTranscript(owner)).read("$.id", Number.class).longValue();

        mockMvc.perform(get("/me/intermediate-title-certificates/{id}/partial-transcript/pdf", certificateId)
                        .header("Authorization", studentToken(stranger)))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/intermediate-title-certificates/{id}/partial-transcript/pdf", certificateId).header("Authorization", owner))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/intermediate-title-certificates/{id}/partial-transcript/pdf", certificateId)
                        .header("Authorization", staffToken("DOCENTE")))
                .andExpect(status().isForbidden());
    }

    @Test
    void secretariaCanAskForThePartialTranscriptOnBehalfOfTheStudent() throws Exception {
        makeEligible();
        String path = "/program-enrollments/" + enrollment.getId() + "/intermediate-titles/" + title.getId() + "/certificate-requests";

        mockMvc.perform(post(path).param("includePartialTranscript", "true").header("Authorization", staffToken("ADMINISTRATIVO")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.channel").value("STAFF"))
                .andExpect(jsonPath("$.partialTranscriptRequested").value(true));
    }
}

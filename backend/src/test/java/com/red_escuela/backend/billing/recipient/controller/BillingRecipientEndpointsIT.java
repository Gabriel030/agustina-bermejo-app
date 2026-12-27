package com.red_escuela.backend.billing.recipient.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.AuthProvider;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class BillingRecipientEndpointsIT extends AbstractIntegrationTest {

    private static final String THIRD_PARTY_CUIT = """
            {"mode":"THIRD_PARTY","legalName":"Pérez y Asociados SRL","documentType":"CUIT","documentNumber":"20-12345678-6",
             "vatCondition":"RESPONSABLE_INSCRIPTO","fiscalAddress":"Av. Corrientes 1234","email":"facturacion@perez.example"}
            """;

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private JdbcTemplate jdbc;

    private Institution institution;
    private int sequence;
    private Student adultStudent;
    private Student minorStudent;
    private Student otherStudent;
    private Person administrative;

    @BeforeEach
    void createPeople() {
        institution = new Institution();
        institution.setName("Instituto de prueba");
        entityManager.persist(institution);
        adultStudent = persistStudent("Ana", LocalDate.of(1995, 4, 2));
        minorStudent = persistStudent("Mica", LocalDate.now().minusYears(15));
        otherStudent = persistStudent("Otro", LocalDate.of(1990, 1, 1));
        administrative = persistStaff("ADMINISTRATIVO");
    }

    private Student persistStudent(String name, LocalDate birthDate) {
        Person person = newPerson(name);
        person.setBirthDate(birthDate);
        person.getRoles().add(roleRepository.findByName("ALUMNO").orElseThrow());
        entityManager.persist(person);
        Student student = new Student();
        student.setPerson(person);
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        entityManager.flush();
        return student;
    }

    private Person persistStaff(String roleName) {
        Person person = newPerson("Staff" + roleName);
        person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }

    private Person newPerson(String name) {
        int number = sequence++;
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName(name);
        person.setLastname("Recipient");
        person.setDni(String.valueOf(41_000_000 + number));
        person.setUsername("recipient." + number);
        person.setEmail("recipient." + number + "@example.com");
        person.setAuthProvider(AuthProvider.LOCAL);
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        return person;
    }

    private String bearer(Person person) {
        return "Bearer " + jwtService.generateAccessToken(person);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, Person actor)
            throws Exception {
        return mockMvc.perform(request.header("Authorization", bearer(actor)));
    }

    private ResultActions putJson(String path, Person actor, String body) throws Exception {
        return send(put(path).contentType(MediaType.APPLICATION_JSON).content(body), actor);
    }

    @Test
    void givenStudentWithoutProfile_whenReadingOwn_thenReturnsSelfWithPersonNameAndDni() throws Exception {
        send(get("/me/billing-recipient"), adultStudent.getPerson())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("SELF"))
                .andExpect(jsonPath("$.legalName").value("Ana Recipient"))
                .andExpect(jsonPath("$.documentType").value("DNI"))
                .andExpect(jsonPath("$.documentNumber").value(adultStudent.getPerson().getDni()))
                .andExpect(jsonPath("$.vatCondition").isEmpty());
    }

    @Test
    void givenAdultStudent_whenSavingThirdParty_thenIsReadBackWithNormalizedCuit() throws Exception {
        putJson("/me/billing-recipient", adultStudent.getPerson(), THIRD_PARTY_CUIT)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("THIRD_PARTY"))
                .andExpect(jsonPath("$.documentNumber").value("20123456786"));

        send(get("/me/billing-recipient"), adultStudent.getPerson())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.legalName").value("Pérez y Asociados SRL"))
                .andExpect(jsonPath("$.vatCondition").value("RESPONSABLE_INSCRIPTO"));
    }

    @Test
    void givenChangeByStudent_whenStaffReadsHistory_thenStudentIsTheAuthor() throws Exception {
        putJson("/me/billing-recipient", adultStudent.getPerson(), THIRD_PARTY_CUIT).andExpect(status().isOk());

        send(get("/students/" + adultStudent.getId() + "/billing-recipient/history"), administrative)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].changedByPersonId").value(adultStudent.getPerson().getId()))
                .andExpect(jsonPath("$[0].changedByName").value("Ana Recipient"))
                .andExpect(jsonPath("$[0].previous.mode").value("SELF"))
                .andExpect(jsonPath("$[0].current.mode").value("THIRD_PARTY"))
                .andExpect(jsonPath("$[0].current.legalName").value("Pérez y Asociados SRL"));
    }

    @Test
    void givenChangeByStaff_whenReadingHistory_thenStaffIsTheAuthorAndReasonIsKept() throws Exception {
        String body = THIRD_PARTY_CUIT.replace("{\"mode\"", "{\"reason\":\"Pedido por mesa de ayuda\",\"mode\"");
        putJson("/students/" + adultStudent.getId() + "/billing-recipient", administrative, body).andExpect(status().isOk());

        send(get("/students/" + adultStudent.getId() + "/billing-recipient/history"), administrative)
                .andExpect(jsonPath("$[0].changedByPersonId").value(administrative.getId()))
                .andExpect(jsonPath("$[0].reason").value("Pedido por mesa de ayuda"));
    }

    @Test
    void givenSameValuesSavedTwice_whenReadingHistory_thenOnlyOneChangeIsRecorded() throws Exception {
        putJson("/me/billing-recipient", adultStudent.getPerson(), THIRD_PARTY_CUIT).andExpect(status().isOk());
        putJson("/me/billing-recipient", adultStudent.getPerson(), THIRD_PARTY_CUIT).andExpect(status().isOk());

        send(get("/students/" + adultStudent.getId() + "/billing-recipient/history"), administrative)
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void givenThirdPartyStored_whenSavingSelf_thenStudentIsBackToSelfAndChangeIsRecorded() throws Exception {
        putJson("/me/billing-recipient", adultStudent.getPerson(), THIRD_PARTY_CUIT).andExpect(status().isOk());
        putJson("/me/billing-recipient", adultStudent.getPerson(), "{\"mode\":\"SELF\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("SELF"))
                .andExpect(jsonPath("$.legalName").value("Ana Recipient"));

        send(get("/students/" + adultStudent.getId() + "/billing-recipient/history"), administrative)
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].current.mode").value("SELF"));
    }

    @Test
    void givenMinorStudent_whenSavingOwn_thenIsForbiddenAndNothingIsStored() throws Exception {
        putJson("/me/billing-recipient", minorStudent.getPerson(), THIRD_PARTY_CUIT).andExpect(status().isForbidden());

        Integer stored = jdbc.queryForObject("select count(*) from billing_recipient_profile where person_id = ?", Integer.class,
                minorStudent.getPerson().getId());
        assertThat(stored).isZero();
    }

    @Test
    void givenMinorStudent_whenReadingOwn_thenIsAllowed() throws Exception {
        send(get("/me/billing-recipient"), minorStudent.getPerson()).andExpect(status().isOk()).andExpect(jsonPath("$.mode").value("SELF"));
    }

    @Test
    void givenMinorStudent_whenAdministrationSaves_thenIsStored() throws Exception {
        putJson("/students/" + minorStudent.getId() + "/billing-recipient", administrative, THIRD_PARTY_CUIT)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode").value("THIRD_PARTY"));
    }

    @Test
    void givenStudentOrTeacherOrPreceptor_whenAccessingStudentEndpoints_thenIsForbidden() throws Exception {
        List<Person> actors = List.of(otherStudent.getPerson(), persistStaff("DOCENTE"), persistStaff("PRECEPTOR"));
        String path = "/students/" + adultStudent.getId() + "/billing-recipient";
        for (Person actor : actors) {
            send(get(path), actor).andExpect(status().isForbidden());
            putJson(path, actor, THIRD_PARTY_CUIT).andExpect(status().isForbidden());
            send(get(path + "/history"), actor).andExpect(status().isForbidden());
        }
    }

    @Test
    void givenStaffWithoutStudentRecord_whenReadingOwn_thenIsForbidden() throws Exception {
        send(get("/me/billing-recipient"), administrative).andExpect(status().isForbidden());
        putJson("/me/billing-recipient", administrative, THIRD_PARTY_CUIT).andExpect(status().isForbidden());
    }

    @Test
    void givenUnknownStudent_whenAdministrationReads_thenIsNotFound() throws Exception {
        send(get("/students/999999/billing-recipient"), administrative).andExpect(status().isNotFound());
        send(get("/students/999999/billing-recipient/history"), administrative).andExpect(status().isNotFound());
    }

    @Test
    void givenVatConditionOutsideTheList_whenSaving_thenIsRejected() throws Exception {
        String body = THIRD_PARTY_CUIT.replace("RESPONSABLE_INSCRIPTO", "EXTERIOR");
        putJson("/me/billing-recipient", adultStudent.getPerson(), body).andExpect(status().isBadRequest());
    }

    @Test
    void givenCuitWithWrongVerifier_whenSaving_thenCodeIsInvalidCuit() throws Exception {
        String body = THIRD_PARTY_CUIT.replace("20-12345678-6", "20-12345678-5");
        putJson("/me/billing-recipient", adultStudent.getPerson(), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_CUIT"));
    }

    @Test
    void givenRegisteredResponsibleWithDni_whenSaving_thenCuitIsRequired() throws Exception {
        String body = """
                {"mode":"THIRD_PARTY","legalName":"Juan","documentType":"DNI","documentNumber":"30111222","vatCondition":"RESPONSABLE_INSCRIPTO"}
                """;
        putJson("/me/billing-recipient", adultStudent.getPerson(), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BILLING_RECIPIENT_CUIT_REQUIRED"));
    }

    @Test
    void givenExemptWithDni_whenSaving_thenDniRequiresFinalConsumer() throws Exception {
        String body = """
                {"mode":"THIRD_PARTY","legalName":"Juan","documentType":"DNI","documentNumber":"30111222","vatCondition":"EXENTO"}
                """;
        putJson("/me/billing-recipient", adultStudent.getPerson(), body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BILLING_RECIPIENT_DNI_REQUIRES_FINAL_CONSUMER"));
    }

    @Test
    void givenFinalConsumerWithDni_whenSaving_thenIsAccepted() throws Exception {
        String body = """
                {"mode":"THIRD_PARTY","legalName":"Juan Gómez","documentType":"DNI","documentNumber":"30111222","vatCondition":"CONSUMIDOR_FINAL"}
                """;
        putJson("/me/billing-recipient", adultStudent.getPerson(), body)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentType").value("DNI"));
    }

    @Test
    void givenChange_whenReadingAuditLog_thenDocumentNumberIsMasked() throws Exception {
        putJson("/me/billing-recipient", adultStudent.getPerson(), THIRD_PARTY_CUIT).andExpect(status().isOk());

        List<String> afterValues = jdbc.queryForList(
                "select after_value from audit_log where action = 'BILLING_RECIPIENT_CHANGED' and entity_type = 'BILLING_RECIPIENT_PROFILE'",
                String.class);
        assertThat(afterValues).hasSize(1);
        assertThat(afterValues.get(0)).isEqualTo("THIRD_PARTY CUIT ********786 RESPONSABLE_INSCRIPTO").contains("********786").doesNotContain("20123456786").doesNotContain("20-12345678-6");
    }
}

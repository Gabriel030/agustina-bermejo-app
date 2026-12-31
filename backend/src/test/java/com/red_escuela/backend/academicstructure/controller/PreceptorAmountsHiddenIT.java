package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.testsupport.PreceptorTestFactory;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.dto.CreateCourseRequest;
import com.red_escuela.backend.academicstructure.dto.CreateProgramRequest;
import com.red_escuela.backend.academicstructure.service.CourseService;
import com.red_escuela.backend.academicstructure.service.ProgramService;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.MutableClock;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@ActiveProfiles("test")
class PreceptorAmountsHiddenIT extends AbstractIntegrationTest {
    @org.springframework.beans.factory.annotation.Autowired
    private PreceptorTestFactory preceptors;


    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ProgramService programService;
    @Autowired
    private CourseService courseService;
    @Autowired
    private TransactionTemplate transactions;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private JwtService jwtService;
    @Autowired
    private RoleRepository roleRepository;

    private Long programId;
    private Long courseId;
    private Long termId;
    private String preceptorToken;
    private String adminToken;

    @BeforeEach
    void createPricedOfferingsAndUsers() {
        MutableClock.INSTANCE.setDate(LocalDate.of(2027, 3, 1));
        transactions.executeWithoutResult(status -> {
            Person staff = new CycleTestFixtures(entityManager).person();
            termId = new CycleTestFixtures(entityManager).term(2027).getId();
            entityManager.flush();
            SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(staff.getId().toString(), null, "ROLE_DIRECTOR"));
            preceptorToken = jwtService.generateAccessToken(persistPerson("PRECEPTOR"));
            adminToken = jwtService.generateAccessToken(persistPerson("ADMINISTRATIVO"));
        });
        programId = programService.create(new CreateProgramRequest(
                "Carrera " + UUID.randomUUID(), 3, ars("1000"), ars("500"), 100, null, null, null, null, null, null)).getId();
        courseId = courseService.create(new CreateCourseRequest(
                "Curso " + UUID.randomUUID(), termId, null, 10, ars("800"), 6, null, null, null, null, null, java.util.List.of(preceptors.createPreceptorId()))).getId();
    }

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Tag("D-562")
    @Test
    void preceptorReadsProgramsWithoutAnyAmountEvenWithBillingFull() throws Exception {
        mockMvc.perform(get("/programs/" + programId).header("Authorization", "Bearer " + preceptorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").doesNotExist())
                .andExpect(jsonPath("$.enrollmentFeeAmount").doesNotExist());
        mockMvc.perform(get("/programs?status=ACTIVE").header("Authorization", "Bearer " + preceptorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id==" + programId + ")].price").value(everyItem(nullValue())));
        mockMvc.perform(get("/programs/" + programId + "/pricing").header("Authorization", "Bearer " + preceptorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matriculaCohorte1").doesNotExist())
                .andExpect(jsonPath("$.cuotaMensual").doesNotExist());
    }

    @Test
    void preceptorReadsCoursesWithoutAnyAmountEvenWithBillingFull() throws Exception {
        mockMvc.perform(get("/courses/" + courseId).header("Authorization", "Bearer " + preceptorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").doesNotExist());
        mockMvc.perform(get("/courses/" + courseId + "/pricing").header("Authorization", "Bearer " + preceptorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cuotaMensual").doesNotExist());
    }

    @Test
    void administrationKeepsAmountsOnTheSameReads() throws Exception {
        mockMvc.perform(get("/programs/" + programId).header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.price.amount").value(1000.00));
        mockMvc.perform(get("/programs/" + programId + "/pricing").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.cuotaMensual.amount").value(1000.00));
        mockMvc.perform(get("/courses/" + courseId + "/pricing").header("Authorization", "Bearer " + adminToken))
                .andExpect(jsonPath("$.cuotaMensual.amount").value(800.00));
    }

    private static Money ars(String amount) {
        return Money.of(new BigDecimal(amount), Currency.ARS);
    }

    private Person persistPerson(String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        String suffix = UUID.randomUUID().toString();
        person.setUsername(roleName.toLowerCase() + "." + suffix);
        person.setEmail(roleName.toLowerCase() + "." + suffix + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }
}

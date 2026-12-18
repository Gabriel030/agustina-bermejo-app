package com.red_escuela.backend.enrollment.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@ActiveProfiles("test")
class ProspectAssignableStaffIT extends AbstractIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private TransactionTemplate transactions;
    @Autowired private EntityManager entityManager;
    @Autowired private JwtService jwtService;
    @Autowired private RoleRepository roleRepository;

    private Person preceptor;
    private Person administrative;
    private Person subdirector;
    private Person director;
    private Person inactivePreceptor;
    private Person teacher;
    private Person student;

    @BeforeEach
    void createStaff() {
        transactions.executeWithoutResult(status -> {
            preceptor = persistPerson("PRECEPTOR", "Beatriz", "Aguirre", StatusType.ACTIVE);
            administrative = persistPerson("ADMINISTRATIVO", "Carlos", "Benitez", StatusType.ACTIVE);
            subdirector = persistPerson("SUBDIRECTOR", "Diana", "Castro", StatusType.ACTIVE);
            director = persistPerson("DIRECTOR", "Esteban", "Duarte", StatusType.ACTIVE);
            inactivePreceptor = persistPerson("PRECEPTOR", "Fabiana", "Escobar", StatusType.INACTIVE);
            teacher = persistPerson("DOCENTE", "Gabriel", "Ferrari", StatusType.ACTIVE);
            student = persistPerson("ALUMNO", "Hugo", "Gimenez", StatusType.ACTIVE);
        });
    }

    private List<Long> assignableIdsAs(Person actor) throws Exception {
        String body = mockMvc.perform(get("/prospects/assignable-staff")
                        .header("Authorization", "Bearer " + jwtService.generateAccessToken(actor)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<Long> ids = new ArrayList<>();
        for (JsonNode item : objectMapper.readTree(body)) {
            ids.add(item.get("id").asLong());
        }
        return ids;
    }

    @Test
    void preceptorSeesActiveStaffWhoCanBeAssigned() throws Exception {
        assertThat(assignableIdsAs(preceptor)).contains(preceptor.getId(), administrative.getId(), subdirector.getId(),
                director.getId());
    }

    @Test
    void teachersStudentsAndInactiveStaffAreNotListed() throws Exception {
        assertThat(assignableIdsAs(preceptor)).doesNotContain(teacher.getId(), student.getId(), inactivePreceptor.getId());
    }

    @Test
    void responseCarriesOnlyIdAndName() throws Exception {
        String body = mockMvc.perform(get("/prospects/assignable-staff")
                        .header("Authorization", "Bearer " + jwtService.generateAccessToken(preceptor)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        for (JsonNode item : objectMapper.readTree(body)) {
            assertThat(item.propertyNames()).containsExactlyInAnyOrder("id", "firstName", "lastName");
        }
    }

    @Test
    void teachersAndStudentsAreForbidden() throws Exception {
        for (Person actor : List.of(teacher, student)) {
            mockMvc.perform(get("/prospects/assignable-staff")
                            .header("Authorization", "Bearer " + jwtService.generateAccessToken(actor)))
                    .andExpect(status().isForbidden());
        }
    }

    @Test
    void anonymousIsRejected() throws Exception {
        mockMvc.perform(get("/prospects/assignable-staff")).andExpect(status().isUnauthorized());
    }

    private Person persistPerson(String roleName, String firstName, String lastName, StatusType statusType) {
        Address address = new Address();
        entityManager.persist(address);
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Person person = new Person();
        person.setUsername(roleName.toLowerCase() + suffix);
        person.setDni(Long.toString(Math.abs((long) suffix.hashCode())));
        person.setName(firstName);
        person.setLastname(lastName);
        person.setEmail(roleName.toLowerCase() + suffix + "@example.com");
        person.setAddress(address);
        person.setStatus(statusType);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        return person;
    }
}

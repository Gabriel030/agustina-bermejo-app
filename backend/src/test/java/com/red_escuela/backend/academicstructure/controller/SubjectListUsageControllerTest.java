package com.red_escuela.backend.academicstructure.controller;

import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.SubjectStatus;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.TestSubjectCodes;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.TermFixtures;
import com.red_escuela.backend.testsupport.TestCurriculumPlans;
import jakarta.persistence.EntityManager;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SubjectListUsageControllerTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private JwtService jwtService;

    @Test
    void listedSubjectsCarryProgramNamesAndActiveSectionCount() throws Exception {
        String token = tokenWithRole("usage-director", "DIRECTOR");
        Program programB = persistProgram("Usage Program B");
        Program programA = persistProgram("Usage Program A");
        Subject linked = persistSubject("Usage Linked");
        Subject unlinked = persistSubject("Usage Unlinked");
        link(programB, linked);
        link(programA, linked);
        Term term = TermFixtures.newTerm();
        term.setYear(2026);
        term.setDescription("2026-usage");
        term.setStatus(StatusType.ACTIVE);
        entityManager.persist(term);
        persistSection(linked, term, "Usage Active 1", StatusType.ACTIVE);
        persistSection(linked, term, "Usage Active 2", StatusType.ACTIVE);
        persistSection(linked, term, "Usage Inactive", StatusType.INACTIVE);
        entityManager.flush();

        String body = mockMvc.perform(get("/subjects").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JsonNode linkedNode = findById(objectMapper.readTree(body), linked.getId());
        JsonNode unlinkedNode = findById(objectMapper.readTree(body), unlinked.getId());
        assertThat(linkedNode.get("programNames")).extracting(JsonNode::asString).containsExactly("Usage Program A", "Usage Program B");
        assertThat(linkedNode.get("activeSectionCount").asLong()).isEqualTo(2);
        assertThat(unlinkedNode.get("programNames")).isEmpty();
        assertThat(unlinkedNode.get("activeSectionCount").asLong()).isZero();
    }

    private JsonNode findById(JsonNode list, Long id) {
        for (JsonNode node : list) {
            if (node.get("id").asLong() == id) {
                return node;
            }
        }
        throw new AssertionError("Subject " + id + " not listed");
    }

    @Test
    void singleSubjectResponseLeavesUsageFieldsNull() throws Exception {
        String token = tokenWithRole("usage-director-get", "DIRECTOR");
        Subject subject = persistSubject("Usage Single");
        entityManager.flush();

        mockMvc.perform(get("/subjects/{id}", subject.getId()).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.programNames").doesNotExist())
                .andExpect(jsonPath("$.activeSectionCount").doesNotExist());
    }

    private Program persistProgram(String name) {
        Program program = new Program();
        program.setName(name);
        program.setTotalYears(3);
        entityManager.persist(program);
        return program;
    }

    private Subject persistSubject(String name) {
        Subject subject = new Subject();
        subject.setStatus(SubjectStatus.ACTIVE);
        subject.setCode(TestSubjectCodes.next());
        subject.setName(name);
        entityManager.persist(subject);
        return subject;
    }

    private void link(Program program, Subject subject) {
        ProgramSubject link = new ProgramSubject();
        link.setProgram(program);
        link.setPlan(TestCurriculumPlans.planOf(program));
        link.setSubject(subject);
        link.setCurricularYear(1);
        link.setCurricularTerm(CurricularTerm.FIRST);
        link.setCredits(5);
        link.setStatus(StatusType.ACTIVE);
        entityManager.persist(link);
    }

    private void persistSection(Subject subject, Term term, String name, StatusType status) {
        SubjectSection section = new SubjectSection();
        section.setName(name);
        section.setSubject(subject);
        section.setTerm(term);
        section.setStatus(status);
        entityManager.persist(section);
    }

    private String tokenWithRole(String username, String roleName) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setUsername(username);
        person.setEmail(username + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.persist(person);
        entityManager.flush();
        return jwtService.generateAccessToken(person);
    }
}

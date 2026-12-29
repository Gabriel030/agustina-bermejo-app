package com.red_escuela.backend.e64;

import static org.assertj.core.api.Assertions.assertThat;

import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.TermFixtures;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import com.red_escuela.backend.academicstructure.api.ProgramCohortRecorder;
import java.util.concurrent.atomic.AtomicInteger;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CohortExpectedGraduationIT extends AbstractIntegrationTest {

    private static final AtomicInteger SEQUENCE = new AtomicInteger();

    @Autowired private EntityManager entityManager;
    @Autowired private RoleRepository roleRepository;
    @Autowired private ProgramCohortRecorder cohortRecorder;

    @Test
    void cohortOfAThirtyMonthProgramRecordsItsExpectedGraduation() {
        Program program = new Program();
        program.setName("Carrera E64 " + System.nanoTime());
        program.setTotalYears(3);
        program.setTotalMonths(30);
        program.setTotalCreditsRequired(0);
        entityManager.persist(program);
        Term term = TermFixtures.newTerm();
        term.setYear(2060);
        term.setStatus(StatusType.ACTIVE);
        entityManager.persist(term);
        ProgramCohort cohort = new ProgramCohort();
        cohort.setProgramId(program.getId());
        cohort.setTermId(term.getId());
        cohort.setIntake(CohortIntake.FIRST);
        cohort.setAdmissionStart(LocalDate.of(2060, 1, 1));
        cohort.setAdmissionEnd(LocalDate.of(2060, 2, 28));
        cohort.setCursadaStart(LocalDate.of(2060, 3, 1));
        cohort.setCreatedBy(person("ADMINISTRATIVO"));

        ProgramCohort saved = cohortRecorder.save(cohort);
        entityManager.flush();
        entityManager.clear();

        assertThat(entityManager.find(ProgramCohort.class, saved.getId()).getExpectedGraduationOn())
                .isEqualTo(LocalDate.of(2062, 8, 31));
    }

    private Person person(String roleName) {
        int n = SEQUENCE.incrementAndGet();
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Nombre" + n);
        person.setLastname("Apellido" + n);
        String dni = "8" + System.nanoTime() + n;
        person.setDni(dni);
        person.setUsername(dni);
        person.setEmail(dni + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        person.getRoles().add(roleRepository.findByName(roleName).orElseThrow());
        entityManager.persist(person);
        entityManager.flush();
        return person;
    }
}

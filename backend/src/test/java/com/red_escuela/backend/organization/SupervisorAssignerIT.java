package com.red_escuela.backend.organization;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.organization.exception.InvalidSupervisionException;
import com.red_escuela.backend.organization.repository.PersonSupervisorRepository;
import com.red_escuela.backend.organization.specialist.SupervisorAssigner;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class SupervisorAssignerIT extends AbstractIntegrationTest {

    @Autowired
    private SupervisorAssigner supervisorAssigner;

    @Autowired
    private PersonSupervisorRepository personSupervisorRepository;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void givenTwoPeople_whenAssigningASupervisor_thenTheLinkIsStoredWithWhoAssignedIt() {
        Long director = insertPerson("31000001");
        Long teacher = insertPerson("31000002");
        Long admin = insertPerson("31000003");

        supervisorAssigner.assign(teacher, director, admin);

        assertThat(supervisorOf(teacher)).contains(director);
        assertThat(personSupervisorRepository.findById(teacher).orElseThrow().getAssignedBy()).isEqualTo(admin);
    }

    @Test
    void givenASupervisedPerson_whenAssigningAnotherSupervisor_thenTheLinkIsReplacedWithoutDuplicates() {
        Long first = insertPerson("31000004");
        Long second = insertPerson("31000005");
        Long teacher = insertPerson("31000006");
        supervisorAssigner.assign(teacher, first, first);

        supervisorAssigner.assign(teacher, second, second);

        assertThat(supervisorOf(teacher)).contains(second);
        assertThat(jdbc.queryForObject("select count(*) from person_supervisor where person_id = ?", Integer.class, teacher)).isEqualTo(1);
    }

    @Test
    void givenAPerson_whenAssigningThemAsTheirOwnSupervisor_thenItIsRejectedAndNothingChanges() {
        Long person = insertPerson("31000007");

        assertThatThrownBy(() -> supervisorAssigner.assign(person, person, person))
                .isInstanceOf(InvalidSupervisionException.class);

        assertThat(personSupervisorRepository.findById(person)).isEmpty();
    }

    @Test
    void givenAToB_whenAssigningAUnderB_thenTheCycleIsRejected() {
        Long personA = insertPerson("31000008");
        Long personB = insertPerson("31000009");
        supervisorAssigner.assign(personB, personA, personA);

        assertThatThrownBy(() -> supervisorAssigner.assign(personA, personB, personA))
                .isInstanceOf(InvalidSupervisionException.class);

        assertThat(supervisorOf(personA)).isEmpty();
    }

    @Test
    void givenAChainOfThree_whenClosingItIntoACycle_thenItIsRejected() {
        Long top = insertPerson("31000010");
        Long middle = insertPerson("31000011");
        Long bottom = insertPerson("31000012");
        supervisorAssigner.assign(middle, top, top);
        supervisorAssigner.assign(bottom, middle, top);

        assertThatThrownBy(() -> supervisorAssigner.assign(top, bottom, top))
                .isInstanceOf(InvalidSupervisionException.class);
    }

    @Test
    void givenAChainOfFourLevels_whenAddingAFifth_thenItIsRejected() {
        Long levelOne = insertPerson("31000013");
        Long levelTwo = insertPerson("31000014");
        Long levelThree = insertPerson("31000015");
        Long levelFour = insertPerson("31000016");
        Long levelFive = insertPerson("31000017");
        supervisorAssigner.assign(levelTwo, levelOne, levelOne);
        supervisorAssigner.assign(levelThree, levelTwo, levelOne);
        supervisorAssigner.assign(levelFour, levelThree, levelOne);

        assertThatThrownBy(() -> supervisorAssigner.assign(levelFive, levelFour, levelOne))
                .isInstanceOf(InvalidSupervisionException.class);

        assertThat(supervisorOf(levelFive)).isEmpty();
    }

    @Test
    void givenAPersonWithTwoLevelsBelow_whenMovingThemUnderAChainOfThree_thenTheTotalDepthIsRejected() {
        Long levelOne = insertPerson("31000018");
        Long levelTwo = insertPerson("31000019");
        Long levelThree = insertPerson("31000020");
        Long branchHead = insertPerson("31000021");
        Long branchMiddle = insertPerson("31000022");
        Long branchLeaf = insertPerson("31000023");
        supervisorAssigner.assign(levelTwo, levelOne, levelOne);
        supervisorAssigner.assign(levelThree, levelTwo, levelOne);
        supervisorAssigner.assign(branchMiddle, branchHead, levelOne);
        supervisorAssigner.assign(branchLeaf, branchMiddle, levelOne);

        assertThatThrownBy(() -> supervisorAssigner.assign(branchHead, levelThree, levelOne))
                .isInstanceOf(InvalidSupervisionException.class);

        assertThat(supervisorOf(branchHead)).isEmpty();
    }

    @Test
    void givenAPersonWithoutSupervisorRow_whenClearingTheSupervisor_thenTheyDependOnTheAdministrator() {
        Long person = insertPerson("31000024");
        Long supervisor = insertPerson("31000025");
        supervisorAssigner.assign(person, supervisor, supervisor);

        supervisorAssigner.clear(person, supervisor);

        assertThat(supervisorOf(person)).isEmpty();
        assertThat(personSupervisorRepository.findById(person)).isPresent();
    }

    private Optional<Long> supervisorOf(Long personId) {
        return personSupervisorRepository.findById(personId).map(link -> link.getSupervisorId());
    }

    private Long insertPerson(String dni) {
        jdbc.update("insert into address default values");
        Long addressId = jdbc.queryForObject("select max(id) from address", Long.class);
        jdbc.update("insert into person (name, last_name, dni, email, username, address_id, status) values ('Seed', 'Person', ?, ?, ?, ?, 'ACTIVE')",
                dni, dni + "@example.com", "seed." + dni, addressId);
        return jdbc.queryForObject("select max(id) from person", Long.class);
    }
}

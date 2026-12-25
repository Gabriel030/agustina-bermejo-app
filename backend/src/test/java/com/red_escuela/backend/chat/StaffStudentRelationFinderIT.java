package com.red_escuela.backend.chat;

import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.chat.specialist.StaffStudentRelationFinder;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.repository.RoleRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class StaffStudentRelationFinderIT extends AbstractIntegrationTest {

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private StaffStudentRelationFinder relationFinder;

    private ChatTestFixtures fixtures;
    private SubjectSection section;
    private Person student;

    @BeforeEach
    void seedAStudentEnrolledInASection() {
        fixtures = new ChatTestFixtures(entityManager, roleRepository);
        section = fixtures.activeSection();
        student = fixtures.studentPerson();
        fixtures.enroll(student, section);
    }

    @Test
    void theTeacherOfTheStudentSectionServesTheStudent() {
        Person teacher = fixtures.teacherOf(section);

        assertThat(relationFinder.staffServesStudent(teacher.getId(), student.getId())).isTrue();
    }

    @Test
    void aTeacherOfAnotherSectionDoesNotServeTheStudent() {
        Person otherTeacher = fixtures.teacherOf(fixtures.activeSection());

        assertThat(relationFinder.staffServesStudent(otherTeacher.getId(), student.getId())).isFalse();
    }

    @Test
    void thePreceptorAssignedToTheStudentSectionServesTheStudent() {
        Person preceptor = fixtures.preceptorOf(section);

        assertThat(relationFinder.staffServesStudent(preceptor.getId(), student.getId())).isTrue();
    }

    @Test
    void aPreceptorAssignedToAnotherSectionDoesNotServeTheStudent() {
        Person preceptor = fixtures.preceptorOf(fixtures.activeSection());

        assertThat(relationFinder.staffServesStudent(preceptor.getId(), student.getId())).isFalse();
    }

    @Test
    void aStudentIsNeverServedByAnotherStudent() {
        Person classmate = fixtures.studentPerson();
        fixtures.enroll(classmate, section);

        assertThat(relationFinder.staffServesStudent(classmate.getId(), student.getId())).isFalse();
    }

    @Test
    void aPersonWithoutStudentRecordIsNotServed() {
        Person teacher = fixtures.teacherOf(section);
        Person administrative = fixtures.personWithRole("ADMINISTRATIVO");

        assertThat(relationFinder.staffServesStudent(teacher.getId(), administrative.getId())).isFalse();
        assertThat(relationFinder.isStudent(administrative.getId())).isFalse();
        assertThat(relationFinder.isStudent(student.getId())).isTrue();
    }
}

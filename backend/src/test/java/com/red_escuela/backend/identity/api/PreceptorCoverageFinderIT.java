package com.red_escuela.backend.identity.api;

import com.red_escuela.backend.identity.events.OrphanedPreceptorAssignment;
import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.CourseSubject;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.PreceptorAssignment;
import com.red_escuela.backend.identity.repository.PreceptorAssignmentRepository;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class PreceptorCoverageFinderIT extends AbstractIntegrationTest {

    @Autowired private PreceptorCoverageFinder finder;
    @Autowired private PreceptorAssignmentRepository assignments;
    @Autowired private EntityManager entityManager;

    private CycleTestFixtures fixtures;
    private Term term;
    private Person activePreceptor;
    private Person otherActivePreceptor;
    private Person withdrawnPreceptor;
    private Person otherWithdrawnPreceptor;

    @BeforeEach
    void seed() {
        fixtures = new CycleTestFixtures(entityManager);
        term = fixtures.term(2040 + (int) (System.nanoTime() % 50));
        activePreceptor = fixtures.person();
        otherActivePreceptor = fixtures.person();
        withdrawnPreceptor = fixtures.person();
        withdrawnPreceptor.setStatus(StatusType.INACTIVE);
        otherWithdrawnPreceptor = fixtures.person();
        otherWithdrawnPreceptor.setStatus(StatusType.INACTIVE);
        entityManager.flush();
    }

    @Test
    void orphanedAssignmentsOfAWithdrawnPersonCoverEveryTargetKindAndAreReadOnly() {
        Course course = persistCourse();
        CourseSubjectSection courseSection = persistCourseSection(course);
        SubjectSection subjectSection = persistSubjectSection();
        assign(withdrawnPreceptor, PreceptorAssignment.builder().courseId(course.getId()));
        assign(withdrawnPreceptor, PreceptorAssignment.builder().courseSectionId(courseSection.getId()));
        assign(withdrawnPreceptor, PreceptorAssignment.builder().subjectSectionId(subjectSection.getId()));
        long rowsBefore = assignments.count();

        List<OrphanedPreceptorAssignment> orphaned = finder.orphanedAssignmentsOf(withdrawnPreceptor.getId());

        assertThat(orphaned).extracting(OrphanedPreceptorAssignment::kind, OrphanedPreceptorAssignment::targetId)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple(PreceptorTargetKind.COURSE, course.getId()),
                        org.assertj.core.groups.Tuple.tuple(PreceptorTargetKind.COURSE_SECTION, courseSection.getId()),
                        org.assertj.core.groups.Tuple.tuple(PreceptorTargetKind.SUBJECT_SECTION, subjectSection.getId()));
        assertThat(assignments.count()).isEqualTo(rowsBefore);
    }

    @Test
    void anActivePersonHasNoOrphanedAssignments() {
        Course course = persistCourse();
        assign(activePreceptor, PreceptorAssignment.builder().courseId(course.getId()));

        assertThat(finder.orphanedAssignmentsOf(activePreceptor.getId())).isEmpty();
        assertThat(finder.allOrphanedAssignments()).extracting(OrphanedPreceptorAssignment::personId)
                .doesNotContain(activePreceptor.getId());
    }

    @Test
    void allOrphanedAssignmentsIncludesTheOnesOfEveryWithdrawnPerson() {
        Course first = persistCourse();
        Course second = persistCourse();
        assign(withdrawnPreceptor, PreceptorAssignment.builder().courseId(first.getId()));
        assign(otherWithdrawnPreceptor, PreceptorAssignment.builder().courseId(second.getId()));

        assertThat(finder.allOrphanedAssignments()).extracting(OrphanedPreceptorAssignment::targetId)
                .contains(first.getId(), second.getId());
    }

    @Test
    void courseWithOneActiveAndOneWithdrawnPreceptorIsCovered() {
        Course course = persistCourse();
        assign(activePreceptor, PreceptorAssignment.builder().courseId(course.getId()));
        assign(withdrawnPreceptor, PreceptorAssignment.builder().courseId(course.getId()));

        assertThat(finder.courseIdsWithoutActivePreceptor(List.of(course.getId()))).isEmpty();
    }

    @Test
    void courseWithOnlyWithdrawnPreceptorsIsUncovered() {
        Course course = persistCourse();
        assign(withdrawnPreceptor, PreceptorAssignment.builder().courseId(course.getId()));
        assign(otherWithdrawnPreceptor, PreceptorAssignment.builder().courseId(course.getId()));

        assertThat(finder.courseIdsWithoutActivePreceptor(List.of(course.getId()))).containsExactly(course.getId());
    }

    @Test
    void targetsWithoutAnyAssignmentAreUncoveredToo() {
        Course course = persistCourse();
        CourseSubjectSection courseSection = persistCourseSection(course);
        SubjectSection subjectSection = persistSubjectSection();

        assertThat(finder.courseIdsWithoutActivePreceptor(List.of(course.getId()))).containsExactly(course.getId());
        assertThat(finder.courseSectionIdsWithoutActivePreceptor(List.of(courseSection.getId()))).containsExactly(courseSection.getId());
        assertThat(finder.subjectSectionIdsWithoutActivePreceptor(List.of(subjectSection.getId()))).containsExactly(subjectSection.getId());
    }

    @Test
    void sectionsAreCoveredWhenAnyAssignedPreceptorIsActive() {
        Course course = persistCourse();
        CourseSubjectSection covered = persistCourseSection(course);
        CourseSubjectSection uncovered = persistCourseSection(course);
        SubjectSection coveredSubject = persistSubjectSection();
        SubjectSection uncoveredSubject = persistSubjectSection();
        assign(otherActivePreceptor, PreceptorAssignment.builder().courseSectionId(covered.getId()));
        assign(withdrawnPreceptor, PreceptorAssignment.builder().courseSectionId(covered.getId()));
        assign(withdrawnPreceptor, PreceptorAssignment.builder().courseSectionId(uncovered.getId()));
        assign(activePreceptor, PreceptorAssignment.builder().subjectSectionId(coveredSubject.getId()));
        assign(withdrawnPreceptor, PreceptorAssignment.builder().subjectSectionId(uncoveredSubject.getId()));

        assertThat(finder.courseSectionIdsWithoutActivePreceptor(List.of(covered.getId(), uncovered.getId())))
                .containsExactly(uncovered.getId());
        assertThat(finder.subjectSectionIdsWithoutActivePreceptor(List.of(coveredSubject.getId(), uncoveredSubject.getId())))
                .containsExactly(uncoveredSubject.getId());
    }

    private void assign(Person person, PreceptorAssignment.PreceptorAssignmentBuilder target) {
        assignments.saveAndFlush(target.personId(person.getId()).createdBy(activePreceptor.getId()).build());
    }

    private Course persistCourse() {
        Course course = new Course();
        course.setName("Curso cobertura " + System.nanoTime());
        course.setTerm(term);
        course.setIsActive(StatusType.ACTIVE);
        entityManager.persist(course);
        entityManager.flush();
        return course;
    }

    private CourseSubjectSection persistCourseSection(Course course) {
        CourseSubject module = new CourseSubject();
        module.setCourse(course);
        module.setName("Modulo");
        entityManager.persist(module);
        CourseSubjectSection section = new CourseSubjectSection();
        section.setName("Comision " + System.nanoTime());
        section.setCourseSubject(module);
        section.setTerm(term);
        section.setCapacity(20);
        section.setStatus(StatusType.INACTIVE);
        entityManager.persist(section);
        entityManager.flush();
        return section;
    }

    private SubjectSection persistSubjectSection() {
        Program program = fixtures.program();
        AcademicOfferingCycle cycle = fixtures.programCycle(program, term, AcademicOfferingCycleStatus.APPROVED);
        SubjectSection section = fixtures.section(fixtures.subjectInPlanOf(program), term, StatusType.ACTIVE, cycle);
        entityManager.flush();
        return section;
    }
}

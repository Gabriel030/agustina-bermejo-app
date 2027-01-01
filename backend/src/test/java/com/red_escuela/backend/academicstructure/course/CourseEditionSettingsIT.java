package com.red_escuela.backend.academicstructure.course;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.dto.UpdateCourseRequest;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.CourseSubject;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.entity.TeachingMode;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.service.CourseService;
import com.red_escuela.backend.enrollment.api.OnlineOnlyEnrollmentFinder;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.CourseSubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CourseEditionSettingsIT extends AbstractIntegrationTest {

    @Autowired private EntityManager entityManager;
    @Autowired private CourseService courseService;
    @Autowired private OnlineOnlyEnrollmentFinder onlineOnlyEnrollments;

    private CycleTestFixtures fixtures;
    private Term term;

    @BeforeEach
    void seed() {
        fixtures = new CycleTestFixtures(entityManager);
        term = fixtures.term(2062);
    }

    @Test
    @Tag("D-317")
    void onlineOnlyRuleFollowsTheTeachingModeOfTheEnrolledEdition() {
        Course inPerson = course(TeachingMode.IN_PERSON);
        Course online = course(TeachingMode.ONLINE);

        CourseEnrollment onlineEditionOfInPersonCourse = enrolledIn(inPerson, edition(inPerson, TeachingMode.ONLINE));
        CourseEnrollment hybridEditionOfOnlineCourse = enrolledIn(online, edition(online, TeachingMode.HYBRID));
        CourseEnrollment inPersonEditionOfOnlineCourse = enrolledIn(online, edition(online, TeachingMode.IN_PERSON));
        CourseEnrollment legacySectionWithoutEdition = enrolledIn(online, (AcademicOfferingCycle) null);
        CourseEnrollment onlineWithoutModules = enrolledIn(online);
        CourseEnrollment inPersonWithoutModules = enrolledIn(inPerson);
        entityManager.flush();

        List<Long> all = List.of(onlineEditionOfInPersonCourse.getId(), hybridEditionOfOnlineCourse.getId(),
                inPersonEditionOfOnlineCourse.getId(), legacySectionWithoutEdition.getId(), onlineWithoutModules.getId(),
                inPersonWithoutModules.getId());

        assertThat(onlineOnlyEnrollments.findOnlineOnlyCourseEnrollmentIds(all)).containsExactlyInAnyOrder(
                onlineEditionOfInPersonCourse.getId(), legacySectionWithoutEdition.getId(), onlineWithoutModules.getId());
    }

    @Test
    void changingTheCourseSettingsReachesEveryEditionThatIsNotClosed() {
        Course course = course(TeachingMode.IN_PERSON);
        AcademicOfferingCycle open = edition(course, TeachingMode.IN_PERSON);
        AcademicOfferingCycle closed = edition(course, TeachingMode.IN_PERSON);
        closed.setStatus(AcademicOfferingCycleStatus.CLOSED);
        entityManager.flush();

        courseService.update(course.getId(), new UpdateCourseRequest(null, null, 40, null, null,
                TeachingMode.ONLINE, null, null, null, null, null, null, null));

        assertThat(open.getTeachingMode()).isEqualTo(TeachingMode.ONLINE);
        assertThat(open.getCapacity()).isEqualTo(40);
        assertThat(closed.getTeachingMode()).isEqualTo(TeachingMode.IN_PERSON);
        assertThat(closed.getCapacity()).isEqualTo(30);
    }

    @Test
    void changingTheCourseSettingsKeepsWhatAnEditionSetForItself() {
        Course course = course(TeachingMode.IN_PERSON);
        AcademicOfferingCycle ownSettings = edition(course, TeachingMode.HYBRID);
        ownSettings.setCapacity(12);
        entityManager.flush();

        courseService.update(course.getId(), new UpdateCourseRequest(null, null, 40, null, null,
                TeachingMode.ONLINE, null, null, null, null, null, null, null));

        assertThat(ownSettings.getTeachingMode()).isEqualTo(TeachingMode.HYBRID);
        assertThat(ownSettings.getCapacity()).isEqualTo(12);
    }

    private Course course(TeachingMode mode) {
        Course course = new Course();
        course.setName("Curso " + System.nanoTime());
        course.setTerm(term);
        course.setCapacity(30);
        course.setIsActive(StatusType.ACTIVE);
        course.setTeachingMode(mode);
        entityManager.persist(course);
        return course;
    }

    private AcademicOfferingCycle edition(Course course, TeachingMode mode) {
        AcademicOfferingCycle cycle = new AcademicOfferingCycle();
        cycle.assignCourse(course);
        cycle.setTeachingMode(mode);
        cycle.setTerm(term);
        cycle.setStatus(AcademicOfferingCycleStatus.APPROVED);
        cycle.setCreatedBy(fixtures.person());
        cycle.setCreatedAt(LocalDateTime.of(2062, 1, 10, 9, 0));
        entityManager.persist(cycle);
        return cycle;
    }

    private CourseEnrollment enrolledIn(Course course, AcademicOfferingCycle... editions) {
        Institution institution = new Institution();
        institution.setName("Instituto");
        entityManager.persist(institution);
        Student student = new Student();
        student.setPerson(fixtures.person());
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        CourseEnrollment enrollment = new CourseEnrollment();
        enrollment.setStudent(student);
        enrollment.setCourse(course);
        enrollment.setStatus(EnrollmentStatus.ENROLLED);
        enrollment.setEnrollmentDate(LocalDateTime.of(2062, 2, 1, 9, 0));
        if (editions.length > 0 && editions[0] != null) {
            enrollment.setAcademicOfferingCycleId(editions[0].getId());
        }
        entityManager.persist(enrollment);
        for (AcademicOfferingCycle edition : editions) {
            CourseSubject module = new CourseSubject();
            module.setCourse(course);
            module.setName("Modulo " + System.nanoTime());
            module.setStatus(StatusType.ACTIVE);
            entityManager.persist(module);
            CourseSubjectSection section = new CourseSubjectSection();
            section.setName("Comision " + System.nanoTime());
            section.setCourseSubject(module);
            section.setTerm(term);
            section.setCapacity(30);
            section.setStatus(StatusType.ACTIVE);
            section.setAcademicOfferingCycle(edition);
            entityManager.persist(section);
            CourseSubjectSectionEnrollment sectionEnrollment = new CourseSubjectSectionEnrollment();
            sectionEnrollment.setStudent(student);
            sectionEnrollment.setCourseEnrollment(enrollment);
            sectionEnrollment.setCourseSubjectSection(section);
            sectionEnrollment.setStatus(EnrollmentStatus.ENROLLED);
            entityManager.persist(sectionEnrollment);
        }
        return enrollment;
    }
}

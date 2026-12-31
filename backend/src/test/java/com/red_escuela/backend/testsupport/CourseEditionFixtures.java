package com.red_escuela.backend.testsupport;

import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.CourseEditionPeriod;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.identity.entity.Person;

import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;

import java.time.LocalDateTime;

public final class CourseEditionFixtures {

    private CourseEditionFixtures() {
    }

    public static AcademicOfferingCycle newEdition(Course course, Term term, AcademicOfferingCycleStatus status, Person creator) {
        AcademicOfferingCycle edition = new AcademicOfferingCycle();
        edition.setTerm(term);
        edition.assignCourse(course);
        edition.setStatus(status);
        edition.setCreatedBy(creator);
        edition.setCreatedAt(LocalDateTime.of(2026, 1, 10, 10, 0));
        return edition;
    }

    public static Long openEditionFor(EntityManager entityManager, Long courseId) {
        Course course = entityManager.find(Course.class, courseId);
        AcademicOfferingCycle edition = entityManager.createQuery("select c from AcademicOfferingCycle c "
                        + "where c.course.id = :courseId and c.status = :status order by c.id", AcademicOfferingCycle.class)
                .setParameter("courseId", courseId)
                .setParameter("status", AcademicOfferingCycleStatus.APPROVED)
                .getResultStream()
                .findFirst()
                .orElseGet(() -> persistOpenEdition(entityManager, course));
        entityManager.createQuery("select s from CourseSubjectSection s where s.courseSubject.course.id = :courseId "
                        + "and s.academicOfferingCycle is null", CourseSubjectSection.class)
                .setParameter("courseId", courseId)
                .getResultList()
                .forEach(section -> section.setAcademicOfferingCycle(edition));
        return edition.getId();
    }

    private static AcademicOfferingCycle persistOpenEdition(EntityManager entityManager, Course course) {
        Address address = new Address();
        entityManager.persist(address);
        String unique = "E" + System.nanoTime() % 1_000_000_000_000L;
        Person creator = new Person();
        creator.setName("Creadora");
        creator.setLastname("Comision");
        creator.setDni(unique);
        creator.setUsername(unique);
        creator.setEmail(unique + "@example.com");
        creator.setAddress(address);
        creator.setStatus(StatusType.ACTIVE);
        entityManager.persist(creator);
        AcademicOfferingCycle edition = newEdition(course, course.getTerm(), AcademicOfferingCycleStatus.APPROVED, creator);
        edition.setCoursePeriod(new CourseEditionPeriod(null, null, course.getRegistrationStart(), course.getRegistrationEnd()));
        entityManager.persist(edition);
        return edition;
    }
}

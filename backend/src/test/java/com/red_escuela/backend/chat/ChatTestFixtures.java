package com.red_escuela.backend.chat;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.SubjectSectionInstructor;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class ChatTestFixtures {

    private final EntityManager entityManager;
    private final RoleRepository roleRepository;
    private final CycleTestFixtures cycleFixtures;

    public ChatTestFixtures(EntityManager entityManager, RoleRepository roleRepository) {
        this.entityManager = entityManager;
        this.roleRepository = roleRepository;
        this.cycleFixtures = new CycleTestFixtures(entityManager);
    }

    public Person personWithRole(String roleName) {
        Person person = cycleFixtures.person();
        Role role = roleRepository.findByName(roleName).orElseThrow();
        person.getRoles().add(role);
        entityManager.flush();
        return person;
    }

    public Student studentOf(Person person) {
        Institution institution = new Institution();
        institution.setName("Instituto de prueba");
        entityManager.persist(institution);
        Student student = new Student();
        student.setPerson(person);
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        entityManager.flush();
        return student;
    }

    public Person studentPerson() {
        Person person = personWithRole("ALUMNO");
        studentOf(person);
        return person;
    }

    public SubjectSection activeSection() {
        Term term = cycleFixtures.term(LocalDate.now().getYear() + 1);
        var cycle = cycleFixtures.programCycle(cycleFixtures.program(), term, AcademicOfferingCycleStatus.APPROVED);
        SubjectSection section = cycleFixtures.section(cycleFixtures.subject(), term, StatusType.ACTIVE, cycle);
        entityManager.flush();
        return section;
    }

    public Person teacherOf(SubjectSection section) {
        Person person = personWithRole("DOCENTE");
        Instructor instructor = new Instructor();
        instructor.setPerson(person);
        entityManager.persist(instructor);
        SubjectSectionInstructor assignment = new SubjectSectionInstructor();
        assignment.setSection(section);
        assignment.setInstructor(instructor);
        assignment.setRole(InstructorRole.LEAD);
        entityManager.persist(assignment);
        entityManager.flush();
        return person;
    }

    public Person teacherWithoutSections() {
        Person person = personWithRole("DOCENTE");
        Instructor instructor = new Instructor();
        instructor.setPerson(person);
        entityManager.persist(instructor);
        entityManager.flush();
        return person;
    }

    public Person preceptorOf(SubjectSection section) {
        Person person = personWithRole("PRECEPTOR");
        entityManager.flush();
        entityManager.createNativeQuery("insert into preceptor_assignment (person_id, subject_section_id, created_by) values (?1, ?2, ?1)")
                .setParameter(1, person.getId())
                .setParameter(2, section.getId())
                .executeUpdate();
        return person;
    }

    public void enroll(Person studentPerson, SubjectSection section) {
        Student student = entityManager.createQuery("select s from Student s where s.person.id = :personId", Student.class)
                .setParameter("personId", studentPerson.getId())
                .getSingleResult();
        ProgramEnrollment programEnrollment = new ProgramEnrollment();
        programEnrollment.setStudent(student);
        programEnrollment.setProgram(cycleFixtures.program());
        programEnrollment.setStatus(ProgramEnrollmentStatus.ENROLLED);
        programEnrollment.setEnrollmentDate(LocalDateTime.now());
        entityManager.persist(programEnrollment);
        SubjectSectionEnrollment enrollment = new SubjectSectionEnrollment();
        enrollment.setStudent(student);
        enrollment.setProgramEnrollment(programEnrollment);
        enrollment.setSubjectSection(section);
        enrollment.setStatus(EnrollmentStatus.IN_PROGRESS);
        enrollment.setEnrolledAt(LocalDateTime.now());
        enrollment.setAttemptNumber(1);
        entityManager.persist(enrollment);
        entityManager.flush();
    }
}

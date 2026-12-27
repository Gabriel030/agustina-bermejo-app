package com.red_escuela.backend.enrollment.controller;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Classroom;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Role;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.identity.infrastructure.JwtService;
import com.red_escuela.backend.identity.repository.RoleRepository;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class StudentSectionSlotsIT extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private RoleRepository roleRepository;
    @Autowired
    private JwtService jwtService;

    @Test
    void givenSectionWithTwoSlots_whenStudentListsSubjectSections_thenSlotsAreReturnedInOrder() throws Exception {
        CycleTestFixtures fixtures = new CycleTestFixtures(entityManager);
        Program program = fixtures.program();
        Term term = fixtures.term(2051);
        AcademicOfferingCycle cycle = fixtures.programCycle(program, term, AcademicOfferingCycleStatus.APPROVED);
        Subject subject = fixtures.subject();
        SubjectSection withSlots = fixtures.section(subject, term, StatusType.ACTIVE, cycle);
        SubjectSection withoutSlots = fixtures.section(subject, term, StatusType.ACTIVE, cycle);
        Classroom classroom = fixtures.classroom(30);
        fixtures.slot(withSlots, classroom, DayOfWeek.TUESDAY, LocalTime.of(18, 0), LocalTime.of(20, 0));
        fixtures.slot(withSlots, classroom, DayOfWeek.THURSDAY, LocalTime.of(18, 0), LocalTime.of(20, 0));
        Student student = student(fixtures);
        entityManager.flush();

        mockMvc.perform(get("/subjects/" + subject.getId() + "/sections?status=ACTIVE")
                        .header("Authorization", "Bearer " + studentToken(student)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id==" + withSlots.getId() + ")].slots.length()").value(2))
                .andExpect(jsonPath("$[?(@.id==" + withSlots.getId() + ")].slots[0].dayOfWeek").value("TUESDAY"))
                .andExpect(jsonPath("$[?(@.id==" + withSlots.getId() + ")].slots[0].startTime").value("18:00:00"))
                .andExpect(jsonPath("$[?(@.id==" + withSlots.getId() + ")].slots[0].endTime").value("20:00:00"))
                .andExpect(jsonPath("$[?(@.id==" + withSlots.getId() + ")].slots[1].dayOfWeek").value("THURSDAY"))
                .andExpect(jsonPath("$[?(@.id==" + withoutSlots.getId() + ")].slots.length()").value(0));
    }

    @Test
    void givenEnrollmentsInSectionsWithAndWithoutSlots_whenStudentListsOwnEnrollments_thenEachCarriesItsSlots() throws Exception {
        CycleTestFixtures fixtures = new CycleTestFixtures(entityManager);
        Program program = fixtures.program();
        Term term = fixtures.term(2052);
        AcademicOfferingCycle cycle = fixtures.programCycle(program, term, AcademicOfferingCycleStatus.APPROVED);
        SubjectSection withSlots = fixtures.section(fixtures.subject(), term, StatusType.ACTIVE, cycle);
        SubjectSection withoutSlots = fixtures.section(fixtures.subject(), term, StatusType.ACTIVE, cycle);
        Classroom classroom = fixtures.classroom(30);
        fixtures.slot(withSlots, classroom, DayOfWeek.TUESDAY, LocalTime.of(18, 0), LocalTime.of(20, 0));
        fixtures.slot(withSlots, classroom, DayOfWeek.THURSDAY, LocalTime.of(18, 0), LocalTime.of(20, 0));
        Student student = student(fixtures);
        ProgramEnrollment programEnrollment = programEnrollment(student, program);
        enroll(student, programEnrollment, withSlots);
        enroll(student, programEnrollment, withoutSlots);
        entityManager.flush();

        mockMvc.perform(get("/me/section-enrollments").header("Authorization", "Bearer " + studentToken(student)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.sectionId==" + withSlots.getId() + ")].slots.length()").value(2))
                .andExpect(jsonPath("$[?(@.sectionId==" + withSlots.getId() + ")].slots[0].dayOfWeek").value("TUESDAY"))
                .andExpect(jsonPath("$[?(@.sectionId==" + withSlots.getId() + ")].slots[1].dayOfWeek").value("THURSDAY"))
                .andExpect(jsonPath("$[?(@.sectionId==" + withoutSlots.getId() + ")].slots.length()").value(0));
    }

    private Student student(CycleTestFixtures fixtures) {
        Institution institution = new Institution();
        institution.setName("Instituto");
        entityManager.persist(institution);
        Student student = new Student();
        student.setPerson(fixtures.person());
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        return student;
    }

    private ProgramEnrollment programEnrollment(Student student, Program program) {
        ProgramEnrollment programEnrollment = new ProgramEnrollment();
        programEnrollment.setStudent(student);
        programEnrollment.setProgram(program);
        programEnrollment.setStatus(ProgramEnrollmentStatus.ENROLLED);
        programEnrollment.setEnrollmentDate(LocalDateTime.now());
        entityManager.persist(programEnrollment);
        return programEnrollment;
    }

    private void enroll(Student student, ProgramEnrollment programEnrollment, SubjectSection section) {
        SubjectSectionEnrollment enrollment = new SubjectSectionEnrollment();
        enrollment.setProgramEnrollment(programEnrollment);
        enrollment.setStudent(student);
        enrollment.setSubjectSection(section);
        enrollment.setStatus(EnrollmentStatus.IN_PROGRESS);
        enrollment.setEnrolledAt(LocalDateTime.now());
        enrollment.setAttemptNumber(1);
        entityManager.persist(enrollment);
    }

    private String studentToken(Student student) {
        Person person = student.getPerson();
        Role role = roleRepository.findByName("ALUMNO").orElseThrow();
        person.getRoles().add(role);
        entityManager.flush();
        return jwtService.generateAccessToken(person);
    }
}

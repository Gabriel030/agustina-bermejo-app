package com.red_escuela.backend.evaluation.controller;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.CourseSubject;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.TeachingMode;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.CourseSubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistrationStatus;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ManualExamBoardRegistrationCandidatesIT extends AbstractIntegrationTest {

    private static final RequestPostProcessor ADMINISTRATIVO = user("8").roles("ADMINISTRATIVO");
    private static final RequestPostProcessor ALUMNO = user("9").roles("ALUMNO");
    private static final String CANDIDATES_URL = "/exam-boards/{id}/manual-registration-candidates";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EntityManager entityManager;

    private CycleTestFixtures fixtures;
    private Term term;
    private Institution institution;
    private Program program;
    private Subject subject;
    private ExamBoard programBoard;

    @BeforeEach
    void seedBoard() {
        fixtures = new CycleTestFixtures(entityManager);
        term = fixtures.term(2171);
        institution = new Institution();
        institution.setName("Instituto de prueba");
        entityManager.persist(institution);
        program = fixtures.program();
        subject = fixtures.subject();
        programBoard = board();
        programBoard.setSubject(subject);
        entityManager.persist(programBoard);
    }

    @Test
    void givenNameQuery_whenListingCandidates_thenOnlyMatchingRegularStudentsAreReturned() throws Exception {
        Student matching = student("Zulema", "Quintanilla", "30111222");
        Student other = student("Bernardo", "Ortigoza", "30333444");
        SubjectSectionEnrollment enrollment = programEnrollment(matching, subject, EnrollmentStatus.REGULAR);
        programEnrollment(other, subject, EnrollmentStatus.REGULAR);
        entityManager.flush();

        listCandidates(programBoard, "zulema")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(25))
                .andExpect(jsonPath("$.items[0].personId").value(matching.getPerson().getId()))
                .andExpect(jsonPath("$.items[0].name").value("Zulema"))
                .andExpect(jsonPath("$.items[0].lastname").value("Quintanilla"))
                .andExpect(jsonPath("$.items[0].dni").value("30111222"))
                .andExpect(jsonPath("$.items[0].enrollmentKind").value("PROGRAM"))
                .andExpect(jsonPath("$.items[0].programSectionEnrollmentId").value(enrollment.getId()))
                .andExpect(jsonPath("$.items[0].courseSectionEnrollmentId").doesNotExist())
                .andExpect(jsonPath("$.items[0].programOrCourseName").value(program.getName()))
                .andExpect(jsonPath("$.items[0].alreadyRegistered").value(false));
    }

    @Test
    void givenFullNameQuery_whenListingCandidates_thenNameAndLastnameTogetherMatch() throws Exception {
        programEnrollment(student("Zulema", "Quintanilla", "30111222"), subject, EnrollmentStatus.REGULAR);
        entityManager.flush();

        listCandidates(programBoard, "Zulema Quintanilla")
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void givenDniQuery_whenListingCandidates_thenTheStudentWithThatDniIsReturned() throws Exception {
        Student matching = student("Zulema", "Quintanilla", "30111222");
        programEnrollment(matching, subject, EnrollmentStatus.REGULAR);
        programEnrollment(student("Bernardo", "Ortigoza", "30333444"), subject, EnrollmentStatus.REGULAR);
        entityManager.flush();

        listCandidates(programBoard, "3011122")
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].dni").value("30111222"));
    }

    @Test
    void givenStudentsWithoutRegularEnrollmentInTheSubject_whenListingCandidates_thenTheyAreExcluded() throws Exception {
        programEnrollment(student("Zulema", "Withdrawn", "30111001"), subject, EnrollmentStatus.WITHDRAWN);
        programEnrollment(student("Zulema", "Attending", "30111002"), subject, EnrollmentStatus.IN_PROGRESS);
        programEnrollment(student("Zulema", "Approved", "30111003"), subject, EnrollmentStatus.APPROVED);
        programEnrollment(student("Zulema", "OtherSubject", "30111004"), fixtures.subject(), EnrollmentStatus.REGULAR);
        programEnrollment(student("Zulema", "Regular", "30111005"), subject, EnrollmentStatus.REGULAR);
        entityManager.flush();

        listCandidates(programBoard, "zulema")
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].lastname").value("Regular"));
    }

    @Test
    void givenStudentWithInactiveProgramEnrollment_whenListingCandidates_thenTheyAreExcluded() throws Exception {
        Student student = student("Zulema", "Dropped", "30111006");
        SubjectSectionEnrollment enrollment = programEnrollment(student, subject, EnrollmentStatus.REGULAR);
        enrollment.getProgramEnrollment().setStatus(ProgramEnrollmentStatus.WITHDRAWN);
        enrollment.getProgramEnrollment().setWithdrawalEffectiveDate(LocalDate.of(2171, 5, 1));
        enrollment.getProgramEnrollment().setWithdrawalRegisteredOn(LocalDate.of(2171, 5, 1));
        entityManager.flush();

        listCandidates(programBoard, "zulema").andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void givenStudentAlreadyRegisteredInTheBoard_whenListingCandidates_thenAlreadyRegisteredIsTrue() throws Exception {
        Student registered = student("Zulema", "Registered", "30111007");
        Student free = student("Zulema", "Free", "30111008");
        Student withdrawn = student("Zulema", "Withdrawn", "30111009");
        register(programBoard, programEnrollment(registered, subject, EnrollmentStatus.REGULAR), ExamBoardRegistrationStatus.REGISTERED);
        programEnrollment(free, subject, EnrollmentStatus.REGULAR);
        register(programBoard, programEnrollment(withdrawn, subject, EnrollmentStatus.REGULAR), ExamBoardRegistrationStatus.WITHDRAWN);
        entityManager.flush();

        listCandidates(programBoard, "zulema")
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.items[?(@.lastname == 'Registered')].alreadyRegistered").value(true))
                .andExpect(jsonPath("$.items[?(@.lastname == 'Free')].alreadyRegistered").value(false))
                .andExpect(jsonPath("$.items[?(@.lastname == 'Withdrawn')].alreadyRegistered").value(false));
    }

    @Test
    void givenQueryShorterThanTwoCharacters_whenListingCandidates_thenAnEmptyPageIsReturned() throws Exception {
        programEnrollment(student("Zulema", "Quintanilla", "30111222"), subject, EnrollmentStatus.REGULAR);
        entityManager.flush();

        listCandidates(programBoard, "z")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0))
                .andExpect(jsonPath("$.items").isEmpty());
    }

    @Test
    void givenManyMatches_whenListingCandidates_thenThePageHonoursSizeAndTotal() throws Exception {
        programEnrollment(student("Zulema", "Alfa", "30111011"), subject, EnrollmentStatus.REGULAR);
        programEnrollment(student("Zulema", "Beta", "30111012"), subject, EnrollmentStatus.REGULAR);
        programEnrollment(student("Zulema", "Gamma", "30111013"), subject, EnrollmentStatus.REGULAR);
        entityManager.flush();

        mockMvc.perform(get(CANDIDATES_URL, programBoard.getId()).with(ADMINISTRATIVO)
                        .param("query", "zulema").param("page", "1").param("size", "2"))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].lastname").value("Gamma"));
    }

    @Test
    void givenCourseBoard_whenListingCandidates_thenCourseEnrollmentsAreReturnedWithTheCourseName() throws Exception {
        Course course = course();
        CourseSubject module = module(course);
        Student student = student("Zulema", "Cursante", "30111014");
        CourseSubjectSectionEnrollment enrollment = courseEnrollment(student, course, module, EnrollmentStatus.REGULAR);
        ExamBoard courseBoard = board();
        courseBoard.setCourseSubject(module);
        entityManager.persist(courseBoard);
        entityManager.flush();

        listCandidates(courseBoard, "zulema")
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].enrollmentKind").value("COURSE"))
                .andExpect(jsonPath("$.items[0].courseSectionEnrollmentId").value(enrollment.getId()))
                .andExpect(jsonPath("$.items[0].programSectionEnrollmentId").doesNotExist())
                .andExpect(jsonPath("$.items[0].programOrCourseName").value(course.getName()));
    }

    @Test
    void givenUnknownBoard_whenListingCandidates_thenNotFound() throws Exception {
        mockMvc.perform(get(CANDIDATES_URL, 999999999L).with(ADMINISTRATIVO).param("query", "zulema"))
                .andExpect(status().isNotFound());
    }

    @Test
    void givenStudentRole_whenListingCandidates_thenForbidden() throws Exception {
        mockMvc.perform(get(CANDIDATES_URL, programBoard.getId()).with(ALUMNO).param("query", "zulema"))
                .andExpect(status().isForbidden());
    }

    private ResultActions listCandidates(ExamBoard board, String query) throws Exception {
        return mockMvc.perform(get(CANDIDATES_URL, board.getId()).with(ADMINISTRATIVO).param("query", query));
    }

    private Student student(String name, String lastname, String dni) {
        Person person = fixtures.person();
        person.setName(name);
        person.setLastname(lastname);
        person.setDni(dni);
        Student student = new Student();
        student.setPerson(person);
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        return student;
    }

    private SubjectSectionEnrollment programEnrollment(Student student, Subject enrolledSubject, EnrollmentStatus status) {
        ProgramEnrollment parent = new ProgramEnrollment();
        parent.setStudent(student);
        parent.setProgram(program);
        parent.setStatus(ProgramEnrollmentStatus.ENROLLED);
        parent.setEnrollmentDate(LocalDateTime.now());
        entityManager.persist(parent);
        var cycle = fixtures.programCycle(program, term, AcademicOfferingCycleStatus.APPROVED);
        SubjectSection section = fixtures.section(enrolledSubject, term, StatusType.ACTIVE, cycle);
        SubjectSectionEnrollment enrollment = new SubjectSectionEnrollment();
        enrollment.setStudent(student);
        enrollment.setProgramEnrollment(parent);
        enrollment.setSubjectSection(section);
        enrollment.setStatus(status);
        enrollment.setEnrolledAt(LocalDateTime.now());
        enrollment.setAttemptNumber(1);
        entityManager.persist(enrollment);
        return enrollment;
    }

    private Course course() {
        Course course = new Course();
        course.setName("Curso " + System.nanoTime());
        course.setTerm(term);
        course.setCapacity(30);
        course.setIsActive(StatusType.ACTIVE);
        course.setTeachingMode(TeachingMode.ONLINE);
        entityManager.persist(course);
        return course;
    }

    private CourseSubject module(Course course) {
        CourseSubject module = new CourseSubject();
        module.setCourse(course);
        module.setName("Módulo " + System.nanoTime());
        module.setStatus(StatusType.ACTIVE);
        entityManager.persist(module);
        return module;
    }

    private CourseSubjectSectionEnrollment courseEnrollment(Student student, Course course, CourseSubject module, EnrollmentStatus status) {
        CourseEnrollment parent = new CourseEnrollment();
        parent.setStudent(student);
        parent.setCourse(course);
        parent.setStatus(EnrollmentStatus.ENROLLED);
        parent.setEnrollmentDate(LocalDateTime.now());
        entityManager.persist(parent);
        CourseSubjectSection section = new CourseSubjectSection();
        section.setName("Comisión " + System.nanoTime());
        section.setCourseSubject(module);
        section.setTerm(term);
        section.setCapacity(20);
        section.setStatus(StatusType.ACTIVE);
        entityManager.persist(section);
        CourseSubjectSectionEnrollment enrollment = new CourseSubjectSectionEnrollment();
        enrollment.setStudent(student);
        enrollment.setCourseEnrollment(parent);
        enrollment.setCourseSubjectSection(section);
        enrollment.setStatus(status);
        enrollment.setEnrolledAt(LocalDateTime.now());
        enrollment.setAttemptNumber(1);
        entityManager.persist(enrollment);
        return enrollment;
    }

    private ExamBoard board() {
        ExamBoard board = new ExamBoard();
        board.setTerm(term);
        board.setExamDate(LocalDateTime.of(2171, 6, 15, 9, 0));
        board.setClassroom("Aula 1");
        board.setStatus(ExamBoardStatus.SCHEDULED);
        return board;
    }

    private void register(ExamBoard board, SubjectSectionEnrollment enrollment, ExamBoardRegistrationStatus status) {
        ExamBoardRegistration registration = new ExamBoardRegistration();
        registration.setExamBoard(board);
        registration.setProgramSubjectSectionEnrollment(enrollment);
        registration.setStatus(status);
        registration.setRegisteredAt(LocalDateTime.of(2171, 6, 1, 9, 0));
        entityManager.persist(registration);
    }
}

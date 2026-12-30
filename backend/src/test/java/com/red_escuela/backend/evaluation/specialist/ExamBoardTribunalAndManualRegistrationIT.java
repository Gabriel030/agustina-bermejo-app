package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.CourseSubject;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSectionInstructor;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.CourseSubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.evaluation.domain.ExamBoardTribunalChangeType;
import com.red_escuela.backend.evaluation.domain.ExamBoardTribunalComposition;
import com.red_escuela.backend.evaluation.dto.CreateExamBoardRequest;
import com.red_escuela.backend.evaluation.dto.ExamBoardRegistrationSummaryResponse;
import com.red_escuela.backend.evaluation.dto.ExamBoardTribunalChangeResponse;
import com.red_escuela.backend.evaluation.dto.UpdateExamBoardSettingsRequest;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardDefaultPresidentMode;
import com.red_escuela.backend.evaluation.entity.ExamBoardInstructor;
import com.red_escuela.backend.evaluation.entity.ExamBoardManualRegistrationCheck;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
import com.red_escuela.backend.evaluation.entity.ExamBoardTribunalRole;
import com.red_escuela.backend.evaluation.exception.ExamBoardManualRegistrationReasonRequiredException;
import com.red_escuela.backend.evaluation.exception.ExamBoardRegistrationWindowClosedException;
import com.red_escuela.backend.evaluation.repository.ExamBoardInstructorRepository;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ExamBoardTribunalAndManualRegistrationIT extends AbstractIntegrationTest {

    private static final AtomicInteger DNI_SEQUENCE = new AtomicInteger(83000000);

    @Autowired
    private ExamBoardTribunalAssigner tribunalAssigner;
    @Autowired
    private ExamBoardTribunalEditor tribunalEditor;
    @Autowired
    private ExamBoardTribunalHistoryReader historyReader;
    @Autowired
    private ExamBoardBookAndFolioRecorder bookAndFolioRecorder;
    @Autowired
    private ExamBoardSettingsEditor settingsEditor;
    @Autowired
    private ExamBoardManager examBoardManager;
    @Autowired
    private ExamBoardManualRegistrar manualRegistrar;
    @Autowired
    private ExamBoardRegistrationSummaryBuilder summaryBuilder;
    @Autowired
    private ExamBoardInstructorRepository examBoardInstructorRepository;
    @Autowired
    private EntityManager entityManager;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private record World(Term term, Course course, CourseSubject courseSubject, CourseSubjectSection section) {
    }

    private Person persistPerson(String name) {
        String dni = String.valueOf(DNI_SEQUENCE.incrementAndGet());
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName(name);
        person.setLastname(dni);
        person.setDni(dni);
        person.setUsername(dni);
        person.setEmail(dni + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        entityManager.persist(person);
        return person;
    }

    private void actAs(Person person) {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(person.getId().toString(), "n/a", List.of()));
    }

    private World world() {
        Term term = com.red_escuela.backend.testsupport.TermFixtures.newTerm();
        term.setYear(2026);
        term.setDescription("2026-1C");
        term.setStatus(StatusType.ACTIVE);
        entityManager.persist(term);
        Course course = new Course();
        course.setName("Curso de tribunal");
        course.setTerm(term);
        entityManager.persist(course);
        CourseSubject courseSubject = new CourseSubject();
        courseSubject.setCourse(course);
        courseSubject.setName("Modulo de tribunal");
        entityManager.persist(courseSubject);
        CourseSubjectSection section = new CourseSubjectSection();
        section.setName("Comision de tribunal");
        section.setCourseSubject(courseSubject);
        section.setTerm(term);
        section.setStatus(StatusType.ACTIVE);
        entityManager.persist(section);
        return new World(term, course, courseSubject, section);
    }

    private Instructor teachingInstructor(World world, InstructorRole role) {
        Instructor instructor = new Instructor();
        instructor.setPerson(persistPerson("Docente"));
        entityManager.persist(instructor);
        CourseSubjectSectionInstructor assignment = new CourseSubjectSectionInstructor();
        assignment.setSection(world.section());
        assignment.setInstructor(instructor);
        assignment.setRole(role);
        entityManager.persist(assignment);
        entityManager.flush();
        return instructor;
    }

    private ExamBoard board(World world, LocalDateTime registrationEnd) {
        ExamBoard board = new ExamBoard();
        board.setCourseSubject(world.courseSubject());
        board.setTerm(world.term());
        board.setExamDate(LocalDateTime.now().plusDays(10));
        board.setRegistrationEnd(registrationEnd);
        board.setStatus(ExamBoardStatus.SCHEDULED);
        entityManager.persist(board);
        entityManager.flush();
        return board;
    }

    private long presidentsOf(ExamBoard board) {
        return examBoardInstructorRepository.findByExamBoardId(board.getId()).stream()
                .filter(ExamBoardInstructor::isPresident)
                .count();
    }

    private CourseSubjectSectionEnrollment regularEnrollment(World world) {
        Institution institution = new Institution();
        institution.setName("Instituto de prueba");
        entityManager.persist(institution);
        Student student = new Student();
        student.setPerson(persistPerson("Alumno"));
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        CourseEnrollment courseEnrollment = new CourseEnrollment();
        courseEnrollment.setStudent(student);
        courseEnrollment.setCourse(world.course());
        courseEnrollment.setStatus(EnrollmentStatus.IN_PROGRESS);
        courseEnrollment.setEnrollmentDate(LocalDateTime.now());
        entityManager.persist(courseEnrollment);
        CourseSubjectSectionEnrollment enrollment = new CourseSubjectSectionEnrollment();
        enrollment.setStudent(student);
        enrollment.setCourseEnrollment(courseEnrollment);
        enrollment.setCourseSubjectSection(world.section());
        enrollment.setStatus(EnrollmentStatus.REGULAR);
        enrollment.setEnrolledAt(LocalDateTime.now());
        enrollment.setAttemptNumber(1);
        entityManager.persist(enrollment);
        entityManager.flush();
        return enrollment;
    }

    @Test
    void replacingTheTribunalStoresThePresidentAndTheMembersWithTheirRoles() {
        World world = world();
        ExamBoard board = board(world, null);
        Instructor president = teachingInstructor(world, InstructorRole.LEAD);
        Instructor member = teachingInstructor(world, InstructorRole.ASSISTANT);

        tribunalAssigner.replaceTribunal(board.getId(), ExamBoardTribunalComposition.of(president.getId(), List.of(member.getId())));

        List<ExamBoardInstructor> stored = examBoardInstructorRepository.findByExamBoardId(board.getId());
        assertThat(stored).extracting(a -> a.getInstructor().getId(), ExamBoardInstructor::getRole)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple(president.getId(), ExamBoardTribunalRole.PRESIDENT),
                        org.assertj.core.groups.Tuple.tuple(member.getId(), ExamBoardTribunalRole.MEMBER));
    }

    @Test
    void replacingThePresidentDemotesThePreviousOneAndKeepsExactlyOnePresident() {
        World world = world();
        ExamBoard board = board(world, null);
        Instructor first = teachingInstructor(world, InstructorRole.LEAD);
        Instructor second = teachingInstructor(world, InstructorRole.ASSISTANT);
        tribunalAssigner.replaceTribunal(board.getId(), ExamBoardTribunalComposition.of(first.getId(), List.of(second.getId())));

        tribunalAssigner.replaceTribunal(board.getId(), ExamBoardTribunalComposition.of(second.getId(), List.of(first.getId())));

        assertThat(presidentsOf(board)).isEqualTo(1);
        ExamBoardInstructor newPresident = examBoardInstructorRepository.findByExamBoardId(board.getId()).stream()
                .filter(ExamBoardInstructor::isPresident).findFirst().orElseThrow();
        assertThat(newPresident.getInstructor().getId()).isEqualTo(second.getId());
    }

    @Test
    void replacingThePresidentRecordsWhoAndWhenInTheHistory() {
        World world = world();
        ExamBoard board = board(world, null);
        Person actor = persistPerson("Secretaria");
        actAs(actor);
        Instructor first = teachingInstructor(world, InstructorRole.LEAD);
        Instructor second = teachingInstructor(world, InstructorRole.ASSISTANT);
        tribunalAssigner.replaceTribunal(board.getId(), ExamBoardTribunalComposition.of(first.getId(), List.of()));

        tribunalAssigner.replaceTribunal(board.getId(), ExamBoardTribunalComposition.of(second.getId(), List.of()));

        List<ExamBoardTribunalChangeResponse> history = historyReader.read(board.getId());
        assertThat(history).extracting(ExamBoardTribunalChangeResponse::type, ExamBoardTribunalChangeResponse::actorPersonId)
                .contains(org.assertj.core.groups.Tuple.tuple(ExamBoardTribunalChangeType.PRESIDENT_ASSIGNED, actor.getId()),
                        org.assertj.core.groups.Tuple.tuple(ExamBoardTribunalChangeType.PRESIDENT_REPLACED, actor.getId()));
        ExamBoardTribunalChangeResponse replacement = history.get(history.size() - 1);
        assertThat(replacement.instructorId()).isEqualTo(second.getId());
        assertThat(replacement.previousInstructorId()).isEqualTo(first.getId());
        assertThat(replacement.occurredAt()).isNotNull();
    }

@Test
void replacingThePresidentMemberThroughTheEditorKeepsThePresidentRoleAndShowsInTheHistory() {
    World world = world();
    ExamBoard board = board(world, null);
    Person actor = persistPerson("Secretaria");
    actAs(actor);
    Instructor first = teachingInstructor(world, InstructorRole.LEAD);
    Instructor second = teachingInstructor(world, InstructorRole.ASSISTANT);
    Instructor replacement = teachingInstructor(world, InstructorRole.ASSISTANT);
    tribunalAssigner.replaceTribunal(board.getId(), ExamBoardTribunalComposition.of(first.getId(), List.of(second.getId())));
    entityManager.refresh(board);

    tribunalEditor.replace(board.getId(), first.getId(), replacement.getId());

    ExamBoardInstructor president = examBoardInstructorRepository.findByExamBoardId(board.getId()).stream()
            .filter(ExamBoardInstructor::isPresident).findFirst().orElseThrow();
    assertThat(president.getInstructor().getId()).isEqualTo(replacement.getId());
    List<ExamBoardTribunalChangeResponse> history = historyReader.read(board.getId());
    ExamBoardTribunalChangeResponse last = history.get(history.size() - 1);
    assertThat(last.type()).isEqualTo(ExamBoardTribunalChangeType.PRESIDENT_REPLACED);
    assertThat(last.instructorId()).isEqualTo(replacement.getId());
    assertThat(last.previousInstructorId()).isEqualTo(first.getId());
    assertThat(last.actorPersonId()).isEqualTo(actor.getId());
}

    @Test
    void addingTheFirstInstructorThroughTheLegacyPathMakesThemPresident() {
        World world = world();
        ExamBoard board = board(world, null);
        Instructor first = teachingInstructor(world, InstructorRole.LEAD);
        Instructor second = teachingInstructor(world, InstructorRole.ASSISTANT);

        examBoardManager.assignTribunal(board.getId(), first.getId());
        examBoardManager.assignTribunal(board.getId(), second.getId());

        List<ExamBoardInstructor> stored = examBoardInstructorRepository.findByExamBoardId(board.getId());
        assertThat(stored.stream().filter(ExamBoardInstructor::isPresident).map(a -> a.getInstructor().getId()))
                .containsExactly(first.getId());
        assertThat(stored).hasSize(2);
    }

    @Test
    void bookAndFolioAreStoredAndBlankValuesBecomeEmpty() {
        World world = world();
        ExamBoard board = board(world, null);

        bookAndFolioRecorder.record(board.getId(), " Libro 7 ", "12");
        assertThat(board.getBookNumber()).isEqualTo("Libro 7");
        assertThat(board.getFolioNumber()).isEqualTo("12");

        bookAndFolioRecorder.record(board.getId(), "  ", null);
        assertThat(board.getBookNumber()).isNull();
        assertThat(board.getFolioNumber()).isNull();
    }

    @Test
    void settingsStartWithTheCurrentBehaviorAndCanBeChanged() {
        actAs(persistPerson("Director"));
        assertThat(settingsEditor.read().registrationClosesDaysBefore()).isEqualTo(2);
        assertThat(settingsEditor.read().defaultPresidentMode()).isEqualTo(ExamBoardDefaultPresidentMode.NONE);

        settingsEditor.change(new UpdateExamBoardSettingsRequest(5, ExamBoardDefaultPresidentMode.SUBJECT_LEAD_INSTRUCTOR));

        assertThat(settingsEditor.read().registrationClosesDaysBefore()).isEqualTo(5);
        assertThat(settingsEditor.read().defaultPresidentMode()).isEqualTo(ExamBoardDefaultPresidentMode.SUBJECT_LEAD_INSTRUCTOR);
    }

    @Test
    void creatingABoardWithTheLeadAsDefaultPresidentAssignsThemWhenThereIsExactlyOneLead() {
        actAs(persistPerson("Director"));
        settingsEditor.change(new UpdateExamBoardSettingsRequest(2, ExamBoardDefaultPresidentMode.SUBJECT_LEAD_INSTRUCTOR));
        World world = world();
        Instructor lead = teachingInstructor(world, InstructorRole.LEAD);
        teachingInstructor(world, InstructorRole.ASSISTANT);

        ExamBoard created = examBoardManager.createWithDefaultPresident(newBoardRequest(world));

        List<ExamBoardInstructor> stored = examBoardInstructorRepository.findByExamBoardId(created.getId());
        assertThat(stored).hasSize(1);
        assertThat(stored.get(0).getInstructor().getId()).isEqualTo(lead.getId());
        assertThat(stored.get(0).isPresident()).isTrue();
    }

    @Test
    void creatingABoardWithoutDefaultPresidentLeavesTheTribunalEmpty() {
        World world = world();
        teachingInstructor(world, InstructorRole.LEAD);

        ExamBoard created = examBoardManager.createWithDefaultPresident(newBoardRequest(world));

        assertThat(examBoardInstructorRepository.findByExamBoardId(created.getId())).isEmpty();
    }

    @Test
    void creatingABoardWithTwoLeadsDoesNotGuessThePresident() {
        actAs(persistPerson("Director"));
        settingsEditor.change(new UpdateExamBoardSettingsRequest(2, ExamBoardDefaultPresidentMode.SUBJECT_LEAD_INSTRUCTOR));
        World world = world();
        teachingInstructor(world, InstructorRole.LEAD);
        teachingInstructor(world, InstructorRole.LEAD);

        ExamBoard created = examBoardManager.createWithDefaultPresident(newBoardRequest(world));

        assertThat(examBoardInstructorRepository.findByExamBoardId(created.getId())).isEmpty();
    }

    @Test
    void manualRegistrationWithoutReasonIsRejectedAndNothingIsSaved() {
        World world = world();
        ExamBoard board = board(world, null);
        CourseSubjectSectionEnrollment enrollment = regularEnrollment(world);
        actAs(persistPerson("Secretaria"));

        assertThatThrownBy(() -> manualRegistrar.registerCourseEnrollment(board.getId(), enrollment.getId(), "   ", Set.of()))
                .isInstanceOf(ExamBoardManualRegistrationReasonRequiredException.class);

        assertThat(entityManager.createQuery("select count(r) from ExamBoardRegistration r where r.examBoard.id = :id", Long.class)
                .setParameter("id", board.getId()).getSingleResult()).isZero();
    }

    @Test
    void manualRegistrationAfterTheWindowClosedRecordsReasonActorAndSkippedChecks() {
        World world = world();
        ExamBoard board = board(world, LocalDateTime.now().minusDays(1));
        CourseSubjectSectionEnrollment enrollment = regularEnrollment(world);
        Person actor = persistPerson("Secretaria");
        actAs(actor);

        ExamBoardRegistration registration = manualRegistrar.registerCourseEnrollment(board.getId(), enrollment.getId(),
                "Presentó la documentación fuera de término", Set.of(ExamBoardManualRegistrationCheck.REGISTRATION_WINDOW));
        entityManager.flush();
        entityManager.clear();

        ExamBoardRegistrationSummaryResponse summary = summaryBuilder.build(board.getId(),
                List.of(entityManager.find(ExamBoardRegistration.class, registration.getId()))).get(0);
        assertThat(summary.manualRegistration().reason()).isEqualTo("Presentó la documentación fuera de término");
        assertThat(summary.manualRegistration().skippedChecks()).containsExactly(ExamBoardManualRegistrationCheck.REGISTRATION_WINDOW);
        assertThat(summary.manualRegistration().actorPersonId()).isEqualTo(actor.getId());
        assertThat(summary.manualRegistration().actorName()).contains("Secretaria");
    }

    @Test
    void manualRegistrationAfterTheWindowClosedFailsWhenTheWindowCheckIsNotSkipped() {
        World world = world();
        ExamBoard board = board(world, LocalDateTime.now().minusDays(1));
        CourseSubjectSectionEnrollment enrollment = regularEnrollment(world);
        actAs(persistPerson("Secretaria"));

        assertThatThrownBy(() -> manualRegistrar.registerCourseEnrollment(board.getId(), enrollment.getId(),
                "Motivo de prueba", Set.of()))
                .isInstanceOf(ExamBoardRegistrationWindowClosedException.class);
    }

    private CreateExamBoardRequest newBoardRequest(World world) {
        LocalDateTime examDate = LocalDateTime.now().with(java.time.temporal.TemporalAdjusters.next(java.time.DayOfWeek.WEDNESDAY)).plusWeeks(2);
        return new CreateExamBoardRequest(null, world.courseSubject().getId(), world.term().getId(), examDate, null, null, null);
    }
}

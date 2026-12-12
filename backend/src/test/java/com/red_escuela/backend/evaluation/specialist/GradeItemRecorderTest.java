package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.testsupport.ApprovedSectionConfigFixture;
import com.red_escuela.backend.testsupport.TermFixtures;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistrationStatus;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;
import com.red_escuela.backend.evaluation.entity.ExamBoardInstructor;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.domain.Grade;

import java.math.BigDecimal;

import com.red_escuela.backend.config.TestSubjectCodes;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.evaluation.api.GradeItemFinder;
import com.red_escuela.backend.evaluation.dto.PublishGradeItemRequest;
import com.red_escuela.backend.evaluation.dto.CreateGradeItemRequest;
import com.red_escuela.backend.evaluation.dto.PublishedGradesSummary;
import com.red_escuela.backend.evaluation.exception.FinalExamBlockedByAbsencesException;
import com.red_escuela.backend.evaluation.exception.GradeItemPublishedLockedException;
import com.red_escuela.backend.evaluation.exception.GradeItemTypeNotPublishableException;
import com.red_escuela.backend.evaluation.exception.NoPendingGradesToPublishException;
import com.red_escuela.backend.evaluation.dto.CreateEvaluationSchemeRequest;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.GradeAggregationMethod;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import com.red_escuela.backend.academicstructure.domain.RequirementType;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectPrerequisite;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.academicstructure.entity.SubjectSectionInstructor;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.evaluation.exception.NoEvaluationSchemeException;
import com.red_escuela.backend.academicstructure.exception.NotOwnSectionException;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.graduation.entity.GraduationRequest;
import com.red_escuela.backend.graduation.entity.GraduationRequestStatus;
import jakarta.persistence.EntityManagerFactory;
import org.springframework.orm.jpa.EntityManagerHolder;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import com.red_escuela.backend.evaluation.dto.CorrectGradeItemRequest;
import com.red_escuela.backend.evaluation.dto.GradeItemAuditResponse;
import com.red_escuela.backend.evaluation.entity.GradeItemAuditKind;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.enrollment.entity.FinalGradeType;
import com.red_escuela.backend.evaluation.api.GraduationRequestTriggerPort;
import com.red_escuela.backend.evaluation.entity.ClosureStatus;
import com.red_escuela.backend.evaluation.entity.CommissionClosure;
import com.red_escuela.backend.evaluation.events.SubjectApprovalStandingChangedEvent;
import com.red_escuela.backend.testsupport.TestCurriculumPlans;
import com.red_escuela.backend.evaluation.events.GradeCorrectedEvent;
import com.red_escuela.backend.evaluation.events.GradesPublishedEvent;
import com.red_escuela.backend.evaluation.exception.GradeCorrectionNoChangeException;
import com.red_escuela.backend.evaluation.exception.GradeCorrectionPeriodEndedException;
import com.red_escuela.backend.evaluation.exception.GradeItemNotPublishedException;
import com.red_escuela.backend.evaluation.exception.InvalidGradeCorrectionReasonException;
import com.red_escuela.backend.evaluation.repository.GradeItemRepository;
import com.red_escuela.backend.shared.time.MutableClock;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import com.red_escuela.backend.attendance.entity.Attendance;
import com.red_escuela.backend.attendance.entity.AttendanceStatus;
import com.red_escuela.backend.attendance.repository.AttendanceRepository;
import com.red_escuela.backend.attendance.usecase.record.JustifyAttendanceCommand;
import com.red_escuela.backend.attendance.usecase.record.JustifyAttendanceUseCase;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import com.red_escuela.backend.shared.domain.InvalidGradeException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@RecordApplicationEvents
class GradeItemRecorderTest extends AbstractIntegrationTest {

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private JustifyAttendanceUseCase justifyAttendanceUseCase;

    @Autowired
    private GradeItemRecorder gradeItemService;

    @Autowired
    private SectionGradeItemPublisher sectionGradeItemPublisher;

    @Autowired
    private PublishedGradeCorrector publishedGradeCorrector;

    @Autowired
    private GradeItemAuditReader gradeItemAuditReader;

    @Autowired
    private GradeItemRepository gradeItemRepository;

    @Autowired
    private ApplicationEvents applicationEvents;

    @Autowired
    private GradeItemFinder gradeItemFinder;

    @Autowired
    private TeacherGradeGridBuilder teacherGradeGridBuilder;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private com.red_escuela.backend.academicstructure.service.SubjectSectionService subjectSectionService;

    @Autowired
    private EvaluationSchemeManager evaluationSchemeService;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private GradeItem loadFinalThroughBoard(SubjectSectionEnrollment enrollment, Instructor instructor, int sequence, double score) {
        ExamBoard board = new ExamBoard();
        board.setSubject(enrollment.getSubjectSection().getSubject());
        board.setTerm(enrollment.getSubjectSection().getTerm());
        board.setExamDate(LocalDateTime.now());
        board.setStatus(ExamBoardStatus.SCHEDULED);
        entityManager.persist(board);
        ExamBoardInstructor tribunal = new ExamBoardInstructor();
        tribunal.setExamBoard(board);
        tribunal.setInstructor(instructor);
        entityManager.persist(tribunal);
        ExamBoardRegistration registration = new ExamBoardRegistration();
        registration.setExamBoard(board);
        registration.setProgramSubjectSectionEnrollment(enrollment);
        registration.setStatus(ExamBoardRegistrationStatus.REGISTERED);
        registration.setRegisteredAt(LocalDateTime.now());
        entityManager.persist(registration);
        entityManager.flush();
        return gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.FINAL, sequence, null, LocalDateTime.now(),
                        BigDecimal.valueOf(score), null, board.getId(), null));
    }

    private Institution persistInstitution() {
        Institution institution = new Institution();
        institution.setName("Instituto de prueba");
        entityManager.persist(institution);
        return institution;
    }

    private Student persistStudent(String dni, Institution institution) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Alumno");
        person.setLastname(dni);
        person.setDni(dni);
        person.setUsername(dni);
        person.setEmail(dni + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        entityManager.persist(person);

        Student student = new Student();
        student.setPerson(person);
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        entityManager.persist(student);
        return student;
    }

    private Instructor persistInstructor(String dni) {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Docente");
        person.setLastname(dni);
        person.setDni(dni);
        person.setUsername(dni);
        person.setEmail(dni + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        entityManager.persist(person);

        Instructor instructor = new Instructor();
        instructor.setPerson(person);
        entityManager.persist(instructor);
        return instructor;
    }

    private EvaluationScheme persistScheme(int examCount, int tpCount, boolean hasFinal) {
        return persistScheme(examCount, tpCount, hasFinal, null);
    }

    private EvaluationScheme persistScheme(int examCount, int tpCount, boolean hasFinal, Double promotionMinGrade) {
        EvaluationScheme scheme = new EvaluationScheme();
        scheme.setName("Esquema de prueba");
        scheme.setExamCountExpected(examCount);
        scheme.setTpCountExpected(tpCount);
        scheme.setHasFinal(hasFinal);
        scheme.setAggregationMethod(GradeAggregationMethod.SIMPLE_AVERAGE);
        scheme.setMinRegularGrade(Grade.of(BigDecimal.valueOf(4.0)));
        scheme.setMinApprovalGrade(Grade.of(BigDecimal.valueOf(6.0)));
        scheme.setPromotionMinGrade(promotionMinGrade == null ? null : Grade.of(BigDecimal.valueOf(promotionMinGrade)));
        entityManager.persist(scheme);
        return scheme;
    }

    private Subject persistSubject(String name) {
        return persistSubject(name, null);
    }

    private Subject persistSubject(String name, Integer maxFinalExamAttempts) {
        Subject subject = new Subject();
        subject.setCode(TestSubjectCodes.next());
        subject.setName(name);
        subject.setMaxFinalExamAttempts(maxFinalExamAttempts);
        entityManager.persist(subject);
        return subject;
    }

    private Term persistTerm() {
        Term term = TermFixtures.newTerm();
        term.setYear(2026);
        term.setDescription("2026-1C");
        term.setStatus(StatusType.ACTIVE);
        entityManager.persist(term);
        return term;
    }

    private SubjectSection persistSection(Subject subject, Term term, EvaluationScheme scheme) {
        SubjectSection section = new SubjectSection();
        section.setName(subject.getName() + " - Com A");
        section.setSubject(subject);
        section.setTerm(term);
        section.setEvaluationSchemeId(scheme == null ? null : scheme.getId());
        section.setStatus(StatusType.ACTIVE);
        entityManager.persist(section);
        ApprovedSectionConfigFixture.persistWhenSchemeExpectsCoursework(entityManager, section);
        return section;
    }

    private void assignInstructor(SubjectSection section, Instructor instructor) {
        SubjectSectionInstructor assignment = new SubjectSectionInstructor();
        assignment.setSection(section);
        assignment.setInstructor(instructor);
        assignment.setRole(InstructorRole.LEAD);
        entityManager.persist(assignment);
    }

    private ProgramEnrollment persistProgramEnrollment(Student student, Program program) {
        ProgramEnrollment enrollment = new ProgramEnrollment();
        enrollment.setStudent(student);
        enrollment.setProgram(program);
        enrollment.setStatus(ProgramEnrollmentStatus.ENROLLED);
        enrollment.setEnrollmentDate(LocalDateTime.now());
        entityManager.persist(enrollment);
        return enrollment;
    }

    private Program persistProgram(String name) {
        Program program = new Program();
        program.setName(name);
        program.setTotalYears(3);
        program.setTotalCreditsRequired(100);
        entityManager.persist(program);
        return program;
    }

    private SubjectSectionEnrollment persistEnrollment(Student student, ProgramEnrollment programEnrollment, SubjectSection section) {
        SubjectSectionEnrollment enrollment = new SubjectSectionEnrollment();
        enrollment.setStudent(student);
        enrollment.setProgramEnrollment(programEnrollment);
        enrollment.setSubjectSection(section);
        enrollment.setStatus(EnrollmentStatus.IN_PROGRESS);
        enrollment.setEnrolledAt(LocalDateTime.now());
        enrollment.setAttemptNumber(1);
        entityManager.persist(enrollment);
        return enrollment;
    }

    private SubjectSection publicationSection(Instructor instructor, String name) {
        Subject subject = persistSubject(name);
        SubjectSection section = persistSection(subject, persistTerm(), persistScheme(2, 0, false));
        assignInstructor(section, instructor);
        return section;
    }

    private SubjectSectionEnrollment enrollInSection(String dni, SubjectSection section) {
        Student student = persistStudent(dni, persistInstitution());
        return persistEnrollment(student, persistProgramEnrollment(student, persistProgram("Carrera " + dni)), section);
    }

    private void loadExam(SubjectSectionEnrollment enrollment, Instructor instructor, int sequence, double score) {
        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, sequence, null, LocalDateTime.now(), BigDecimal.valueOf(score), null, null, null));
    }

    private PublishedGradesSummary publishExam(SubjectSection section, Instructor instructor, int sequence) {
        return sectionGradeItemPublisher.publishProgramSection(section.getId(), instructor.getId(),
                instructor.getPerson().getId(), new PublishGradeItemRequest(GradeItemType.EXAM, sequence));
    }

    @Test
    void publishingAnItemCountsItsGradesAndStudents() {
        Instructor instructor = persistInstructor("72000001");
        SubjectSection section = publicationSection(instructor, "MateriaPublicarConteo");
        SubjectSectionEnrollment first = enrollInSection("72000002", section);
        SubjectSectionEnrollment second = enrollInSection("72000003", section);
        enrollInSection("72000004", section);
        loadExam(first, instructor, 1, 7.0);
        loadExam(second, instructor, 1, 8.0);
        loadExam(second, instructor, 2, 6.0);
        entityManager.flush();

        PublishedGradesSummary summary = publishExam(section, instructor, 1);

        assertThat(summary).isEqualTo(new PublishedGradesSummary(2, 2));
    }

    @Test
    void publishingTheSameItemTwiceFailsWithNoPendingGrades() {
        Instructor instructor = persistInstructor("72000005");
        SubjectSection section = publicationSection(instructor, "MateriaPublicarDoble");
        loadExam(enrollInSection("72000006", section), instructor, 1, 7.0);
        entityManager.flush();
        publishExam(section, instructor, 1);

        assertThatThrownBy(() -> publishExam(section, instructor, 1)).isInstanceOf(NoPendingGradesToPublishException.class);
    }

    @Test
    void publishingAnItemWithoutLoadedGradesFails() {
        Instructor instructor = persistInstructor("72000007");
        SubjectSection section = publicationSection(instructor, "MateriaPublicarVacia");
        enrollInSection("72000008", section);
        entityManager.flush();

        assertThatThrownBy(() -> publishExam(section, instructor, 1)).isInstanceOf(NoPendingGradesToPublishException.class);
    }

    @Test
    void publishingFromAnotherInstructorSectionFails() {
        Instructor owner = persistInstructor("72000009");
        Instructor stranger = persistInstructor("72000010");
        SubjectSection section = publicationSection(owner, "MateriaPublicarAjena");
        loadExam(enrollInSection("72000011", section), owner, 1, 7.0);
        entityManager.flush();

        assertThatThrownBy(() -> sectionGradeItemPublisher.publishProgramSection(section.getId(), stranger.getId(), stranger.getPerson().getId(), new PublishGradeItemRequest(GradeItemType.EXAM, 1))).isInstanceOf(NotOwnSectionException.class);
    }

    @Test
    void finalGradesCannotBePublishedByItem() {
        Instructor instructor = persistInstructor("72000012");
        SubjectSection section = publicationSection(instructor, "MateriaPublicarFinal");
        entityManager.flush();

        assertThatThrownBy(() -> sectionGradeItemPublisher.publishProgramSection(section.getId(),
                instructor.getId(), instructor.getPerson().getId(), new PublishGradeItemRequest(GradeItemType.FINAL, 1)))
                .isInstanceOf(GradeItemTypeNotPublishableException.class);
    }

    @Test
    void loadingOrEditingAPublishedItemIsLockedEvenForStudentsWithoutGrade() {
        Instructor instructor = persistInstructor("72000013");
        SubjectSection section = publicationSection(instructor, "MateriaPublicarBloqueo");
        SubjectSectionEnrollment graded = enrollInSection("72000014", section);
        SubjectSectionEnrollment absent = enrollInSection("72000015", section);
        loadExam(graded, instructor, 1, 7.0);
        entityManager.flush();
        publishExam(section, instructor, 1);

        assertThatThrownBy(() -> loadExam(graded, instructor, 1, 9.0)).isInstanceOf(GradeItemPublishedLockedException.class);
        assertThatThrownBy(() -> loadExam(absent, instructor, 1, 5.0)).isInstanceOf(GradeItemPublishedLockedException.class);
        assertThat(gradeItemService.listByProgramEnrollment(graded.getId()).get(0).getScore())
                .isEqualTo(Grade.of(BigDecimal.valueOf(7.0)));
    }

    @Test
    void anotherItemOfTheSameSectionStaysEditableAfterPublishing() {
        Instructor instructor = persistInstructor("72000016");
        SubjectSection section = publicationSection(instructor, "MateriaPublicarOtroItem");
        SubjectSectionEnrollment enrollment = enrollInSection("72000017", section);
        loadExam(enrollment, instructor, 1, 7.0);
        entityManager.flush();
        publishExam(section, instructor, 1);

        loadExam(enrollment, instructor, 2, 6.0);

        assertThat(gradeItemService.listByProgramEnrollment(enrollment.getId())).hasSize(2);
    }

    @Test
    void studentSeesAnItemOnlyAfterItIsPublished() {
        Instructor instructor = persistInstructor("72000018");
        SubjectSection section = publicationSection(instructor, "MateriaPublicarAlumno");
        SubjectSectionEnrollment enrollment = enrollInSection("72000019", section);
        loadExam(enrollment, instructor, 1, 7.0);
        loadExam(enrollment, instructor, 2, 6.0);
        entityManager.flush();
        assertThat(gradeItemFinder.findPublishedByProgramEnrollment(enrollment.getId())).isEmpty();

        publishExam(section, instructor, 2);
        entityManager.flush();
        entityManager.clear();

        assertThat(gradeItemFinder.findPublishedByProgramEnrollment(enrollment.getId()))
                .extracting(view -> view.sequenceNumber()).containsExactly(2);
    }

    @Test
    void gradeGridFlagsPublishedColumnsAndCells() {
        Instructor instructor = persistInstructor("72000020");
        SubjectSection section = publicationSection(instructor, "MateriaPublicarGrilla");
        SubjectSectionEnrollment enrollment = enrollInSection("72000021", section);
        loadExam(enrollment, instructor, 1, 7.0);
        loadExam(enrollment, instructor, 2, 6.0);
        entityManager.flush();
        publishExam(section, instructor, 1);
        entityManager.flush();
        entityManager.clear();

        var grid = teacherGradeGridBuilder.buildForProgramSection(section.getId(), instructor.getId());

        assertThat(grid.columns()).extracting(column -> column.published()).containsExactly(true, false);
        assertThat(grid.columns().get(0).publishedAt()).isNotNull();
        assertThat(grid.columns().get(1).publishedAt()).isNull();
        assertThat(grid.students().get(0).grades()).extracting(cell -> cell.published()).containsExactly(true, false);
    }

    @Test
    void loadingGradeWithoutAssignedSchemeThrowsException() {
        Institution institution = persistInstitution();
        Student student = persistStudent("71000001", institution);
        Instructor instructor = persistInstructor("71000002");
        Subject subject = persistSubject("MateriaSinEsquema");
        Term term = persistTerm();
        SubjectSection section = persistSection(subject, term, null);
        assignInstructor(section, instructor);
        Program program = persistProgram("CarreraSinEsquema");
        ProgramEnrollment programEnrollment = persistProgramEnrollment(student, program);
        SubjectSectionEnrollment enrollment = persistEnrollment(student, programEnrollment, section);
        entityManager.flush();

        CreateGradeItemRequest request = new CreateGradeItemRequest(
                GradeItemType.EXAM, 1, null, LocalDateTime.now(), BigDecimal.valueOf(8.0), null, null, null);

        assertThatThrownBy(() -> gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(), request))
                .isInstanceOf(NoEvaluationSchemeException.class);
    }

    @Test
    void foreignTeacherGetsSame404WithOrWithoutScheme() {
        Institution institution = persistInstitution();
        Student student = persistStudent("71000011", institution);
        Instructor owner = persistInstructor("71000012");
        Instructor foreign = persistInstructor("71000013");
        Term term = persistTerm();
        SubjectSection withScheme = persistSection(persistSubject("MateriaConEsquemaAjena"), term, persistScheme(1, 0, false));
        SubjectSection withoutScheme = persistSection(persistSubject("MateriaSinEsquemaAjena"), term, null);
        assignInstructor(withScheme, owner);
        assignInstructor(withoutScheme, owner);
        Program program = persistProgram("CarreraEsquemaAjena");
        ProgramEnrollment programEnrollment = persistProgramEnrollment(student, program);
        SubjectSectionEnrollment enrollmentWithScheme = persistEnrollment(student, programEnrollment, withScheme);
        SubjectSectionEnrollment enrollmentWithoutScheme = persistEnrollment(student, programEnrollment, withoutScheme);
        entityManager.flush();
        CreateGradeItemRequest request = new CreateGradeItemRequest(
                GradeItemType.EXAM, 1, null, LocalDateTime.now(), BigDecimal.valueOf(8.0), null, null, null);

        assertThatThrownBy(() -> gradeItemService.loadProgramEnrollmentGrade(enrollmentWithScheme.getId(), foreign.getId(), request))
                .isInstanceOf(NotOwnSectionException.class);
        assertThatThrownBy(() -> gradeItemService.loadProgramEnrollmentGrade(enrollmentWithoutScheme.getId(), foreign.getId(), request))
                .isInstanceOf(NotOwnSectionException.class);
    }

    @Test
    void ownerWithoutSchemeStillGets400() {
        Institution institution = persistInstitution();
        Student student = persistStudent("71000014", institution);
        Instructor owner = persistInstructor("71000015");
        SubjectSection section = persistSection(persistSubject("MateriaDuenoSinEsquema"), persistTerm(), null);
        assignInstructor(section, owner);
        ProgramEnrollment programEnrollment = persistProgramEnrollment(student, persistProgram("CarreraDuenoSinEsquema"));
        SubjectSectionEnrollment enrollment = persistEnrollment(student, programEnrollment, section);
        entityManager.flush();
        CreateGradeItemRequest request = new CreateGradeItemRequest(
                GradeItemType.EXAM, 1, null, LocalDateTime.now(), BigDecimal.valueOf(8.0), null, null, null);

        assertThatThrownBy(() -> gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), owner.getId(), request))
                .isInstanceOf(NoEvaluationSchemeException.class);
    }

    @Test
    void instructorNotInSectionCannotLoadGrade() {
        Institution institution = persistInstitution();
        Student student = persistStudent("71000003", institution);
        Instructor outsideInstructor = persistInstructor("71000004");
        Subject subject = persistSubject("MateriaComisionAjena");
        Term term = persistTerm();
        EvaluationScheme scheme = persistScheme(1, 0, false);
        SubjectSection section = persistSection(subject, term, scheme);
        Program program = persistProgram("CarreraComisionAjena");
        ProgramEnrollment programEnrollment = persistProgramEnrollment(student, program);
        SubjectSectionEnrollment enrollment = persistEnrollment(student, programEnrollment, section);
        entityManager.flush();

        CreateGradeItemRequest request = new CreateGradeItemRequest(
                GradeItemType.EXAM, 1, null, LocalDateTime.now(), BigDecimal.valueOf(8.0), null, null, null);

        assertThatThrownBy(() -> gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), outsideInstructor.getId(), request))
                .isInstanceOf(NotOwnSectionException.class);
    }

    @Test
    void averageOfExamsBelowMinRegularLeavesEnrollmentFailed() {
        Institution institution = persistInstitution();
        Student student = persistStudent("71000005", institution);
        Instructor instructor = persistInstructor("71000006");
        Subject subject = persistSubject("MateriaPromedioBajo");
        Term term = persistTerm();
        EvaluationScheme scheme = persistScheme(2, 0, false);
        SubjectSection section = persistSection(subject, term, scheme);
        assignInstructor(section, instructor);
        Program program = persistProgram("CarreraPromedioBajo");
        ProgramEnrollment programEnrollment = persistProgramEnrollment(student, program);
        SubjectSectionEnrollment enrollment = persistEnrollment(student, programEnrollment, section);
        entityManager.flush();

        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 1, null, LocalDateTime.now(), BigDecimal.valueOf(2.0), null, null, null));
        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 2, null, LocalDateTime.now(), BigDecimal.valueOf(3.0), null, null, null));

        publishLoadedItems(enrollment, instructor);
        entityManager.flush();
        entityManager.refresh(enrollment);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.FAILED);
    }

    @Test
    void averageOfExamsAboveMinRegularLeavesEnrollmentRegular() {
        Institution institution = persistInstitution();
        Student student = persistStudent("71000007", institution);
        Instructor instructor = persistInstructor("71000008");
        Subject subject = persistSubject("MateriaPromedioAlto");
        Term term = persistTerm();
        EvaluationScheme scheme = persistScheme(2, 0, true);
        SubjectSection section = persistSection(subject, term, scheme);
        assignInstructor(section, instructor);
        Program program = persistProgram("CarreraPromedioAlto");
        ProgramEnrollment programEnrollment = persistProgramEnrollment(student, program);
        SubjectSectionEnrollment enrollment = persistEnrollment(student, programEnrollment, section);
        entityManager.flush();

        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 1, null, LocalDateTime.now(), BigDecimal.valueOf(8.0), null, null, null));
        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 2, null, LocalDateTime.now(), BigDecimal.valueOf(7.0), null, null, null));

        publishLoadedItems(enrollment, instructor);
        entityManager.flush();
        entityManager.refresh(enrollment);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.REGULAR);
    }

    @Test
    void loadingSameEvaluationTwiceCorrectsGradeInsteadOfDuplicating() {
        Institution institution = persistInstitution();
        Student student = persistStudent("71000009", institution);
        Instructor instructor = persistInstructor("71000010");
        Subject subject = persistSubject("MateriaCorreccionNota");
        Term term = persistTerm();
        EvaluationScheme scheme = persistScheme(1, 0, false);
        SubjectSection section = persistSection(subject, term, scheme);
        assignInstructor(section, instructor);
        Program program = persistProgram("CarreraCorreccionNota");
        ProgramEnrollment programEnrollment = persistProgramEnrollment(student, program);
        SubjectSectionEnrollment enrollment = persistEnrollment(student, programEnrollment, section);
        entityManager.flush();

        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 1, null, LocalDateTime.now(), BigDecimal.valueOf(2.0), null, null, null));
        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 1, null, LocalDateTime.now(), BigDecimal.valueOf(9.0), "corregida", null, null));

        var items = gradeItemService.listByProgramEnrollment(enrollment.getId());
        assertThat(items).hasSize(1);
        assertThat(items.get(0).getScore()).isEqualTo(Grade.of(BigDecimal.valueOf(9.0)));
    }

    @Test
    void finalGradeAboveApprovalMinimumApprovesEnrollmentAndSetsFinalScore() {
        Institution institution = persistInstitution();
        Student student = persistStudent("71000011", institution);
        Instructor instructor = persistInstructor("71000012");
        Subject subject = persistSubject("MateriaConFinal");
        Term term = persistTerm();
        EvaluationScheme scheme = persistScheme(0, 0, true);
        SubjectSection section = persistSection(subject, term, scheme);
        assignInstructor(section, instructor);
        Program program = persistProgram("CarreraConFinal");
        ProgramEnrollment programEnrollment = persistProgramEnrollment(student, program);
        SubjectSectionEnrollment enrollment = persistEnrollment(student, programEnrollment, section);
        enrollment.setStatus(EnrollmentStatus.REGULAR);
        entityManager.flush();

        loadFinalThroughBoard(enrollment, instructor, 1, 8.0);

        entityManager.flush();
        entityManager.refresh(enrollment);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.APPROVED);
        assertThat(enrollment.getFinalScore()).isEqualTo(Grade.of(BigDecimal.valueOf(8.0)));
    }

    @Test
    void aRegularStudentWhoFailsTheOnlyRegularFinalFailsTheSubject() {
        Institution institution = persistInstitution();
        Student student = persistStudent("71000121", institution);
        Instructor instructor = persistInstructor("71000122");
        Subject subject = persistSubject("MateriaFinalUnico");
        SubjectSection section = persistSection(subject, persistTerm(), persistScheme(0, 0, true));
        assignInstructor(section, instructor);
        SubjectSectionEnrollment enrollment = persistEnrollment(student, persistProgramEnrollment(student, persistProgram("CarreraFinalUnico")), section);
        enrollment.setStatus(EnrollmentStatus.REGULAR);
        entityManager.flush();

        loadFinalThroughBoard(enrollment, instructor, 1, 3.0);

        entityManager.flush();
        entityManager.refresh(enrollment);
        assertThat(subject.getMaxFinalExamAttempts()).isEqualTo(1);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.FAILED);
    }

    @Test
    void aRegularStudentWhoPassesTheRegularFinalApprovesWithAFinalExam() {
        Institution institution = persistInstitution();
        Student student = persistStudent("71000123", institution);
        Instructor instructor = persistInstructor("71000124");
        Subject subject = persistSubject("MateriaFinalUnicoAprobado");
        SubjectSection section = persistSection(subject, persistTerm(), persistScheme(0, 0, true));
        assignInstructor(section, instructor);
        SubjectSectionEnrollment enrollment = persistEnrollment(student, persistProgramEnrollment(student, persistProgram("CarreraFinalUnicoOk")), section);
        enrollment.setStatus(EnrollmentStatus.REGULAR);
        entityManager.flush();

        loadFinalThroughBoard(enrollment, instructor, 1, 7.0);

        entityManager.flush();
        entityManager.refresh(enrollment);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.APPROVED);
        assertThat(enrollment.getFinalGradeType()).isEqualTo(com.red_escuela.backend.enrollment.entity.FinalGradeType.FINAL_EXAM);
    }

    @Test
    void approvingASubjectForAStudentWithAnActiveGraduationRequestSavesTheGradeWithoutRollingBack() {
        Institution institution = persistInstitution();
        Student student = persistStudent("71000099", institution);
        Instructor instructor = persistInstructor("71000098");
        Subject subject = persistSubject("MateriaConEgresoActivo");
        Term term = persistTerm();
        EvaluationScheme scheme = persistScheme(0, 0, true);
        SubjectSection section = persistSection(subject, term, scheme);
        assignInstructor(section, instructor);
        Program program = persistProgram("CarreraConEgresoActivo");
        program.setTotalCreditsRequired(0);
        ProgramEnrollment programEnrollment = persistProgramEnrollment(student, program);
        SubjectSectionEnrollment enrollment = persistEnrollment(student, programEnrollment, section);
        enrollment.setStatus(EnrollmentStatus.REGULAR);
        GraduationRequest activeRequest = new GraduationRequest();
        activeRequest.setProgramEnrollment(programEnrollment);
        activeRequest.setStatus(GraduationRequestStatus.REQUESTED);
        activeRequest.setRequestedAt(LocalDateTime.of(2026, 9, 1, 10, 0));
        entityManager.persist(activeRequest);
        entityManager.flush();

        GradeItem saved = loadFinalThroughBoard(enrollment, instructor, 1, 8.0);

        EntityManagerHolder sharedTransaction = (EntityManagerHolder) TransactionSynchronizationManager.getResource(entityManagerFactory);
        assertThat(sharedTransaction.getEntityManager().getTransaction().getRollbackOnly()).isFalse();
        assertThat(saved.getId()).isNotNull();
        entityManager.flush();
        entityManager.refresh(enrollment);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.APPROVED);
    }

    private SubjectSectionEnrollment regularFinalEnrollment(String studentDni, Instructor instructor, String suffix) {
        Student student = persistStudent(studentDni, persistInstitution());
        SubjectSection section = persistSection(persistSubject("MateriaFinalEvento" + suffix), persistTerm(), persistScheme(0, 0, true));
        assignInstructor(section, instructor);
        SubjectSectionEnrollment enrollment = persistEnrollment(
                student, persistProgramEnrollment(student, persistProgram("CarreraFinalEvento" + suffix)), section);
        enrollment.setStatus(EnrollmentStatus.REGULAR);
        entityManager.flush();
        return enrollment;
    }

    private GradeItem resaveFinal(GradeItem saved, SubjectSectionEnrollment enrollment, Instructor instructor, double score, String reason) {
        return gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.FINAL, saved.getSequenceNumber(), null, LocalDateTime.now(),
                        BigDecimal.valueOf(score), null, saved.getExamBoard().getId(), reason));
    }

    @Test
    void savingAFinalGradePublishesItOnceForTheStudent() {
        Instructor instructor = persistInstructor("71000602");
        SubjectSectionEnrollment enrollment = regularFinalEnrollment("71000601", instructor, "A");

        loadFinalThroughBoard(enrollment, instructor, 1, 7.0);

        var events = applicationEvents.stream(GradesPublishedEvent.class).toList();
        assertThat(events).hasSize(1);
        assertThat(events.get(0).sectionId()).isEqualTo(enrollment.getSubjectSection().getId());
        assertThat(events.get(0).gradeTypeLabel()).isEqualTo(GradeItemType.FINAL.displayName());
        assertThat(events.get(0).studentPersonIds()).containsExactly(enrollment.getStudent().getPerson().getId());
        assertThat(applicationEvents.stream(GradeCorrectedEvent.class)).isEmpty();
    }

    @Test
    void resavingAFinalGradeWithoutChangeEmitsNothingMore() {
        Instructor instructor = persistInstructor("71000604");
        SubjectSectionEnrollment enrollment = regularFinalEnrollment("71000603", instructor, "B");
        GradeItem saved = loadFinalThroughBoard(enrollment, instructor, 1, 7.0);

        resaveFinal(saved, enrollment, instructor, 7.0, null);

        assertThat(applicationEvents.stream(GradesPublishedEvent.class)).hasSize(1);
        assertThat(applicationEvents.stream(GradeCorrectedEvent.class)).isEmpty();
    }

    @Test
    void correctingASavedFinalGradeNotifiesTheChangeWithItsReason() {
        Instructor instructor = persistInstructor("71000606");
        SubjectSectionEnrollment enrollment = regularFinalEnrollment("71000605", instructor, "C");
        GradeItem saved = loadFinalThroughBoard(enrollment, instructor, 1, 7.0);

        resaveFinal(saved, enrollment, instructor, 8.0, "Error de carga en el acta");

        assertThat(applicationEvents.stream(GradesPublishedEvent.class)).hasSize(1);
        var corrections = applicationEvents.stream(GradeCorrectedEvent.class).toList();
        assertThat(corrections).hasSize(1);
        assertThat(corrections.get(0).reason()).isEqualTo("Error de carga en el acta");
        assertThat(corrections.get(0).studentPersonId()).isEqualTo(enrollment.getStudent().getPerson().getId());
        assertThat(corrections.get(0).gradeItemId()).isEqualTo(saved.getId());
    }

    @Test
    void bothExamsAbovePromotionGradePromotesWithoutFinal() {
        Institution institution = persistInstitution();
        Student student = persistStudent("71000013", institution);
        Instructor instructor = persistInstructor("71000014");
        Subject subject = persistSubject("MateriaPromocionable");
        Term term = persistTerm();
        EvaluationScheme scheme = persistScheme(2, 0, true, 7.0);
        SubjectSection section = persistSection(subject, term, scheme);
        assignInstructor(section, instructor);
        Program program = persistProgram("CarreraPromocionable");
        ProgramEnrollment programEnrollment = persistProgramEnrollment(student, program);
        SubjectSectionEnrollment enrollment = persistEnrollment(student, programEnrollment, section);
        entityManager.flush();

        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 1, null, LocalDateTime.now(), BigDecimal.valueOf(8.0), null, null, null));
        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 2, null, LocalDateTime.now(), BigDecimal.valueOf(7.0), null, null, null));

        publishLoadedItems(enrollment, instructor);
        entityManager.flush();
        entityManager.refresh(enrollment);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.APPROVED);
        assertThat(enrollment.getFinalScore()).isEqualTo(Grade.of(BigDecimal.valueOf(7.5)));
        assertThat(enrollment.getFinalGradeType()).isEqualTo(com.red_escuela.backend.enrollment.entity.FinalGradeType.PROMOTION);
    }

    private void persistProgramSubjectWithUnmetPrerequisite(Program program, Subject subject, Subject prerequisiteSubject) {
        ProgramSubject target = persistProgramSubject(program, subject);
        ProgramSubject prerequisite = persistProgramSubject(program, prerequisiteSubject);
        ProgramSubjectPrerequisite link = new ProgramSubjectPrerequisite();
        link.setProgramSubject(target);
        link.setPrerequisiteProgramSubject(prerequisite);
        link.setRequirementType(RequirementType.APPROVED);
        entityManager.persist(link);
    }

    private ProgramSubject persistProgramSubject(Program program, Subject subject) {
        ProgramSubject programSubject = new ProgramSubject();
        programSubject.setProgram(program);
        programSubject.setPlan(com.red_escuela.backend.testsupport.TestCurriculumPlans.planOf(program));
        programSubject.setSubject(subject);
        programSubject.setCredits(10);
        programSubject.setCurricularYear(1);
        programSubject.setCurricularTerm(CurricularTerm.FIRST);
        programSubject.setStatus(StatusType.ACTIVE);
        entityManager.persist(programSubject);
        return programSubject;
    }

    @Test
    void examsAbovePromotionGradeLeaveEnrollmentRegularWhenAPrerequisiteIsUnmet() {
        Institution institution = persistInstitution();
        Student student = persistStudent("71000091", institution);
        Instructor instructor = persistInstructor("71000092");
        Subject subject = persistSubject("MateriaPromocionBloqueada");
        Subject prerequisiteSubject = persistSubject("CorrelativaPromocionBloqueada");
        Term term = persistTerm();
        EvaluationScheme scheme = persistScheme(2, 0, true, 7.0);
        SubjectSection section = persistSection(subject, term, scheme);
        assignInstructor(section, instructor);
        Program program = persistProgram("CarreraPromocionBloqueada");
        persistProgramSubjectWithUnmetPrerequisite(program, subject, prerequisiteSubject);
        ProgramEnrollment programEnrollment = persistProgramEnrollment(student, program);
        SubjectSectionEnrollment enrollment = persistEnrollment(student, programEnrollment, section);
        entityManager.flush();

        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 1, null, LocalDateTime.now(), BigDecimal.valueOf(8.0), null, null, null));
        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 2, null, LocalDateTime.now(), BigDecimal.valueOf(9.0), null, null, null));

        publishLoadedItems(enrollment, instructor);
        entityManager.flush();
        entityManager.refresh(enrollment);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.APPROVAL_PENDING);
        assertThat(enrollment.getFinalScore().value()).isEqualByComparingTo("8.5");
        assertThat(enrollment.getFinalGradeType()).isEqualTo(FinalGradeType.PROMOTION);
    }

    @Test
    void examsBelowPromotionGradeButAbovePassingFloorLeaveEnrollmentRegular() {
        Institution institution = persistInstitution();
        Student student = persistStudent("71000015", institution);
        Instructor instructor = persistInstructor("71000016");
        Subject subject = persistSubject("MateriaCasiPromociona");
        Term term = persistTerm();
        EvaluationScheme scheme = persistScheme(2, 0, true, 7.0);
        SubjectSection section = persistSection(subject, term, scheme);
        assignInstructor(section, instructor);
        Program program = persistProgram("CarreraCasiPromociona");
        ProgramEnrollment programEnrollment = persistProgramEnrollment(student, program);
        SubjectSectionEnrollment enrollment = persistEnrollment(student, programEnrollment, section);
        entityManager.flush();

        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 1, null, LocalDateTime.now(), BigDecimal.valueOf(6.0), null, null, null));
        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 2, null, LocalDateTime.now(), BigDecimal.valueOf(5.0), null, null, null));

        publishLoadedItems(enrollment, instructor);
        entityManager.flush();
        entityManager.refresh(enrollment);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.REGULAR);
    }

    @Test
    void oneFailedTpLeavesEnrollmentFailedEvenIfOverallAverageIsEnough() {
        Institution institution = persistInstitution();
        Student student = persistStudent("71000017", institution);
        Instructor instructor = persistInstructor("71000018");
        Subject subject = persistSubject("MateriaConTpBajo");
        Term term = persistTerm();
        EvaluationScheme scheme = persistScheme(1, 1, true);
        SubjectSection section = persistSection(subject, term, scheme);
        assignInstructor(section, instructor);
        Program program = persistProgram("CarreraConTpBajo");
        ProgramEnrollment programEnrollment = persistProgramEnrollment(student, program);
        SubjectSectionEnrollment enrollment = persistEnrollment(student, programEnrollment, section);
        entityManager.flush();

        GradeItem legacyExam = new GradeItem();
        legacyExam.setProgramSubjectSectionEnrollment(enrollment);
        legacyExam.setType(GradeItemType.EXAM);
        legacyExam.setSequenceNumber(1);
        legacyExam.setDate(LocalDateTime.now());
        legacyExam.setScore(Grade.of(BigDecimal.valueOf(10.0)));
        gradeItemRepository.save(legacyExam);
        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.TP, 1, null, LocalDateTime.now(), BigDecimal.valueOf(1.0), null, null, null));

        publishLoadedItems(enrollment, instructor);
        entityManager.flush();
        entityManager.refresh(enrollment);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.FAILED);
    }

    @Test
    void failingFirstFinalCallLeavesEnrollmentRegularWhenAttemptsRemain() {
        Institution institution = persistInstitution();
        Student student = persistStudent("71000019", institution);
        Instructor instructor = persistInstructor("71000020");
        Subject subject = persistSubject("MateriaDosLlamados", 2);
        Term term = persistTerm();
        EvaluationScheme scheme = persistScheme(0, 0, true);
        SubjectSection section = persistSection(subject, term, scheme);
        assignInstructor(section, instructor);
        Program program = persistProgram("CarreraDosLlamados");
        ProgramEnrollment programEnrollment = persistProgramEnrollment(student, program);
        SubjectSectionEnrollment enrollment = persistEnrollment(student, programEnrollment, section);
        enrollment.setStatus(EnrollmentStatus.REGULAR);
        entityManager.flush();

        loadFinalThroughBoard(enrollment, instructor, 1, 3.0);

        entityManager.flush();
        entityManager.refresh(enrollment);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.REGULAR);
    }

    @Test
    void passingSecondFinalCallApprovesSubjectWithThatGrade() {
        Institution institution = persistInstitution();
        Student student = persistStudent("71000021", institution);
        Instructor instructor = persistInstructor("71000022");
        Subject subject = persistSubject("MateriaSegundoLlamadoOk", 2);
        Term term = persistTerm();
        EvaluationScheme scheme = persistScheme(0, 0, true);
        SubjectSection section = persistSection(subject, term, scheme);
        assignInstructor(section, instructor);
        Program program = persistProgram("CarreraSegundoLlamadoOk");
        ProgramEnrollment programEnrollment = persistProgramEnrollment(student, program);
        SubjectSectionEnrollment enrollment = persistEnrollment(student, programEnrollment, section);
        enrollment.setStatus(EnrollmentStatus.REGULAR);
        entityManager.flush();

        loadFinalThroughBoard(enrollment, instructor, 1, 3.0);
        loadFinalThroughBoard(enrollment, instructor, 2, 7.0);

        entityManager.flush();
        entityManager.refresh(enrollment);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.APPROVED);
        assertThat(enrollment.getFinalScore()).isEqualTo(Grade.of(BigDecimal.valueOf(7.0)));
        assertThat(enrollment.getFinalGradeType()).isEqualTo(com.red_escuela.backend.enrollment.entity.FinalGradeType.FINAL_EXAM);
    }

    @Test
    void failingBothFinalCallsLeavesSubjectFailed() {
        Institution institution = persistInstitution();
        Student student = persistStudent("71000023", institution);
        Instructor instructor = persistInstructor("71000024");
        Subject subject = persistSubject("MateriaDosLlamadosFallidos", 2);
        Term term = persistTerm();
        EvaluationScheme scheme = persistScheme(0, 0, true);
        SubjectSection section = persistSection(subject, term, scheme);
        assignInstructor(section, instructor);
        Program program = persistProgram("CarreraDosLlamadosFallidos");
        ProgramEnrollment programEnrollment = persistProgramEnrollment(student, program);
        SubjectSectionEnrollment enrollment = persistEnrollment(student, programEnrollment, section);
        enrollment.setStatus(EnrollmentStatus.REGULAR);
        entityManager.flush();

        loadFinalThroughBoard(enrollment, instructor, 1, 3.0);
        loadFinalThroughBoard(enrollment, instructor, 2, 2.0);

        entityManager.flush();
        entityManager.refresh(enrollment);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.FAILED);
    }

    private SubjectSectionEnrollment enrollmentWithScheme(String dni, EvaluationScheme scheme, Instructor instructor, Double maxAbsencePercentage) {
        Institution institution = persistInstitution();
        Student student = persistStudent(dni, institution);
        Subject subject = persistSubject("Materia " + dni);
        SubjectSection section = persistSection(subject, persistTerm(), scheme);
        section.setMaxAbsenceRate(maxAbsencePercentage == null ? null : Percentage.ofPoints(BigDecimal.valueOf(maxAbsencePercentage)));
        assignInstructor(section, instructor);
        ProgramEnrollment programEnrollment = persistProgramEnrollment(student, persistProgram("Carrera " + dni));
        return persistEnrollment(student, programEnrollment, section);
    }

    private void persistPresences(SubjectSectionEnrollment enrollment, Instructor instructor, int count) {
        for (int day = 1; day <= count; day++) {
            Attendance attendance = new Attendance();
            attendance.setProgramSubjectSectionEnrollment(enrollment);
            attendance.setClassDate(LocalDate.of(2020, 5, day));
            attendance.setStatus(AttendanceStatus.PRESENT);
            attendance.setRecordedBy(instructor);
            entityManager.persist(attendance);
        }
    }

    private void persistAbsences(SubjectSectionEnrollment enrollment, Instructor instructor, int count) {
        for (int day = 1; day <= count; day++) {
            Attendance attendance = new Attendance();
            attendance.setProgramSubjectSectionEnrollment(enrollment);
            attendance.setClassDate(LocalDate.of(2020, 4, day));
            attendance.setStatus(AttendanceStatus.ABSENT);
            attendance.setRecordedBy(instructor);
            entityManager.persist(attendance);
        }
    }

    @Test
    void schemeCreatedWithoutAggregationMethodStillMakesAStudentWithApprovedExamsRegular() {
        EvaluationScheme scheme = evaluationSchemeService.create(
                new CreateEvaluationSchemeRequest("Esquema desde la pantalla", 2, true, null, null, BigDecimal.valueOf(4.0), BigDecimal.valueOf(6.0), null, null, null));
        Instructor instructor = persistInstructor("71000112");
        SubjectSectionEnrollment enrollment = enrollmentWithScheme("71000111", scheme, instructor, null);
        entityManager.flush();

        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 1, null, LocalDateTime.now(), BigDecimal.valueOf(7.0), null, null, null));
        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 2, null, LocalDateTime.now(), BigDecimal.valueOf(6.0), null, null, null));

        publishLoadedItems(enrollment, instructor);
        entityManager.flush();
        entityManager.refresh(enrollment);
        assertThat(scheme.getAggregationMethod()).isEqualTo(GradeAggregationMethod.SIMPLE_AVERAGE);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.REGULAR);
    }

    @Test
    void loadingAScoreAboveTheMaxScoreFails() {
        Instructor instructor = persistInstructor("71000102");
        SubjectSectionEnrollment enrollment = enrollmentWithScheme("71000101", persistScheme(2, 1, true), instructor, null);
        entityManager.flush();

        assertThatThrownBy(() -> gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.TP, 1, null, LocalDateTime.now(), BigDecimal.valueOf(15.0), null, null, null)))
                .isInstanceOf(InvalidGradeException.class);
        assertThat(gradeItemService.listByProgramEnrollment(enrollment.getId())).isEmpty();
    }

    @Test
    void loadingANegativeScoreOrOneAboveTheGradeScaleFails() {
        Instructor instructor = persistInstructor("71000104");
        SubjectSectionEnrollment enrollment = enrollmentWithScheme("71000103", persistScheme(2, 0, true), instructor, null);
        entityManager.flush();

        assertThatThrownBy(() -> gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 1, null, LocalDateTime.now(), BigDecimal.valueOf(-1.0), null, null, null)))
                .isInstanceOf(InvalidGradeException.class);
        assertThatThrownBy(() -> gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 1, null, LocalDateTime.now(), BigDecimal.valueOf(11.0), null, null, null)))
                .isInstanceOf(InvalidGradeException.class);
    }

    @Test
    void aStudentOverTheAbsenceLimitDoesNotBecomeRegularNorFailedWhileFree() {
        Instructor instructor = persistInstructor("71000106");
        SubjectSectionEnrollment enrollment = enrollmentWithScheme("71000105", persistScheme(2, 0, true), instructor, 0.5);
        persistAbsences(enrollment, instructor, 4);
        entityManager.flush();

        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 1, null, LocalDateTime.now(), BigDecimal.valueOf(8.0), null, null, null));
        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 2, null, LocalDateTime.now(), BigDecimal.valueOf(7.0), null, null, null));

        entityManager.flush();
        entityManager.refresh(enrollment);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.IN_PROGRESS);
    }

    @Test
    void aStudentOverTheAbsenceLimitIsNotPromotedWhileFree() {
        Instructor instructor = persistInstructor("71000108");
        SubjectSectionEnrollment enrollment = enrollmentWithScheme("71000107", persistScheme(2, 0, true, 7.0), instructor, 0.5);
        persistAbsences(enrollment, instructor, 4);
        entityManager.flush();

        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 1, null, LocalDateTime.now(), BigDecimal.valueOf(9.0), null, null, null));
        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 2, null, LocalDateTime.now(), BigDecimal.valueOf(9.0), null, null, null));

        entityManager.flush();
        entityManager.refresh(enrollment);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.IN_PROGRESS);
        assertThat(enrollment.getFinalScore()).isNull();
    }

    @Test
    void justifyingAbsencesBelowTheLimitRestoresTheConditionEarnedByGrades() {
        Instructor instructor = persistInstructor("71000114");
        SubjectSectionEnrollment enrollment = enrollmentWithScheme("71000113", persistScheme(2, 0, true), instructor, 25.0);
        persistAbsences(enrollment, instructor, 2);
        persistPresences(enrollment, instructor, 2);
        entityManager.flush();
        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 1, null, LocalDateTime.now(), BigDecimal.valueOf(8.0), null, null, null));
        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 2, null, LocalDateTime.now(), BigDecimal.valueOf(7.0), null, null, null));
        publishLoadedItems(enrollment, instructor);
        entityManager.flush();
        entityManager.refresh(enrollment);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.IN_PROGRESS);

        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken(instructor.getPerson().getId().toString(), null));
        Attendance absence = attendanceRepository.findByProgramSubjectSectionEnrollmentId(enrollment.getId()).stream()
                .filter(a -> a.getStatus() == AttendanceStatus.ABSENT).findFirst().orElseThrow();
        justifyAttendanceUseCase.justify(new JustifyAttendanceCommand(absence.getId(), "certificado médico", null, "Presentado fuera de plazo"));

        entityManager.flush();
        entityManager.refresh(enrollment);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.REGULAR);
    }

    @Test
    void regularStudentWithinTheAbsenceLimitHasTheFinalLoadedAndApproved() {
        Instructor instructor = persistInstructor("71000110");
        SubjectSectionEnrollment enrollment = enrollmentWithScheme("71000109", persistScheme(0, 0, true), instructor, 0.5);
        enrollment.setStatus(EnrollmentStatus.REGULAR);
        persistPresences(enrollment, instructor, 4);
        entityManager.flush();

        loadFinalThroughBoard(enrollment, instructor, 1, 8.0);

        entityManager.flush();
        entityManager.refresh(enrollment);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.APPROVED);
    }

    @Test
    void regularStudentOverTheAbsenceLimitCannotHaveTheFinalLoaded() {
        Instructor instructor = persistInstructor("71000114");
        SubjectSectionEnrollment enrollment = enrollmentWithScheme("71000113", persistScheme(0, 0, true), instructor, 0.5);
        enrollment.setStatus(EnrollmentStatus.REGULAR);
        persistAbsences(enrollment, instructor, 4);
        entityManager.flush();

        assertThatThrownBy(() -> loadFinalThroughBoard(enrollment, instructor, 1, 8.0))
                .isInstanceOf(FinalExamBlockedByAbsencesException.class);
        assertThat(gradeItemRepository.findByProgramSubjectSectionEnrollmentId(enrollment.getId())).isEmpty();
    }

    @Test
    void regularStudentWhoseAbsencesAreOnlyPendingJustificationStillCannotHaveTheFinalLoaded() {
        Instructor instructor = persistInstructor("71000116");
        SubjectSectionEnrollment enrollment = enrollmentWithScheme("71000115", persistScheme(0, 0, true), instructor, 0.5);
        enrollment.setStatus(EnrollmentStatus.REGULAR);
        Attendance pending = new Attendance();
        pending.setProgramSubjectSectionEnrollment(enrollment);
        pending.setClassDate(LocalDate.of(2020, 4, 1));
        pending.setStatus(AttendanceStatus.JUSTIFICATION_PENDING);
        pending.setRecordedBy(instructor);
        entityManager.persist(pending);
        entityManager.flush();

        assertThatThrownBy(() -> loadFinalThroughBoard(enrollment, instructor, 1, 8.0))
                .isInstanceOf(FinalExamBlockedByAbsencesException.class);
    }

    @Test
    void changingTheEvaluationSchemeOfASectionWithPublishedGradesIsRejectedAndKeepsTheHistoricalFinalScore() {
        Institution institution = persistInstitution();
        Student student = persistStudent("71000091", institution);
        Instructor instructor = persistInstructor("71000092");
        Subject subject = persistSubject("MateriaCambioDeEsquema");
        Term term = persistTerm();
        EvaluationScheme promotionScheme = persistScheme(2, 0, true, 7.0);
        SubjectSection section = persistSection(subject, term, promotionScheme);
        assignInstructor(section, instructor);
        Program program = persistProgram("CarreraCambioDeEsquema");
        ProgramEnrollment programEnrollment = persistProgramEnrollment(student, program);
        SubjectSectionEnrollment enrollment = persistEnrollment(student, programEnrollment, section);
        entityManager.flush();
        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 1, null, LocalDateTime.now(), BigDecimal.valueOf(8.0), null, null, null));
        gradeItemService.loadProgramEnrollmentGrade(enrollment.getId(), instructor.getId(),
                new CreateGradeItemRequest(GradeItemType.EXAM, 2, null, LocalDateTime.now(), BigDecimal.valueOf(7.0), null, null, null));
        publishLoadedItems(enrollment, instructor);
        entityManager.refresh(enrollment);
        Grade historicalFinalScore = enrollment.getFinalScore();
        EnrollmentStatus historicalStatus = enrollment.getStatus();
        com.red_escuela.backend.enrollment.entity.FinalGradeType historicalFinalGradeType = enrollment.getFinalGradeType();
        EvaluationScheme stricterScheme = persistScheme(2, 0, true, 9.5);
        entityManager.flush();

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> subjectSectionService.update(section.getId(),
                new com.red_escuela.backend.academicstructure.dto.UpdateSectionRequest(null, null, null, stricterScheme.getId())))
                .isInstanceOf(com.red_escuela.backend.academicstructure.exception.SectionEvaluationSchemeLockedException.class);
        entityManager.flush();
        entityManager.clear();

        SubjectSectionEnrollment reloaded = entityManager.find(SubjectSectionEnrollment.class, enrollment.getId());
        assertThat(historicalFinalScore).isEqualTo(Grade.of(BigDecimal.valueOf(7.5)));
        assertThat(historicalStatus).isEqualTo(EnrollmentStatus.APPROVED);
        assertThat(reloaded.getSubjectSection().getEvaluationSchemeId()).isEqualTo(promotionScheme.getId());
        assertThat(reloaded.getFinalScore()).isEqualTo(historicalFinalScore);
        assertThat(reloaded.getStatus()).isEqualTo(historicalStatus);
        assertThat(reloaded.getFinalGradeType()).isEqualTo(historicalFinalGradeType);
        assertThat(gradeItemRepository.findByProgramSubjectSectionEnrollmentId(enrollment.getId()))
                .extracting(item -> item.getScore().value().doubleValue())
                .containsExactlyInAnyOrder(8.0, 7.0);
    }

    private void publishLoadedItems(SubjectSectionEnrollment enrollment, Instructor instructor) {
        entityManager.flush();
        gradeItemRepository.findByProgramSubjectSectionEnrollmentId(enrollment.getId()).stream()
                .filter(item -> item.getType() != GradeItemType.FINAL)
                .forEach(item -> sectionGradeItemPublisher.publishProgramSection(
                        enrollment.getSubjectSection().getId(), instructor.getId(), instructor.getPerson().getId(),
                        new PublishGradeItemRequest(item.getType(), item.getSequenceNumber())));
        entityManager.flush();
    }

    private GradeItem publishedExam(String dni, double score) {
        Instructor instructor = persistInstructor(dni);
        SubjectSection section = publicationSection(instructor, "MateriaCorregir" + dni);
        SubjectSectionEnrollment enrollment = enrollInSection(dni + "1", section);
        loadExam(enrollment, instructor, 1, score);
        entityManager.flush();
        publishExam(section, instructor, 1);
        entityManager.flush();
        return gradeItemRepository.findByProgramSubjectSectionEnrollmentId(enrollment.getId()).get(0);
    }

    private GradeItemAuditResponse correct(GradeItem item, double newScore, String reason) {
        return publishedGradeCorrector.correct(item.getId(),
                new CorrectGradeItemRequest(Grade.of(BigDecimal.valueOf(newScore)), reason, null), item.getProgramSubjectSectionEnrollment().getStudent().getPerson().getId());
    }

    private SubjectSectionEnrollment publishedPair(String dni, double first, double second, Double promotionMinGrade) {
        Instructor instructor = persistInstructor(dni);
        Subject subject = persistSubject("MateriaRecalculo" + dni);
        SubjectSection section = persistSection(subject, persistTerm(), persistScheme(2, 0, true, promotionMinGrade));
        assignInstructor(section, instructor);
        SubjectSectionEnrollment enrollment = enrollInSection(dni + "1", section);
        loadExam(enrollment, instructor, 1, first);
        loadExam(enrollment, instructor, 2, second);
        entityManager.flush();
        publishExam(section, instructor, 1);
        publishExam(section, instructor, 2);
        entityManager.flush();
        return enrollment;
    }

    private GradeItem examOf(SubjectSectionEnrollment enrollment, int sequence) {
        return gradeItemRepository.findByProgramSubjectSectionEnrollmentId(enrollment.getId()).stream()
                .filter(item -> item.getSequenceNumber() == sequence)
                .findFirst().orElseThrow();
    }

    @Test
    void correctingAFailedEnrollmentAboveTheRegularMinimumMakesItRegular() {
        SubjectSectionEnrollment enrollment = publishedPair("73200001", 3.0, 4.0, null);
        entityManager.refresh(enrollment);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.FAILED);

        correct(examOf(enrollment, 1), 5.0, "Error de carga del docente");
        entityManager.flush();
        entityManager.refresh(enrollment);

        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.REGULAR);
        assertThat(enrollment.getFinalScore()).isNull();
        assertThat(gradeItemAuditReader.historyOf(examOf(enrollment, 1).getId())).hasSize(1);
    }

    @Test
    void correctingAPromotedEnrollmentBelowThePromotionGradeDropsTheFinalScoreAndPromotion() {
        SubjectSectionEnrollment enrollment = publishedPair("73200002", 8.0, 8.0, 7.0);
        entityManager.refresh(enrollment);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.APPROVED);
        assertThat(enrollment.getFinalScore()).isEqualTo(Grade.of(BigDecimal.valueOf(8.0)));

        correct(examOf(enrollment, 1), 5.0, "Error de carga del docente");
        entityManager.flush();
        entityManager.refresh(enrollment);

        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.REGULAR);
        assertThat(enrollment.getFinalScore()).isNull();
        assertThat(enrollment.getFinalGradeType()).isNull();
    }

    @Test
    void correctingAPromotedEnrollmentBelowTheRegularMinimumMakesItFailed() {
        SubjectSectionEnrollment enrollment = publishedPair("73200003", 8.0, 7.0, 7.0);
        entityManager.refresh(enrollment);
        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.APPROVED);

        correct(examOf(enrollment, 1), 1.0, "Error de carga del docente");
        correct(examOf(enrollment, 2), 2.0, "Error de carga del docente");
        entityManager.flush();
        entityManager.refresh(enrollment);

        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.FAILED);
        assertThat(enrollment.getFinalScore()).isNull();
        assertThat(enrollment.getFinalGradeType()).isNull();
    }

    @Test
    void publishingAnItemEmitsOneEventWithTheStudentsOfThatItem() {
        Instructor instructor = persistInstructor("73000001");
        SubjectSection section = publicationSection(instructor, "MateriaEventoPublicar");
        SubjectSectionEnrollment first = enrollInSection("73000002", section);
        SubjectSectionEnrollment second = enrollInSection("73000003", section);
        enrollInSection("73000004", section);
        loadExam(first, instructor, 1, 7.0);
        loadExam(second, instructor, 1, 8.0);
        loadExam(first, instructor, 2, 6.0);
        entityManager.flush();

        publishExam(section, instructor, 1);

        var events = applicationEvents.stream(GradesPublishedEvent.class).toList();
        assertThat(events).hasSize(1);
        assertThat(events.get(0).sectionId()).isEqualTo(section.getId());
        assertThat(events.get(0).gradeTypeLabel()).isEqualTo("Parcial");
        assertThat(events.get(0).studentPersonIds())
                .containsExactlyInAnyOrder(first.getStudent().getPerson().getId(), second.getStudent().getPerson().getId());
    }

    @Test
    void failedPublishingEmitsNoEvent() {
        Instructor instructor = persistInstructor("73000005");
        SubjectSection section = publicationSection(instructor, "MateriaSinEvento");
        enrollInSection("73000006", section);
        entityManager.flush();

        assertThatThrownBy(() -> publishExam(section, instructor, 1)).isInstanceOf(NoPendingGradesToPublishException.class);

        assertThat(applicationEvents.stream(GradesPublishedEvent.class)).isEmpty();
    }

    @Test
    void correctingAPublishedGradeStoresAuditChangesScoreAndEmitsEvent() {
        GradeItem item = publishedExam("73100001", 5.0);

        GradeItemAuditResponse audit = correct(item, 9.0, "  Error de carga del docente  ");
        entityManager.flush();

        assertThat(gradeItemRepository.findById(item.getId()).orElseThrow().getScore()).isEqualTo(Grade.of(BigDecimal.valueOf(9.0)));
        assertThat(audit.previousScore()).isEqualTo(Grade.of(BigDecimal.valueOf(5.0)));
        assertThat(audit.newScore()).isEqualTo(Grade.of(BigDecimal.valueOf(9.0)));
        assertThat(audit.reason()).isEqualTo("Error de carga del docente");
        assertThat(audit.kind()).isEqualTo(GradeItemAuditKind.CORRECTION);
        assertThat(audit.changedAt()).isNotNull();
        assertThat(gradeItemAuditReader.historyOf(item.getId())).hasSize(1);
        var events = applicationEvents.stream(GradeCorrectedEvent.class).toList();
        assertThat(events).hasSize(1);
        assertThat(events.get(0).studentPersonId()).isEqualTo(item.getProgramSubjectSectionEnrollment().getStudent().getPerson().getId());
        assertThat(events.get(0).gradeTypeLabel()).isEqualTo("Parcial");
        assertThat(events.get(0).reason()).isEqualTo("Error de carga del docente");
    }

    @Test
    void correctingADraftGradeFailsBecauseItIsNotPublished() {
        Instructor instructor = persistInstructor("73100002");
        SubjectSection section = publicationSection(instructor, "MateriaBorradorCorregir");
        SubjectSectionEnrollment enrollment = enrollInSection("73100003", section);
        loadExam(enrollment, instructor, 1, 5.0);
        entityManager.flush();
        GradeItem draft = gradeItemRepository.findByProgramSubjectSectionEnrollmentId(enrollment.getId()).get(0);

        assertThatThrownBy(() -> correct(draft, 9.0, "Motivo válido")).isInstanceOf(GradeItemNotPublishedException.class);

        assertThat(applicationEvents.stream(GradeCorrectedEvent.class)).isEmpty();
    }

    @Test
    void correctingOnTheLastDayOfTheTermIsAllowed() {
        GradeItem item = publishedExam("73100004", 5.0);
        MutableClock.INSTANCE.setDate(LocalDate.of(2999, 12, 31));

        correct(item, 6.0, "Motivo válido");

        assertThat(applicationEvents.stream(GradeCorrectedEvent.class)).hasSize(1);
    }

    @Test
    void correctingAfterTheTermEndedFailsAndKeepsTheScore() {
        GradeItem item = publishedExam("73100005", 5.0);
        MutableClock.INSTANCE.setDate(LocalDate.of(3000, 1, 1));

        assertThatThrownBy(() -> correct(item, 6.0, "Motivo válido")).isInstanceOf(GradeCorrectionPeriodEndedException.class);

        assertThat(gradeItemRepository.findById(item.getId()).orElseThrow().getScore()).isEqualTo(Grade.of(BigDecimal.valueOf(5.0)));
        assertThat(gradeItemAuditReader.historyOf(item.getId())).isEmpty();
        assertThat(applicationEvents.stream(GradeCorrectedEvent.class)).isEmpty();
    }

    @Test
    void correctionReasonOutsideFiveToFiveHundredCharactersFails() {
        GradeItem item = publishedExam("73100006", 5.0);

        assertThatThrownBy(() -> correct(item, 6.0, "abcd")).isInstanceOf(InvalidGradeCorrectionReasonException.class);
        assertThatThrownBy(() -> correct(item, 6.0, "    ab    ")).isInstanceOf(InvalidGradeCorrectionReasonException.class);
        assertThatThrownBy(() -> correct(item, 6.0, "a".repeat(501))).isInstanceOf(InvalidGradeCorrectionReasonException.class);
        assertThatThrownBy(() -> correct(item, 6.0, null)).isInstanceOf(InvalidGradeCorrectionReasonException.class);
        assertThat(gradeItemAuditReader.historyOf(item.getId())).isEmpty();
    }

    @Test
    void correctionReasonOfExactlyFiveAndFiveHundredCharactersIsAccepted() {
        GradeItem item = publishedExam("73100007", 5.0);

        correct(item, 6.0, "abcde");
        correct(item, 7.0, "a".repeat(500));

        assertThat(gradeItemAuditReader.historyOf(item.getId())).hasSize(2);
    }

    @Test
    void correctingWithTheSameScoreFailsWithoutAuditOrEvent() {
        GradeItem item = publishedExam("73100008", 5.0);

        assertThatThrownBy(() -> correct(item, 5.0, "Motivo válido")).isInstanceOf(GradeCorrectionNoChangeException.class);

        assertThat(gradeItemAuditReader.historyOf(item.getId())).isEmpty();
        assertThat(applicationEvents.stream(GradeCorrectedEvent.class)).isEmpty();
    }

    @Test
    void auditHistoryListsNewestCorrectionFirst() {
        GradeItem item = publishedExam("73100009", 5.0);
        correct(item, 6.0, "Primera corrección");
        MutableClock.INSTANCE.advance(java.time.Duration.ofMinutes(5));
        correct(item, 8.0, "Segunda corrección");
        entityManager.flush();

        var history = gradeItemAuditReader.historyOf(item.getId());

        assertThat(history).extracting(GradeItemAuditResponse::reason).containsExactly("Segunda corrección", "Primera corrección");
    }

    private record DraftPair(SubjectSectionEnrollment enrollment, SubjectSection section, Instructor instructor) {
    }

    private DraftPair draftPair(String dni, double first, double second, Double promotionMinGrade) {
        Instructor instructor = persistInstructor(dni);
        Subject subject = persistSubject("MateriaBorrador" + dni);
        SubjectSection section = persistSection(subject, persistTerm(), persistScheme(2, 0, true, promotionMinGrade));
        assignInstructor(section, instructor);
        SubjectSectionEnrollment enrollment = enrollInSection(dni + "1", section);
        loadExam(enrollment, instructor, 1, first);
        loadExam(enrollment, instructor, 2, second);
        entityManager.flush();
        entityManager.refresh(enrollment);
        return new DraftPair(enrollment, section, instructor);
    }

    @Test
    void draftGradesDoNotChangeTheEnrollmentConditionUntilTheyArePublished() {
        DraftPair draft = draftPair("73300001", 3.0, 4.0, null);

        assertThat(draft.enrollment().getStatus()).isEqualTo(EnrollmentStatus.IN_PROGRESS);

        publishExam(draft.section(), draft.instructor(), 1);
        entityManager.flush();
        entityManager.refresh(draft.enrollment());
        assertThat(draft.enrollment().getStatus()).isEqualTo(EnrollmentStatus.IN_PROGRESS);

        publishExam(draft.section(), draft.instructor(), 2);
        entityManager.flush();
        entityManager.refresh(draft.enrollment());
        assertThat(draft.enrollment().getStatus()).isEqualTo(EnrollmentStatus.FAILED);
    }

    @Test
    void draftPromotionGradesDoNotApproveTheEnrollmentUntilTheyArePublished() {
        DraftPair draft = draftPair("73300002", 8.0, 8.0, 7.0);

        assertThat(draft.enrollment().getStatus()).isEqualTo(EnrollmentStatus.IN_PROGRESS);
        assertThat(draft.enrollment().getFinalScore()).isNull();

        publishExam(draft.section(), draft.instructor(), 1);
        publishExam(draft.section(), draft.instructor(), 2);
        entityManager.flush();
        entityManager.refresh(draft.enrollment());

        assertThat(draft.enrollment().getStatus()).isEqualTo(EnrollmentStatus.APPROVED);
        assertThat(draft.enrollment().getFinalScore()).isEqualTo(Grade.of(BigDecimal.valueOf(8.0)));
    }

    @Test
    void aDraftItemLoadedAfterPublishingTheOthersDoesNotCountUntilItIsPublished() {
        DraftPair draft = draftPair("73300003", 8.0, 8.0, 7.0);
        publishExam(draft.section(), draft.instructor(), 1);
        entityManager.flush();
        entityManager.refresh(draft.enrollment());

        assertThat(draft.enrollment().getStatus()).isEqualTo(EnrollmentStatus.IN_PROGRESS);
    }

    @Autowired
    private DependentSubjectApprovalReviewer dependentSubjectApprovalReviewer;

    private record PendingPromotion(
            SubjectSectionEnrollment enrollment, SubjectSectionEnrollment prerequisiteEnrollment, SubjectSection section,
            Instructor instructor, Program program) {
    }

    private PendingPromotion promotedWithUnmetPrerequisite(String dni) {
        Institution institution = persistInstitution();
        Student student = persistStudent(dni, institution);
        Instructor instructor = persistInstructor(dni + "9");
        Subject subject = persistSubject("MateriaPendiente" + dni);
        Subject prerequisiteSubject = persistSubject("CorrelativaPendiente" + dni);
        Term term = persistTerm();
        SubjectSection section = persistSection(subject, term, persistScheme(2, 0, true, 7.0));
        SubjectSection prerequisiteSection = persistSection(prerequisiteSubject, term, persistScheme(2, 0, true, 7.0));
        assignInstructor(section, instructor);
        Program program = persistProgram("CarreraPendiente" + dni);
        program.setTotalCreditsRequired(20);
        persistProgramSubjectWithUnmetPrerequisite(program, subject, prerequisiteSubject);
        ProgramEnrollment programEnrollment = persistProgramEnrollment(student, program);
        SubjectSectionEnrollment enrollment = persistEnrollment(student, programEnrollment, section);
        SubjectSectionEnrollment prerequisiteEnrollment = persistEnrollment(student, programEnrollment, prerequisiteSection);
        prerequisiteEnrollment.setStatus(EnrollmentStatus.REGULAR);
        entityManager.flush();
        loadExam(enrollment, instructor, 1, 8.0);
        loadExam(enrollment, instructor, 2, 9.0);
        publishLoadedItems(enrollment, instructor);
        entityManager.flush();
        entityManager.refresh(enrollment);
        return new PendingPromotion(enrollment, prerequisiteEnrollment, section, instructor, program);
    }

    private void changePrerequisiteStatus(PendingPromotion pending, EnrollmentStatus status, boolean approved) {
        pending.prerequisiteEnrollment().setStatus(status);
        entityManager.flush();
        dependentSubjectApprovalReviewer.onSubjectApprovalStandingChanged(
                SubjectApprovalStandingChangedEvent.changedFor(
                        pending.enrollment().getProgramEnrollment().getId(),
                        TestCurriculumPlans.planOf(pending.program()).getId(),
                        pending.prerequisiteEnrollment().subjectId(), approved));
        entityManager.flush();
        entityManager.refresh(pending.enrollment());
    }

    private void persistClosure(PendingPromotion pending, ClosureStatus status) {
        entityManager.persist(CommissionClosure.builder()
                .sectionKind(SectionKind.PROGRAM)
                .sectionId(pending.section().getId())
                .status(status)
                .reportNumber("1")
                .closedAt(LocalDateTime.now())
                .closedAutomatically(status == ClosureStatus.CLOSED)
                .build());
        entityManager.flush();
    }

    private long graduationRequestsOf(PendingPromotion pending) {
        entityManager.flush();
        return entityManager.createQuery(
                        "select count(e) from GraduationRequest e where e.programEnrollment.id = :id", Long.class)
                .setParameter("id", pending.enrollment().getProgramEnrollment().getId())
                .getSingleResult();
    }

    @Test
    void promotionWithPendingPrerequisiteApprovesItselfWhenThePrerequisiteIsApprovedAndRevertsWhenItIsLost() {
        PendingPromotion pending = promotedWithUnmetPrerequisite("71000201");
        assertThat(pending.enrollment().getStatus()).isEqualTo(EnrollmentStatus.APPROVAL_PENDING);
        assertThat(graduationRequestsOf(pending)).isZero();

        changePrerequisiteStatus(pending, EnrollmentStatus.APPROVED, true);

        assertThat(pending.enrollment().getStatus()).isEqualTo(EnrollmentStatus.APPROVED);
        assertThat(pending.enrollment().getFinalGradeType()).isEqualTo(FinalGradeType.PROMOTION);
        assertThat(pending.enrollment().getFinalScore().value()).isEqualByComparingTo("8.5");
        assertThat(graduationRequestsOf(pending)).isZero();

        changePrerequisiteStatus(pending, EnrollmentStatus.REGULAR, false);

        assertThat(pending.enrollment().getStatus()).isEqualTo(EnrollmentStatus.APPROVAL_PENDING);
        assertThat(pending.enrollment().getFinalScore().value()).isEqualByComparingTo("8.5");
    }

    @Test
    void approvalPendingEnrollmentOfAClosedActaRequestsGraduationWhenItApprovesItself() {
        PendingPromotion pending = promotedWithUnmetPrerequisite("71000211");
        persistClosure(pending, ClosureStatus.CLOSED);

        changePrerequisiteStatus(pending, EnrollmentStatus.APPROVED, true);

        assertThat(pending.enrollment().getStatus()).isEqualTo(EnrollmentStatus.APPROVED);
        assertThat(graduationRequestsOf(pending)).isEqualTo(1);
    }

    @Test
    void correctingTheGradeOfAnApprovalPendingEnrollmentOfAReopenedActaRebuildsItsCondition() {
        PendingPromotion pending = promotedWithUnmetPrerequisite("71000221");
        persistClosure(pending, ClosureStatus.REOPENED);
        GradeItem secondExam = gradeItemRepository.findByProgramSubjectSectionEnrollmentId(pending.enrollment().getId()).stream()
                .filter(item -> item.getSequenceNumber() == 2).findFirst().orElseThrow();

        correct(secondExam, 5.0, "Error de carga");
        entityManager.flush();
        entityManager.refresh(pending.enrollment());

        assertThat(pending.enrollment().getStatus()).isEqualTo(EnrollmentStatus.REGULAR);
        assertThat(pending.enrollment().getFinalScore()).isNull();
    }

    @Autowired
    private GraduationRequestTriggerPort graduationRequestTrigger;

    @Test
    void graduationIsNotRequestedWhileAnyPromotedSubjectHasAnOpenActaEvenIfAnotherTriggerFires() {
        PendingPromotion pending = promotedWithUnmetPrerequisite("71000231");
        changePrerequisiteStatus(pending, EnrollmentStatus.APPROVED, true);
        Long programEnrollmentId = pending.enrollment().getProgramEnrollment().getId();

        graduationRequestTrigger.requestGraduationIfEligible(programEnrollmentId);

        assertThat(pending.enrollment().getStatus()).isEqualTo(EnrollmentStatus.APPROVED);
        assertThat(graduationRequestsOf(pending)).isZero();

        persistClosure(pending, ClosureStatus.CLOSED);
        graduationRequestTrigger.requestGraduationIfEligible(programEnrollmentId);

        assertThat(graduationRequestsOf(pending)).isEqualTo(1);
    }

    @Autowired
    private ExpireApprovalPendingPromotionsJob expireApprovalPendingPromotionsJob;

    private static final LocalDate JOB_DAY = LocalDate.of(2031, 6, 15);

    private void gradedOn(PendingPromotion pending, LocalDate gradedOn) {
        pending.enrollment().setFinalScoreDate(gradedOn);
        entityManager.flush();
    }

    private void configureApprovalPendingValidityYears(int years) {
        entityManager.createQuery("select i from Institution i", Institution.class).getResultList()
                .forEach(institution -> institution.setApprovalPendingValidityYears(years));
        entityManager.flush();
    }

    private long systemRevertsOf(PendingPromotion pending) {
        entityManager.flush();
        return entityManager.createQuery(
                        "select count(a) from GradeItemAudit a where a.enrollmentId = :id and a.kind = :kind", Long.class)
                .setParameter("id", pending.enrollment().getId())
                .setParameter("kind", GradeItemAuditKind.SYSTEM_REVERT)
                .getSingleResult();
    }

    @Test
    void givenDefaultValidity_whenGradedExactlyFiveYearsAgo_thenPendingPromotionDoesNotExpire() {
        PendingPromotion pending = promotedWithUnmetPrerequisite("71000301");
        gradedOn(pending, JOB_DAY.minusYears(5));

        int expired = expireApprovalPendingPromotionsJob.expireDuePromotionsOn(JOB_DAY);
        entityManager.flush();
        entityManager.refresh(pending.enrollment());

        assertThat(expired).isZero();
        assertThat(pending.enrollment().getStatus()).isEqualTo(EnrollmentStatus.APPROVAL_PENDING);
    }

    @Test
    void givenDefaultValidity_whenGradedOneDayMoreThanFiveYearsAgo_thenPendingPromotionExpiresToRegularLosingThePromotion() {
        PendingPromotion pending = promotedWithUnmetPrerequisite("71000311");
        gradedOn(pending, JOB_DAY.minusYears(5).minusDays(1));

        int expired = expireApprovalPendingPromotionsJob.expireDuePromotionsOn(JOB_DAY);
        entityManager.flush();
        entityManager.refresh(pending.enrollment());

        assertThat(expired).isEqualTo(1);
        assertThat(pending.enrollment().getStatus()).isEqualTo(EnrollmentStatus.REGULAR);
        assertThat(pending.enrollment().getFinalScore()).isNull();
        assertThat(pending.enrollment().getFinalGradeType()).isNull();
        assertThat(pending.enrollment().getFinalScoreDate()).isNull();
        assertThat(pending.enrollment().getPromotionExpiredOn()).isEqualTo(JOB_DAY);
        assertThat(systemRevertsOf(pending)).isEqualTo(1);
    }

    @Test
    void givenConfiguredValidityOfTwoYears_whenGradedThreeYearsAgo_thenPendingPromotionExpires() {
        PendingPromotion pending = promotedWithUnmetPrerequisite("71000321");
        configureApprovalPendingValidityYears(2);
        gradedOn(pending, JOB_DAY.minusYears(3));

        int expired = expireApprovalPendingPromotionsJob.expireDuePromotionsOn(JOB_DAY);
        entityManager.flush();
        entityManager.refresh(pending.enrollment());

        assertThat(expired).isEqualTo(1);
        assertThat(pending.enrollment().getStatus()).isEqualTo(EnrollmentStatus.REGULAR);
    }

    @Test
    void givenConfiguredValidityOfEightYears_whenGradedSixYearsAgo_thenPendingPromotionDoesNotExpire() {
        PendingPromotion pending = promotedWithUnmetPrerequisite("71000331");
        configureApprovalPendingValidityYears(8);
        gradedOn(pending, JOB_DAY.minusYears(6));

        int expired = expireApprovalPendingPromotionsJob.expireDuePromotionsOn(JOB_DAY);
        entityManager.flush();
        entityManager.refresh(pending.enrollment());

        assertThat(expired).isZero();
        assertThat(pending.enrollment().getStatus()).isEqualTo(EnrollmentStatus.APPROVAL_PENDING);
    }

    @Test
    void givenAnExpiredPendingPromotion_whenTheJobRunsTwice_thenTheSecondRunChangesNothing() {
        PendingPromotion pending = promotedWithUnmetPrerequisite("71000341");
        gradedOn(pending, JOB_DAY.minusYears(6));

        int firstRun = expireApprovalPendingPromotionsJob.expireDuePromotionsOn(JOB_DAY);
        int secondRun = expireApprovalPendingPromotionsJob.expireDuePromotionsOn(JOB_DAY.plusDays(1));
        entityManager.flush();
        entityManager.refresh(pending.enrollment());

        assertThat(firstRun).isEqualTo(1);
        assertThat(secondRun).isZero();
        assertThat(pending.enrollment().getPromotionExpiredOn()).isEqualTo(JOB_DAY);
        assertThat(systemRevertsOf(pending)).isEqualTo(1);
    }

    @Test
    void givenAPendingPromotionApprovedBeforeItsExpiry_whenTheJobRuns_thenTheApprovedSubjectIsUntouched() {
        PendingPromotion pending = promotedWithUnmetPrerequisite("71000351");
        changePrerequisiteStatus(pending, EnrollmentStatus.APPROVED, true);
        gradedOn(pending, JOB_DAY.minusYears(6));

        int expired = expireApprovalPendingPromotionsJob.expireDuePromotionsOn(JOB_DAY);
        entityManager.flush();
        entityManager.refresh(pending.enrollment());

        assertThat(expired).isZero();
        assertThat(pending.enrollment().getStatus()).isEqualTo(EnrollmentStatus.APPROVED);
        assertThat(pending.enrollment().getFinalGradeType()).isEqualTo(FinalGradeType.PROMOTION);
    }

    @Test
    void givenAnExpiredPromotion_whenThePrerequisiteIsApprovedLater_thenTheSubjectStaysRegularAndMustTakeTheFinal() {
        PendingPromotion pending = promotedWithUnmetPrerequisite("71000361");
        gradedOn(pending, JOB_DAY.minusYears(6));
        expireApprovalPendingPromotionsJob.expireDuePromotionsOn(JOB_DAY);

        changePrerequisiteStatus(pending, EnrollmentStatus.APPROVED, true);

        assertThat(pending.enrollment().getStatus()).isEqualTo(EnrollmentStatus.REGULAR);
        assertThat(pending.enrollment().getFinalScore()).isNull();
    }

    @Test
    void givenAnOldApprovalPendingByFinalExam_whenTheJobRuns_thenItIsNotTouched() {
        PendingPromotion pending = promotedWithUnmetPrerequisite("71000371");
        pending.enrollment().setFinalGradeType(FinalGradeType.FINAL_EXAM);
        gradedOn(pending, JOB_DAY.minusYears(9));

        int expired = expireApprovalPendingPromotionsJob.expireDuePromotionsOn(JOB_DAY);
        entityManager.flush();
        entityManager.refresh(pending.enrollment());

        assertThat(expired).isZero();
        assertThat(pending.enrollment().getStatus()).isEqualTo(EnrollmentStatus.APPROVAL_PENDING);
        assertThat(pending.enrollment().getFinalGradeType()).isEqualTo(FinalGradeType.FINAL_EXAM);
        assertThat(pending.enrollment().getFinalScore()).isNotNull();
    }
}

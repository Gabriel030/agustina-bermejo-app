package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.dto.UpdateCourseRequest;
import com.red_escuela.backend.academicstructure.service.CourseService;
import com.red_escuela.backend.testsupport.TermFixtures;
import com.red_escuela.backend.testsupport.AsyncNotifications;
import com.red_escuela.backend.testsupport.CourseEditionFixtures;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.repository.AcademicOfferingCycleRepository;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.dto.CreateCourseEnrollmentRequest;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.notification.entity.Notification;
import com.red_escuela.backend.notification.entity.NotificationType;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.identity.repository.AddressRepository;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import com.red_escuela.backend.academicstructure.repository.CourseRepository;
import com.red_escuela.backend.identity.repository.InstitutionRepository;
import com.red_escuela.backend.notification.repository.NotificationRepository;
import com.red_escuela.backend.identity.repository.PersonRepository;
import com.red_escuela.backend.identity.repository.StudentRepository;
import com.red_escuela.backend.academicstructure.repository.TermRepository;
import com.red_escuela.backend.academicstructure.dto.CourseOpenEditionResponse;
import com.red_escuela.backend.academicstructure.dto.CourseResponse;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.CourseEditionPeriod;
import com.red_escuela.backend.academicstructure.service.CourseEditionAvailabilityReader;
import com.red_escuela.backend.enrollment.api.WithdrawalCause;
import com.red_escuela.backend.enrollment.exception.AlreadyEnrolledInCourseException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import com.red_escuela.backend.enrollment.dto.WaitlistVerdict;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CourseEnrollmentServiceTest extends AbstractIntegrationTest {
    @MockitoBean
    private WaitlistCandidateEligibility waitlistCandidateEligibility;

    @BeforeEach
    void approveEveryWaitlistCandidate() {
        when(waitlistCandidateEligibility.evaluate(any())).thenReturn(WaitlistVerdict.passing());
    }

    @Autowired
    private CourseEnrollmentService courseEnrollmentService;

    @Autowired
    private CourseEditionAvailabilityReader availabilityReader;

    @Autowired
    private CourseService courseService;

    @Autowired
    private CourseEnrollmentWaitlistExpiryJob waitlistExpiryJob;

    @Autowired
    private CourseEnrollmentRepository courseEnrollmentRepository;

    @Autowired
    private AcademicOfferingCycleRepository academicOfferingCycleRepository;

    @Autowired
    private CourseRepository courseRepository;

    @Autowired
    private TermRepository termRepository;

    @Autowired
    private InstitutionRepository institutionRepository;

    @Autowired
    private StudentRepository studentRepository;

    @Autowired
    private PersonRepository personRepository;

    @Autowired
    private AddressRepository addressRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    private Student persistStudent(String dni) {
        Address address = addressRepository.save(new Address());
        Person person = new Person();
        person.setName("Alumno");
        person.setLastname(dni);
        person.setDni(dni);
        person.setUsername(dni);
        person.setEmail(dni + "@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        person = personRepository.save(person);

        Institution institution = new Institution();
        institution.setName("Instituto de prueba " + System.nanoTime());
        institution = institutionRepository.save(institution);

        Student student = new Student();
        student.setPerson(person);
        student.setInstitution(institution);
        student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
        return studentRepository.save(student);
    }

    private Term persistTerm(LocalDateTime startDate) {
        Term term = TermFixtures.newTerm();
        term.setYear(2026);
        term.setStatus(StatusType.ACTIVE);
        term.setStartDate(startDate);
        return termRepository.save(term);
    }

    private Course persistCourse(Term term, Integer capacity, Integer waitlistDeadlineOffsetDays) {
        Course course = new Course();
        course.setName("Curso con cupo " + System.nanoTime());
        course.setTerm(term);
        course.setCapacity(capacity);
        course.setIsActive(StatusType.ACTIVE);
        course.setWaitlistDeadlineOffsetDays(waitlistDeadlineOffsetDays);
        return courseRepository.save(course);
    }

    private Course persistCourseWithOpenEdition(Term term, Integer capacity, Integer waitlistDeadlineOffsetDays) {
        Course course = persistCourse(term, capacity, waitlistDeadlineOffsetDays);
        persistEdition(course, term, AcademicOfferingCycleStatus.APPROVED);
        return course;
    }

    private Long persistEdition(Course course, Term term, AcademicOfferingCycleStatus status) {
        Person creator = persistStudent("E" + System.nanoTime() % 1_000_000_000L).getPerson();
        return academicOfferingCycleRepository.save(
                CourseEditionFixtures.newEdition(course, term, status, creator)).getId();
    }

    private Long persistEditionWithWindow(Course course, Term term, LocalDateTime opens, LocalDateTime closes) {
        AcademicOfferingCycle edition = CourseEditionFixtures.newEdition(course, term,
                AcademicOfferingCycleStatus.APPROVED, persistStudent("E" + System.nanoTime() % 1_000_000_000L).getPerson());
        edition.setCoursePeriod(new CourseEditionPeriod(LocalDate.of(2026, 4, 1), null, opens, closes));
        return academicOfferingCycleRepository.save(edition).getId();
    }

    private CourseEnrollment enrollInEdition(String dni, Course course, Long editionId) {
        return courseEnrollmentService.enroll(persistStudent(dni).getId(),
                new CreateCourseEnrollmentRequest(course.getId(), null, editionId));
    }

    @Test
    void enrollmentTakesTheOnlyEditionWithItsRegistrationOpen() {
        Term term = persistTerm(LocalDateTime.now().plusMonths(1));
        Course course = persistCourse(term, null, null);
        persistEditionWithWindow(course, term, null, LocalDateTime.now().minusDays(1));
        Long open = persistEditionWithWindow(course, term, LocalDateTime.now().minusDays(1), null);
        persistEdition(course, term, AcademicOfferingCycleStatus.DRAFT);

        CourseEnrollment enrollment = enrollInEdition("96000001", course, null);

        assertThat(enrollment.getAcademicOfferingCycleId()).isEqualTo(open);
    }

    @Test
    void eachEditionFillsItsOwnSeatsAndPromotesOnlyItsOwnWaitlist() {
        Term term = persistTerm(LocalDateTime.now().plusMonths(1));
        Course course = persistCourse(term, 1, null);
        Long first = persistEdition(course, term, AcademicOfferingCycleStatus.APPROVED);
        Long second = persistEdition(course, term, AcademicOfferingCycleStatus.APPROVED);

        CourseEnrollment seatedInFirst = enrollInEdition("96000011", course, first);
        CourseEnrollment seatedInSecond = enrollInEdition("96000012", course, second);
        CourseEnrollment waitingInSecond = enrollInEdition("96000013", course, second);
        CourseEnrollment waitingInFirst = enrollInEdition("96000014", course, first);
        courseEnrollmentService.withdraw(seatedInFirst.getId(), new EnrollmentWithdrawal(null, null, WithdrawalCause.VOLUNTARY));

        assertThat(seatedInSecond.getStatus()).isEqualTo(EnrollmentStatus.ENROLLED);
        assertThat(courseEnrollmentRepository.findById(waitingInFirst.getId()).orElseThrow().getStatus())
                .isEqualTo(EnrollmentStatus.ENROLLED);
        assertThat(courseEnrollmentRepository.findById(waitingInSecond.getId()).orElseThrow().getStatus())
                .isEqualTo(EnrollmentStatus.WAITLISTED);
    }

    @Test
    void secondActiveEnrollmentInAnotherEditionOfTheSameCourseIsRejected() {
        Term term = persistTerm(LocalDateTime.now().plusMonths(1));
        Course course = persistCourse(term, null, null);
        Long first = persistEdition(course, term, AcademicOfferingCycleStatus.APPROVED);
        Long second = persistEdition(course, term, AcademicOfferingCycleStatus.APPROVED);
        Long studentId = persistStudent("96000021").getId();
        courseEnrollmentService.enroll(studentId, new CreateCourseEnrollmentRequest(course.getId(), null, first));

        assertThatThrownBy(() -> courseEnrollmentService.enroll(studentId,
                new CreateCourseEnrollmentRequest(course.getId(), null, second)))
                .isInstanceOf(AlreadyEnrolledInCourseException.class);
    }

    @Test
    void courseAvailabilityFollowsItsOpenEditions() {
        Term term = persistTerm(LocalDateTime.now().plusMonths(1));
        Course course = persistCourse(term, 1, null);
        Long full = persistEdition(course, term, AcademicOfferingCycleStatus.APPROVED);
        persistEditionWithWindow(course, term, null, LocalDateTime.now().minusDays(1));
        enrollInEdition("96000031", course, full);

        CourseResponse withOneFullEdition = availabilityReader.addAvailability(CourseResponse.from(course));
        Long free = persistEdition(course, term, AcademicOfferingCycleStatus.APPROVED);
        CourseResponse withAFreeEdition = availabilityReader.addAvailability(CourseResponse.from(course));

        assertThat(withOneFullEdition.isRegistrationOpen()).isTrue();
        assertThat(withOneFullEdition.getFull()).isTrue();
        assertThat(withOneFullEdition.getOpenEditions()).extracting(CourseOpenEditionResponse::id).containsExactly(full);
        assertThat(withAFreeEdition.getFull()).isFalse();
        assertThat(withAFreeEdition.getOpenEditions()).extracting(CourseOpenEditionResponse::id).containsExactly(full, free);
    }

    @Test
    void courseWithoutApprovedEditionIsNotOpenForRegistration() {
        Course course = persistCourse(persistTerm(LocalDateTime.now().plusMonths(1)), null, null);

        CourseResponse response = availabilityReader.addAvailability(CourseResponse.from(course));

        assertThat(response.isRegistrationOpen()).isFalse();
        assertThat(response.getFull()).isFalse();
        assertThat(response.getOpenEditions()).isEmpty();
    }

    @Test
    void changingTheCourseRegistrationWindowReachesOnlyTheUnclosedEditionsThatSharedIt() {
        LocalDateTime opens = LocalDateTime.of(2026, 2, 1, 0, 0);
        LocalDateTime closes = LocalDateTime.of(2026, 2, 28, 23, 59);
        LocalDateTime newCloses = LocalDateTime.of(2026, 3, 31, 23, 59);
        Term term = persistTerm(LocalDateTime.now().plusMonths(1));
        Course course = persistCourse(term, null, null);
        course.setRegistrationStart(opens);
        course.setRegistrationEnd(closes);
        Long shared = persistEditionWithWindow(course, term, opens, closes);
        Long own = persistEditionWithWindow(course, term, opens, closes.plusDays(5));
        Long closed = persistEditionWithWindow(course, term, opens, closes);
        academicOfferingCycleRepository.findById(closed).orElseThrow().setStatus(AcademicOfferingCycleStatus.CLOSED);

        courseService.update(course.getId(), new UpdateCourseRequest(null, null, null, null, null, null, null, newCloses));

        assertThat(registrationEndOf(shared)).isEqualTo(newCloses);
        assertThat(registrationEndOf(own)).isEqualTo(closes.plusDays(5));
        assertThat(registrationEndOf(closed)).isEqualTo(closes);
    }

    private LocalDateTime registrationEndOf(Long editionId) {
        return academicOfferingCycleRepository.findById(editionId).orElseThrow().getCoursePeriod().getRegistrationEnd();
    }

    @Test
    void fourthEnrolleeIsWaitlistedWhenCapacityIsThree() {
        Term term = persistTerm(LocalDateTime.now().plusMonths(1));
        Course course = persistCourseWithOpenEdition(term, 3, null);

        CourseEnrollment e1 = courseEnrollmentService.enroll(
                persistStudent("90000001").getId(), new CreateCourseEnrollmentRequest(course.getId(), null));
        CourseEnrollment e2 = courseEnrollmentService.enroll(
                persistStudent("90000002").getId(), new CreateCourseEnrollmentRequest(course.getId(), null));
        CourseEnrollment e3 = courseEnrollmentService.enroll(
                persistStudent("90000003").getId(), new CreateCourseEnrollmentRequest(course.getId(), null));
        CourseEnrollment e4 = courseEnrollmentService.enroll(
                persistStudent("90000004").getId(), new CreateCourseEnrollmentRequest(course.getId(), null));

        assertThat(e1.getStatus()).isEqualTo(EnrollmentStatus.ENROLLED);
        assertThat(e2.getStatus()).isEqualTo(EnrollmentStatus.ENROLLED);
        assertThat(e3.getStatus()).isEqualTo(EnrollmentStatus.ENROLLED);
        assertThat(e4.getStatus()).isEqualTo(EnrollmentStatus.WAITLISTED);
    }

    @Test
    void noCapConfiguredMeansNoLimit() {
        Term term = persistTerm(LocalDateTime.now().plusMonths(1));
        Course course = persistCourseWithOpenEdition(term, null, null);

        for (int i = 0; i < 5; i++) {
            CourseEnrollment enrollment = courseEnrollmentService.enroll(
                    persistStudent("9100000" + i).getId(), new CreateCourseEnrollmentRequest(course.getId(), null));
            assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.ENROLLED);
        }
    }

    @Test
    void withdrawalPromotesFirstInCourseWaitlist() {
        Term term = persistTerm(LocalDateTime.now().plusMonths(1));
        Course course = persistCourseWithOpenEdition(term, 1, null);

        CourseEnrollment primero = courseEnrollmentService.enroll(
                persistStudent("92000001").getId(), new CreateCourseEnrollmentRequest(course.getId(), null));
        CourseEnrollment segundo = courseEnrollmentService.enroll(
                persistStudent("92000002").getId(), new CreateCourseEnrollmentRequest(course.getId(), null));
        assertThat(primero.getStatus()).isEqualTo(EnrollmentStatus.ENROLLED);
        assertThat(segundo.getStatus()).isEqualTo(EnrollmentStatus.WAITLISTED);

        courseEnrollmentService.withdraw(primero.getId(), new com.red_escuela.backend.enrollment.service.EnrollmentWithdrawal(null, null, com.red_escuela.backend.enrollment.api.WithdrawalCause.VOLUNTARY));

        CourseEnrollment segundoRecargado = courseEnrollmentRepository.findById(segundo.getId()).orElseThrow();
        assertThat(segundoRecargado.getStatus()).isEqualTo(EnrollmentStatus.ENROLLED);
    }

    @Test
    void withdrawingWhileWaitlistedPromotesNoOne() {
        Term term = persistTerm(LocalDateTime.now().plusMonths(1));
        Course course = persistCourseWithOpenEdition(term, 1, null);

        CourseEnrollment primero = courseEnrollmentService.enroll(
                persistStudent("93000001").getId(), new CreateCourseEnrollmentRequest(course.getId(), null));
        CourseEnrollment segundo = courseEnrollmentService.enroll(
                persistStudent("93000002").getId(), new CreateCourseEnrollmentRequest(course.getId(), null));
        assertThat(segundo.getStatus()).isEqualTo(EnrollmentStatus.WAITLISTED);

        courseEnrollmentService.withdraw(segundo.getId(), new com.red_escuela.backend.enrollment.service.EnrollmentWithdrawal(null, null, com.red_escuela.backend.enrollment.api.WithdrawalCause.VOLUNTARY));

        CourseEnrollment primeroRecargado = courseEnrollmentRepository.findById(primero.getId()).orElseThrow();
        assertThat(primeroRecargado.getStatus()).isEqualTo(EnrollmentStatus.ENROLLED);
        CourseEnrollment segundoRecargado = courseEnrollmentRepository.findById(segundo.getId()).orElseThrow();
        assertThat(segundoRecargado.getStatus()).isEqualTo(EnrollmentStatus.WITHDRAWN);
    }

    @Test
    void jobCancelsExpiredWaitlistAndNotifiesStudent() {
        Term term = persistTerm(LocalDateTime.now().minusDays(10));
        Course course = persistCourseWithOpenEdition(term, 1, -5);

        CourseEnrollment primero = courseEnrollmentService.enroll(
                persistStudent("94000001").getId(), new CreateCourseEnrollmentRequest(course.getId(), null));
        CourseEnrollment segundo = courseEnrollmentService.enroll(
                persistStudent("94000002").getId(), new CreateCourseEnrollmentRequest(course.getId(), null));
        assertThat(segundo.getStatus()).isEqualTo(EnrollmentStatus.WAITLISTED);

        waitlistExpiryJob.expireWaitlists();

        CourseEnrollment segundoRecargado = courseEnrollmentRepository.findById(segundo.getId()).orElseThrow();
        assertThat(segundoRecargado.getStatus()).isEqualTo(EnrollmentStatus.WAITLIST_EXPIRED);
        CourseEnrollment primeroRecargado = courseEnrollmentRepository.findById(primero.getId()).orElseThrow();
        assertThat(primeroRecargado.getStatus()).isEqualTo(EnrollmentStatus.ENROLLED);

        AsyncNotifications.commitTestTransaction();
        AsyncNotifications.awaitAsserted(() -> {
            List<Notification> notificaciones = notificationRepository.findByRecipientIdOrderByCreatedAtDesc(
                    segundo.getStudent().getPerson().getId());
            assertThat(notificaciones).hasSize(1);
            assertThat(notificaciones.get(0).getType()).isEqualTo(NotificationType.COURSE_WAITLIST_EXPIRED);
        });
    }

    @Test
    void jobDoesNotTouchWaitlistsBeforeDeadline() {
        Term term = persistTerm(LocalDateTime.now().plusMonths(1));
        Course course = persistCourseWithOpenEdition(term, 1, 5);

        courseEnrollmentService.enroll(
                persistStudent("95000001").getId(), new CreateCourseEnrollmentRequest(course.getId(), null));
        CourseEnrollment segundo = courseEnrollmentService.enroll(
                persistStudent("95000002").getId(), new CreateCourseEnrollmentRequest(course.getId(), null));

        waitlistExpiryJob.expireWaitlists();

        CourseEnrollment segundoRecargado = courseEnrollmentRepository.findById(segundo.getId()).orElseThrow();
        assertThat(segundoRecargado.getStatus()).isEqualTo(EnrollmentStatus.WAITLISTED);
    }
}

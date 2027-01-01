package com.red_escuela.backend.enrollment.service;

import com.red_escuela.backend.academicstructure.api.PricedOfferingFinder;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import com.red_escuela.backend.shared.module.DebtBlockGuardPort;
import com.red_escuela.backend.shared.module.DebtBlockOverride;
import com.red_escuela.backend.academicstructure.api.CourseCatalogFinder;
import com.red_escuela.backend.academicstructure.api.SectionClosureGuard;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.exception.SectionClosureClosedException;
import com.red_escuela.backend.academicstructure.api.CourseModuleView;
import com.red_escuela.backend.academicstructure.api.CourseEditionView;
import com.red_escuela.backend.academicstructure.api.CourseSectionView;
import com.red_escuela.backend.academicstructure.api.SectionFinder;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.CourseSubject;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.enrollment.api.EnrollmentDebtGuardPort;
import com.red_escuela.backend.enrollment.api.EnrollmentWithdrawalBillingPort;
import com.red_escuela.backend.enrollment.api.WithdrawalCause;
import com.red_escuela.backend.enrollment.api.WithdrawnEnrollmentFacts;
import com.red_escuela.backend.enrollment.dto.CourseProgressResponse;
import com.red_escuela.backend.enrollment.dto.CreateCourseEnrollmentRequest;
import com.red_escuela.backend.enrollment.dto.WaitlistKind;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.CourseSubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.exception.AdmissionWindowClosedException;
import com.red_escuela.backend.enrollment.exception.AlreadyEnrolledInCourseException;
import com.red_escuela.backend.enrollment.exception.AmbiguousSectionException;
import com.red_escuela.backend.enrollment.exception.CannotWithdrawException;
import com.red_escuela.backend.enrollment.api.CourseEnrollmentNotFoundException;
import com.red_escuela.backend.enrollment.exception.IncompleteSectionSetupException;
import com.red_escuela.backend.enrollment.exception.AmbiguousCourseEditionException;
import com.red_escuela.backend.enrollment.exception.CourseEditionNotAvailableException;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.CourseSubjectSectionEnrollmentRepository;
import com.red_escuela.backend.identity.api.StudentEnrollmentEligibility;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.identity.api.StudentRoleGranter;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.shared.domain.Percentage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.api.Tag;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.Mockito.lenient;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourseEnrollmentRulesTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-03-02T13:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 3, 2, 13, 0);
    private static final Long COURSE_ID = 11L;
    private static final Long TERM_ID = 3L;
    private static final Long EDITION_ID = 41L;

    @Mock
    private CourseEnrollmentRepository courseEnrollmentRepository;
    @Mock
    private StudentFinder studentFinder;
    @Mock
    private StudentEnrollmentEligibility studentEnrollmentEligibility;
    @Mock
    private CourseCatalogFinder courseCatalogFinder;
    @Mock
    private SectionFinder sectionFinder;
    @Mock
    private CourseSubjectSectionEnrollmentRepository subEnrollmentRepository;
    @Mock
    private StudentRoleGranter studentRoleGranter;
    @Mock
    private EnrollmentDebtGuardPort enrollmentDebtGuard;
    @Mock
    private DebtBlockGuardPort debtBlockGuard;
    @Mock
    private EnrollmentWithdrawalDateResolver withdrawalDateResolver;
    @Mock
    private EnrollmentWithdrawalBillingPort withdrawalBillingPort;
    @Mock
    private WaitlistPromoter waitlistPromoter;
    @Mock
    private SectionClosureGuard sectionClosureGuard;

    private CourseEnrollmentService service;
    private Student student;
    private Course course;

    private static PricedOfferingFinder pricedOfferingFinder() {
        PricedOfferingFinder finder = mock(PricedOfferingFinder.class);
        lenient().when(finder.isCoursePriced(any())).thenReturn(true);
        return finder;
    }

    private final CourseAgreedPriceRecorder agreedPriceRecorder = mock(CourseAgreedPriceRecorder.class);

    @BeforeEach
    void setUp() {
        service = new CourseEnrollmentService(courseEnrollmentRepository, studentFinder, studentEnrollmentEligibility, courseCatalogFinder,
                sectionFinder, subEnrollmentRepository, studentRoleGranter, enrollmentDebtGuard, withdrawalDateResolver,
                withdrawalBillingPort, new CatalogAvailabilityGuard(pricedOfferingFinder()), sectionClosureGuard, CLOCK, waitlistPromoter, debtBlockGuard,
                mock(CourseWithdrawalRequestResolver.class), agreedPriceRecorder, mock(CourseSeatHolds.class));
        Person person = new Person();
        person.setId(70L);
        student = new Student();
        student.setId(7L);
        student.setPerson(person);
        course = new Course();
        course.setId(COURSE_ID);
    }

    private void givenStudentWithOpenWindow() {
        when(studentFinder.requireByIdForUpdate(7L)).thenReturn(student);
        givenApprovedEditions(openEdition(null));
    }

    private void givenApprovedEditions(CourseEditionView... editions) {
        when(courseCatalogFinder.findApprovedEditions(COURSE_ID, NOW)).thenReturn(List.of(editions));
    }

    private static CourseEditionView openEdition(Integer capacity) {
        return new CourseEditionView(EDITION_ID, COURSE_ID, capacity, true);
    }

    private static CourseSectionView sectionView(long id, long moduleId) {
        return new CourseSectionView(id, moduleId, COURSE_ID, TERM_ID, 30, "Comision " + id, EDITION_ID);
    }

    private CourseEnrollment courseEnrollment(Long id, EnrollmentStatus status) {
        CourseEnrollment enrollment = new CourseEnrollment();
        enrollment.setId(id);
        enrollment.setStudent(student);
        enrollment.setCourse(course);
        enrollment.setStatus(status);
        enrollment.setAcademicOfferingCycleId(EDITION_ID);
        enrollment.setEnrollmentDate(NOW.minusDays(10));
        return enrollment;
    }

    private CourseSubjectSectionEnrollment subEnrollment(Long id, Long sectionId, Long moduleId, EnrollmentStatus status) {
        CourseSubject module = new CourseSubject();
        module.setId(moduleId);
        CourseSubjectSection section = new CourseSubjectSection();
        section.setId(sectionId);
        section.setCourseSubject(module);
        CourseSubjectSectionEnrollment sub = new CourseSubjectSectionEnrollment();
        sub.setId(id);
        sub.setCourseSubjectSection(section);
        sub.setStatus(status);
        return sub;
    }

    private void givenWithdrawalDates() {
        when(withdrawalDateResolver.resolveEffectiveDate(any(), any())).thenReturn(LocalDate.of(2026, 3, 2));
        when(withdrawalDateResolver.registrationDate()).thenReturn(LocalDate.of(2026, 3, 2));
        when(withdrawalDateResolver.completionMomentOf(LocalDate.of(2026, 3, 2))).thenReturn(NOW);
    }

    private static EnrollmentWithdrawal voluntaryWithdrawal() {
        return new EnrollmentWithdrawal(null, 99L, WithdrawalCause.VOLUNTARY);
    }

    @Test
    void enrollStopsWhenTheStudentHasOutstandingDebt() {
        when(studentFinder.requireByIdForUpdate(7L)).thenReturn(student);
        doThrow(new IllegalStateException("debt")).when(enrollmentDebtGuard).verifyNoOutstandingDebt(7L);

        assertThatThrownBy(() -> service.enroll(7L, new CreateCourseEnrollmentRequest(COURSE_ID, null)))
                .isInstanceOf(IllegalStateException.class);
        verify(courseEnrollmentRepository, never()).save(any());
    }

    @Test
    void selfServiceEnrollmentStopsAtTheGeneralDebtBlockRule() {
        when(studentFinder.requireByIdForUpdate(7L)).thenReturn(student);
        doThrow(new IllegalStateException("blocked")).when(debtBlockGuard)
                .verifyAllowed(7L, DebtBlockContext.SUBJECT_ENROLLMENT, DebtBlockOverride.GENERAL);

        assertThatThrownBy(() -> service.enrollSelfService(7L, new CreateCourseEnrollmentRequest(COURSE_ID, null)))
                .hasMessage("blocked");
        verify(courseEnrollmentRepository, never()).saveAndFlush(any());
    }

    @Test
    void enrollFailsWhenNoApprovedEditionHasItsRegistrationOpen() {
        when(studentFinder.requireByIdForUpdate(7L)).thenReturn(student);
        givenApprovedEditions(new CourseEditionView(EDITION_ID, COURSE_ID, null, false));

        assertThatThrownBy(() -> service.enroll(7L, new CreateCourseEnrollmentRequest(COURSE_ID, null)))
                .isInstanceOf(AdmissionWindowClosedException.class);
        verify(courseEnrollmentRepository, never()).save(any());
    }

    @Test
    void enrollFailsWhenTheCourseHasNoApprovedEdition() {
        when(studentFinder.requireByIdForUpdate(7L)).thenReturn(student);
        givenApprovedEditions();

        assertThatThrownBy(() -> service.enroll(7L, new CreateCourseEnrollmentRequest(COURSE_ID, null)))
                .isInstanceOf(AdmissionWindowClosedException.class);
        verify(courseEnrollmentRepository, never()).saveAndFlush(any());
    }

    @Test
    void enrollFailsWhenSeveralEditionsAreOpenAndNoneWasChosen() {
        when(studentFinder.requireByIdForUpdate(7L)).thenReturn(student);
        givenApprovedEditions(openEdition(null), new CourseEditionView(42L, COURSE_ID, null, true));

        assertThatThrownBy(() -> service.enroll(7L, new CreateCourseEnrollmentRequest(COURSE_ID, null)))
                .isInstanceOf(AmbiguousCourseEditionException.class);
        verify(courseEnrollmentRepository, never()).saveAndFlush(any());
    }

    @Test
    void enrollFailsWhenTheRequestedEditionIsNotApprovedForTheCourse() {
        when(studentFinder.requireByIdForUpdate(7L)).thenReturn(student);
        givenApprovedEditions(openEdition(null));

        assertThatThrownBy(() -> service.enroll(7L, new CreateCourseEnrollmentRequest(COURSE_ID, null, 42L)))
                .isInstanceOf(CourseEditionNotAvailableException.class);
        verify(courseEnrollmentRepository, never()).saveAndFlush(any());
    }

    @Test
    void enrollFailsWhenTheRequestedEditionHasItsRegistrationClosed() {
        when(studentFinder.requireByIdForUpdate(7L)).thenReturn(student);
        givenApprovedEditions(openEdition(null), new CourseEditionView(42L, COURSE_ID, null, false));

        assertThatThrownBy(() -> service.enroll(7L, new CreateCourseEnrollmentRequest(COURSE_ID, null, 42L)))
                .isInstanceOf(AdmissionWindowClosedException.class);
        verify(courseEnrollmentRepository, never()).saveAndFlush(any());
    }

    @Test
    void enrollFailsWhenTheStudentAlreadyHasAnActiveEnrollmentInTheCourse() {
        givenStudentWithOpenWindow();
        when(courseEnrollmentRepository.findByStudentIdAndCourseIdAndStatusIn(7L, COURSE_ID,
                List.of(EnrollmentStatus.ENROLLED, EnrollmentStatus.IN_PROGRESS, EnrollmentStatus.WAITLISTED)))
                .thenReturn(List.of(courseEnrollment(1L, EnrollmentStatus.WAITLISTED)));

        assertThatThrownBy(() -> service.enroll(7L, new CreateCourseEnrollmentRequest(COURSE_ID, null)))
                .isInstanceOf(AlreadyEnrolledInCourseException.class);
        verify(courseEnrollmentRepository, never()).save(any());
    }

    @Test
    void enrollFailsWhenAModuleHasNoSectionForTheTerm() {
        givenStudentWithOpenWindow();
        when(courseEnrollmentRepository.findByStudentIdAndCourseIdAndStatusIn(any(), any(), any())).thenReturn(List.of());
        when(courseCatalogFinder.findActiveModules(COURSE_ID)).thenReturn(List.of(new CourseModuleView(21L, "Modulo 1")));
        when(courseCatalogFinder.findSectionsOpenForEnrollmentOfModule(21L)).thenReturn(List.of(
                new CourseSectionView(31L, 21L, COURSE_ID, TERM_ID, 30, "Otra comision", 99L)));

        assertThatThrownBy(() -> service.enroll(7L, new CreateCourseEnrollmentRequest(COURSE_ID, null)))
                .isInstanceOf(IncompleteSectionSetupException.class);
        verify(courseEnrollmentRepository, never()).save(any());
    }

    @Test
    void enrollFailsWhenTheResolvedSectionHasItsClosureClosed() {
        givenStudentWithOpenWindow();
        when(courseEnrollmentRepository.findByStudentIdAndCourseIdAndStatusIn(any(), any(), any())).thenReturn(List.of());
        when(courseCatalogFinder.findActiveModules(COURSE_ID)).thenReturn(List.of(new CourseModuleView(21L, "Modulo 1")));
        when(courseCatalogFinder.findSectionsOpenForEnrollmentOfModule(21L)).thenReturn(List.of(sectionView(31L, 21L)));
        doThrow(new SectionClosureClosedException(31L)).when(sectionClosureGuard).requireNotClosed(SectionKind.COURSE, 31L);

        assertThatThrownBy(() -> service.enroll(7L, new CreateCourseEnrollmentRequest(COURSE_ID, null)))
                .isInstanceOf(SectionClosureClosedException.class);
        verify(courseEnrollmentRepository, never()).saveAndFlush(any());
    }

    @Test
    void enrollFailsWhenAModuleHasSeveralSectionsAndNoneWasChosen() {
        givenStudentWithOpenWindow();
        when(courseEnrollmentRepository.findByStudentIdAndCourseIdAndStatusIn(any(), any(), any())).thenReturn(List.of());
        when(courseCatalogFinder.findActiveModules(COURSE_ID)).thenReturn(List.of(new CourseModuleView(21L, "Modulo 1")));
        when(courseCatalogFinder.findSectionsOpenForEnrollmentOfModule(21L)).thenReturn(List.of(sectionView(31L, 21L), sectionView(32L, 21L)));

        assertThatThrownBy(() -> service.enroll(7L, new CreateCourseEnrollmentRequest(COURSE_ID, null)))
                .isInstanceOf(AmbiguousSectionException.class);
        assertThatThrownBy(() -> service.enroll(7L, new CreateCourseEnrollmentRequest(COURSE_ID, Map.of())))
                .isInstanceOf(AmbiguousSectionException.class);
    }

    @Test
    void enrollFailsWhenTheChosenSectionDoesNotBelongToTheModule() {
        givenStudentWithOpenWindow();
        when(courseEnrollmentRepository.findByStudentIdAndCourseIdAndStatusIn(any(), any(), any())).thenReturn(List.of());
        when(courseCatalogFinder.findActiveModules(COURSE_ID)).thenReturn(List.of(new CourseModuleView(21L, "Modulo 1")));
        when(courseCatalogFinder.findSectionsOpenForEnrollmentOfModule(21L)).thenReturn(List.of(sectionView(31L, 21L), sectionView(32L, 21L)));

        assertThatThrownBy(() -> service.enroll(7L, new CreateCourseEnrollmentRequest(COURSE_ID, Map.of(21L, 999L))))
                .isInstanceOf(AmbiguousSectionException.class);
        verify(courseEnrollmentRepository, never()).save(any());
    }

    @Test
    void enrollPlacesTheStudentOnTheWaitlistWhenTheCourseHasNoSeatsLeft() {
        givenStudentWithOpenWindow();
        when(courseEnrollmentRepository.findByStudentIdAndCourseIdAndStatusIn(any(), any(), any())).thenReturn(List.of());
        when(courseCatalogFinder.findActiveModules(COURSE_ID)).thenReturn(List.of());
        when(courseCatalogFinder.findCourseEntity(COURSE_ID)).thenReturn(course);
        when(courseEnrollmentRepository.countTakenSeats(EDITION_ID, List.of(EnrollmentStatus.ENROLLED, EnrollmentStatus.IN_PROGRESS)))
                .thenReturn(30L);
        givenApprovedEditions(openEdition(30));
        when(courseEnrollmentRepository.saveAndFlush(any(CourseEnrollment.class))).thenAnswer(inv -> inv.getArgument(0));

        CourseEnrollment saved = service.enroll(7L, new CreateCourseEnrollmentRequest(COURSE_ID, null));

        assertThat(saved.getStatus()).isEqualTo(EnrollmentStatus.WAITLISTED);
        assertThat(saved.getEnrollmentDate()).isEqualTo(NOW);
        assertThat(saved.getAgreedPriceVersionId()).isNull();
        verify(courseCatalogFinder).lockEdition(EDITION_ID);
    }

    @Test
    @Tag("D-584")
    void anEnrollmentThatTakesASeatAgreesThePriceInForce() {
        givenStudentWithOpenWindow();
        when(courseEnrollmentRepository.findByStudentIdAndCourseIdAndStatusIn(any(), any(), any())).thenReturn(List.of());
        when(courseCatalogFinder.findActiveModules(COURSE_ID)).thenReturn(List.of());
        when(courseCatalogFinder.findCourseEntity(COURSE_ID)).thenReturn(course);
        when(courseEnrollmentRepository.saveAndFlush(any(CourseEnrollment.class))).thenAnswer(inv -> inv.getArgument(0));
        when(agreedPriceRecorder.findPriceVersionIdAgreedNow(COURSE_ID, EDITION_ID)).thenReturn(44L);

        CourseEnrollment saved = service.enroll(7L, new CreateCourseEnrollmentRequest(COURSE_ID, null));

        assertThat(saved.getAgreedPriceVersionId()).isEqualTo(44L);
    }

    private void givenEnrollableCourseWhoseInsertViolates(String constraintName) {
        givenStudentWithOpenWindow();
        when(courseEnrollmentRepository.findByStudentIdAndCourseIdAndStatusIn(any(), any(), any())).thenReturn(List.of());
        when(courseCatalogFinder.findActiveModules(COURSE_ID)).thenReturn(List.of());
        when(courseCatalogFinder.findCourseEntity(COURSE_ID)).thenReturn(course);
        when(courseEnrollmentRepository.saveAndFlush(any(CourseEnrollment.class))).thenThrow(new org.springframework.dao.DataIntegrityViolationException(
                "duplicate", new org.hibernate.exception.ConstraintViolationException("duplicate", new java.sql.SQLException("duplicate"),
                        "insert", constraintName)));
    }

    @Test
    void duplicateActiveCourseEnrollmentIndexViolationIsTranslatedToTheDomainError() {
        givenEnrollableCourseWhoseInsertViolates("uk_course_enrollment_student_course_active");

        assertThatThrownBy(() -> service.enroll(7L, new CreateCourseEnrollmentRequest(COURSE_ID, null)))
                .isInstanceOf(AlreadyEnrolledInCourseException.class);
    }

    @Test
    void violationOfAnotherConstraintIsNotTranslatedToTheDomainError() {
        givenEnrollableCourseWhoseInsertViolates("fk_course_enrollment_student");

        assertThatThrownBy(() -> service.enroll(7L, new CreateCourseEnrollmentRequest(COURSE_ID, null)))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }

    @Test
    void enrollSelfServiceGrantsTheStudentRoleToTheEnrolledPerson() {
        givenStudentWithOpenWindow();
        when(courseEnrollmentRepository.findByStudentIdAndCourseIdAndStatusIn(any(), any(), any())).thenReturn(List.of());
        when(courseCatalogFinder.findActiveModules(COURSE_ID)).thenReturn(List.of());
        when(courseCatalogFinder.findCourseEntity(COURSE_ID)).thenReturn(course);
        when(courseEnrollmentRepository.saveAndFlush(any(CourseEnrollment.class))).thenAnswer(inv -> inv.getArgument(0));

        CourseEnrollment saved = service.enrollSelfService(7L, new CreateCourseEnrollmentRequest(COURSE_ID, null));

        assertThat(saved.getStatus()).isEqualTo(EnrollmentStatus.ENROLLED);
        verify(studentRoleGranter).grantStudentRoleIfMissing(student.getPerson());
    }

    @ParameterizedTest
    @EnumSource(value = EnrollmentStatus.class, names = {"IN_PROGRESS", "REGULAR", "APPROVED", "FAILED", "WITHDRAWN", "WAITLIST_EXPIRED"})
    void withdrawRejectsCourseEnrollmentsThatAreNeitherEnrolledNorWaitlisted(EnrollmentStatus status) {
        CourseEnrollment enrollment = courseEnrollment(1L, status);
        when(courseEnrollmentRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(enrollment));

        assertThatThrownBy(() -> service.withdraw(1L, voluntaryWithdrawal())).isInstanceOf(CannotWithdrawException.class);
        assertThat(enrollment.getStatus()).isEqualTo(status);
        verify(courseEnrollmentRepository, never()).save(any());
        verify(withdrawalBillingPort, never()).registerWithdrawalForBilling(any());
    }

    @Test
    void withdrawOfEnrolledStudentReportsBillingCancelsModulesAndPromotesWaitlists() {
        CourseEnrollment enrollment = courseEnrollment(1L, EnrollmentStatus.ENROLLED);
        CourseSubjectSectionEnrollment activeModule = subEnrollment(100L, 31L, 21L, EnrollmentStatus.ENROLLED);
        CourseSubjectSectionEnrollment waitlistedModule = subEnrollment(101L, 32L, 22L, EnrollmentStatus.WAITLISTED);
        CourseSubjectSectionEnrollment approvedModule = subEnrollment(102L, 33L, 23L, EnrollmentStatus.APPROVED);
        when(courseEnrollmentRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(enrollment));
        givenWithdrawalDates();
        when(subEnrollmentRepository.findByCourseEnrollmentId(1L)).thenReturn(List.of(activeModule, waitlistedModule, approvedModule));

        service.withdraw(1L, voluntaryWithdrawal());

        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.WITHDRAWN);
        assertThat(activeModule.getStatus()).isEqualTo(EnrollmentStatus.WITHDRAWN);
        assertThat(activeModule.getDroppedAt()).isEqualTo(NOW);
        assertThat(waitlistedModule.getStatus()).isEqualTo(EnrollmentStatus.WITHDRAWN);
        assertThat(approvedModule.getStatus()).isEqualTo(EnrollmentStatus.APPROVED);
        assertThat(approvedModule.getDroppedAt()).isNull();
        verify(waitlistPromoter).promoteNext(WaitlistKind.COURSE_SECTION, 31L);
        verify(waitlistPromoter).promoteNext(WaitlistKind.COURSE, EDITION_ID);
        ArgumentCaptor<WithdrawnEnrollmentFacts> facts = ArgumentCaptor.forClass(WithdrawnEnrollmentFacts.class);
        verify(withdrawalBillingPort).registerWithdrawalForBilling(facts.capture());
        assertThat(facts.getValue().courseEnrollmentId()).isEqualTo(1L);
        assertThat(facts.getValue().studentId()).isEqualTo(7L);
        assertThat(facts.getValue().cause()).isEqualTo(WithdrawalCause.VOLUNTARY);
        verify(sectionFinder).lockCourseSection(31L);
        verify(sectionFinder, never()).lockCourseSection(32L);
        verify(courseCatalogFinder).lockEdition(EDITION_ID);
    }

    @Test
    @Tag("D-457")
    void withdrawFinishesCancellingModulesAndPromotingWaitlistsBeforeBillingTakesTheAccountLock() {
        CourseEnrollment enrollment = courseEnrollment(1L, EnrollmentStatus.ENROLLED);
        CourseSubjectSectionEnrollment activeModule = subEnrollment(100L, 31L, 21L, EnrollmentStatus.ENROLLED);
        when(courseEnrollmentRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(enrollment));
        givenWithdrawalDates();
        when(subEnrollmentRepository.findByCourseEnrollmentId(1L)).thenReturn(List.of(activeModule));

        service.withdraw(1L, voluntaryWithdrawal());

        InOrder order = inOrder(courseEnrollmentRepository, courseCatalogFinder, sectionFinder, subEnrollmentRepository, waitlistPromoter, withdrawalBillingPort);
        order.verify(courseEnrollmentRepository).findByIdForUpdate(1L);
        order.verify(courseCatalogFinder).lockEdition(EDITION_ID);
        order.verify(sectionFinder).lockCourseSection(31L);
        order.verify(subEnrollmentRepository).save(activeModule);
        order.verify(waitlistPromoter).promoteNext(WaitlistKind.COURSE, EDITION_ID);
        order.verify(withdrawalBillingPort).registerWithdrawalForBilling(any());
    }

    @Test
    void withdrawLocksTheEnrollmentBeforeTheCourseAndBeforeNotifyingBilling() {
        CourseEnrollment enrollment = courseEnrollment(1L, EnrollmentStatus.ENROLLED);
        when(courseEnrollmentRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(enrollment));
        givenWithdrawalDates();

        service.withdraw(1L, voluntaryWithdrawal());

        InOrder order = inOrder(courseEnrollmentRepository, courseCatalogFinder, withdrawalBillingPort);
        order.verify(courseEnrollmentRepository).findByIdForUpdate(1L);
        order.verify(courseCatalogFinder).lockEdition(EDITION_ID);
        order.verify(withdrawalBillingPort).registerWithdrawalForBilling(any());
    }

    @Test
    void withdrawLocksTheCourseFirstAndThenTheSectionsInAscendingIdOrder() {
        CourseEnrollment enrollment = courseEnrollment(1L, EnrollmentStatus.ENROLLED);
        CourseSubjectSectionEnrollment higherSection = subEnrollment(100L, 33L, 23L, EnrollmentStatus.ENROLLED);
        CourseSubjectSectionEnrollment lowerSection = subEnrollment(101L, 31L, 21L, EnrollmentStatus.IN_PROGRESS);
        CourseSubjectSectionEnrollment middleSection = subEnrollment(102L, 32L, 22L, EnrollmentStatus.ENROLLED);
        when(courseEnrollmentRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(enrollment));
        givenWithdrawalDates();
        when(subEnrollmentRepository.findByCourseEnrollmentId(1L)).thenReturn(List.of(higherSection, lowerSection, middleSection));

        service.withdraw(1L, voluntaryWithdrawal());

        InOrder order = inOrder(courseCatalogFinder, sectionFinder);
        order.verify(courseCatalogFinder).lockEdition(EDITION_ID);
        order.verify(sectionFinder).lockCourseSection(31L);
        order.verify(sectionFinder).lockCourseSection(32L);
        order.verify(sectionFinder).lockCourseSection(33L);
        verify(courseCatalogFinder, org.mockito.Mockito.times(1)).lockEdition(any());
        verify(sectionFinder, org.mockito.Mockito.times(3)).lockCourseSection(any());
    }

    @Test
    void withdrawOfWaitlistedStudentDoesNotFreeASeatForTheCourseWaitlist() {
        CourseEnrollment enrollment = courseEnrollment(1L, EnrollmentStatus.WAITLISTED);
        when(courseEnrollmentRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(enrollment));
        givenWithdrawalDates();
        when(subEnrollmentRepository.findByCourseEnrollmentId(1L)).thenReturn(List.of());

        service.withdraw(1L, voluntaryWithdrawal());

        assertThat(enrollment.getStatus()).isEqualTo(EnrollmentStatus.WITHDRAWN);
        verify(courseCatalogFinder, never()).lockEdition(any());
        verify(courseEnrollmentRepository, never()).findFirstByCourseIdAndStatusOrderByEnrollmentDateAsc(any(), any());
    }

    @Test
    void reEnrollingInAPreviouslyWithdrawnSectionTakesTheCurrentDate() {
        givenStudentWithOpenWindow();
        when(courseEnrollmentRepository.findByStudentIdAndCourseIdAndStatusIn(any(), any(), any())).thenReturn(List.of());
        when(courseCatalogFinder.findActiveModules(COURSE_ID)).thenReturn(List.of(new CourseModuleView(21L, "Modulo 1")));
        when(courseCatalogFinder.findSectionsOpenForEnrollmentOfModule(21L)).thenReturn(List.of(sectionView(31L, 21L)));
        when(courseCatalogFinder.findCourseEntity(COURSE_ID)).thenReturn(course);
        when(courseEnrollmentRepository.saveAndFlush(any(CourseEnrollment.class))).thenAnswer(inv -> inv.getArgument(0));
        CourseSubjectSectionEnrollment previous = subEnrollment(100L, 31L, 21L, EnrollmentStatus.WITHDRAWN);
        previous.setEnrolledAt(NOW.minusYears(1));
        when(subEnrollmentRepository.findByStudentIdAndCourseSubjectSectionId(7L, 31L)).thenReturn(Optional.of(previous));

        service.enroll(7L, new CreateCourseEnrollmentRequest(COURSE_ID, null));

        assertThat(previous.getEnrolledAt()).isEqualTo(NOW);
    }

    @Test
    void getAndProgressFailForUnknownEnrollment() {
        when(courseEnrollmentRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(1L)).isInstanceOf(CourseEnrollmentNotFoundException.class);
        assertThatThrownBy(() -> service.calculateProgress(1L)).isInstanceOf(CourseEnrollmentNotFoundException.class);
    }

    @Test
    void listByStudentReturnsTheCourseEnrollmentsOfThatStudent() {
        List<CourseEnrollment> expected = List.of(courseEnrollment(1L, EnrollmentStatus.ENROLLED));
        when(courseEnrollmentRepository.findByStudentId(7L)).thenReturn(expected);

        assertThat(service.listByStudent(7L)).isEqualTo(expected);
    }

    @Test
    void progressListsOnlyTheModulesWithoutAnApprovedEnrollment() {
        CourseEnrollment enrollment = courseEnrollment(1L, EnrollmentStatus.IN_PROGRESS);
        when(courseEnrollmentRepository.findById(1L)).thenReturn(Optional.of(enrollment));
        when(courseCatalogFinder.findActiveModules(COURSE_ID))
                .thenReturn(List.of(new CourseModuleView(21L, "Modulo 1"), new CourseModuleView(22L, "Modulo 2"), new CourseModuleView(23L, "Modulo 3")));
        when(subEnrollmentRepository.findByCourseEnrollmentId(1L)).thenReturn(List.of(
                subEnrollment(100L, 31L, 21L, EnrollmentStatus.APPROVED),
                subEnrollment(101L, 32L, 22L, EnrollmentStatus.FAILED)));

        CourseProgressResponse progress = service.calculateProgress(1L);

        assertThat(progress.modulosPendientes()).containsExactly("Modulo 2", "Modulo 3");
        assertThat(progress.elegibleParaCompletar()).isFalse();
    }

    @Test
    void progressIsCompleteWhenEveryActiveModuleIsApproved() {
        CourseEnrollment enrollment = courseEnrollment(1L, EnrollmentStatus.IN_PROGRESS);
        when(courseEnrollmentRepository.findById(1L)).thenReturn(Optional.of(enrollment));
        when(courseCatalogFinder.findActiveModules(COURSE_ID)).thenReturn(List.of(new CourseModuleView(21L, "Modulo 1")));
        when(subEnrollmentRepository.findByCourseEnrollmentId(1L))
                .thenReturn(List.of(subEnrollment(100L, 31L, 21L, EnrollmentStatus.APPROVED)));

        assertThat(service.calculateProgress(1L).elegibleParaCompletar()).isTrue();
    }

    @Test
    void approvedModulesPercentageCountsOnlyApprovedActiveModules() {
        CourseEnrollment enrollment = courseEnrollment(1L, EnrollmentStatus.IN_PROGRESS);
        when(courseCatalogFinder.findActiveModules(COURSE_ID))
                .thenReturn(List.of(new CourseModuleView(21L, "Modulo 1"), new CourseModuleView(22L, "Modulo 2")));
        when(subEnrollmentRepository.findByCourseEnrollmentId(1L)).thenReturn(List.of(
                subEnrollment(100L, 31L, 21L, EnrollmentStatus.APPROVED),
                subEnrollment(101L, 32L, 22L, EnrollmentStatus.IN_PROGRESS),
                subEnrollment(102L, 34L, 99L, EnrollmentStatus.APPROVED)));

        assertThat(service.calculateApprovedModulesPercentage(enrollment)).isEqualTo(Percentage.ratio(1, 2));
    }

    @Test
    void approvedModulesPercentageIsEmptyWhenTheCourseHasNoActiveModules() {
        CourseEnrollment enrollment = courseEnrollment(1L, EnrollmentStatus.IN_PROGRESS);
        when(courseCatalogFinder.findActiveModules(COURSE_ID)).thenReturn(List.of());
        when(subEnrollmentRepository.findByCourseEnrollmentId(1L)).thenReturn(List.of());

        assertThat(service.calculateApprovedModulesPercentage(enrollment)).isEmpty();
    }
}

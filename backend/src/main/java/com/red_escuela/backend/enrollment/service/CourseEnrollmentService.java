package com.red_escuela.backend.enrollment.service;
import java.time.Clock;
import com.red_escuela.backend.academicstructure.api.CourseCatalogFinder;
import com.red_escuela.backend.academicstructure.api.CourseModuleView;
import com.red_escuela.backend.academicstructure.api.CourseRegistrationView;
import com.red_escuela.backend.academicstructure.api.CourseSectionView;
import com.red_escuela.backend.academicstructure.api.SectionClosureGuard;
import com.red_escuela.backend.academicstructure.api.SectionFinder;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.api.StudentEnrollmentEligibility;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.identity.api.StudentRoleGranter;

import com.red_escuela.backend.enrollment.dto.CourseProgressResponse;
import com.red_escuela.backend.shared.domain.Percentage;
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
import com.red_escuela.backend.enrollment.api.InvalidWindowConfigurationException;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.CourseSubjectSectionEnrollmentRepository;
import org.springframework.stereotype.Service;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import com.red_escuela.backend.enrollment.api.WithdrawalCause;
import com.red_escuela.backend.enrollment.api.EnrollmentWithdrawalBillingPort;
import com.red_escuela.backend.enrollment.api.WithdrawnEnrollmentFacts;
import com.red_escuela.backend.enrollment.api.EnrollmentDebtGuardPort;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import com.red_escuela.backend.shared.module.DebtBlockGuardPort;
import com.red_escuela.backend.shared.module.DebtBlockOverride;

@Service
public class CourseEnrollmentService {
    private static final String ACTIVE_COURSE_ENROLLMENT_INDEX = "uk_course_enrollment_student_course_active";

    private final CourseEnrollmentRepository courseEnrollmentRepository;
    private final StudentFinder studentFinder;
    private final StudentEnrollmentEligibility studentEnrollmentEligibility;
    private final CourseCatalogFinder courseCatalogFinder;
    private final SectionFinder sectionFinder;
    private final WaitlistPromoter waitlistPromoter;
    private final CourseSubjectSectionEnrollmentRepository courseSubjectSectionEnrollmentRepository;
    private final StudentRoleGranter studentRoleGranter;
    private final EnrollmentDebtGuardPort enrollmentDebtGuard;
    private final DebtBlockGuardPort debtBlockGuard;
    private final EnrollmentWithdrawalDateResolver withdrawalDateResolver;
    private final EnrollmentWithdrawalBillingPort withdrawalBillingPort;
    private final CatalogAvailabilityGuard catalogAvailabilityGuard;
    private final SectionClosureGuard sectionClosureGuard;
    private final Clock clock;
    private final CourseWithdrawalRequestResolver withdrawalRequestResolver;

    public CourseEnrollmentService(CourseEnrollmentRepository courseEnrollmentRepository,
            StudentFinder studentFinder,
            StudentEnrollmentEligibility studentEnrollmentEligibility,
            CourseCatalogFinder courseCatalogFinder,
            SectionFinder sectionFinder,
            CourseSubjectSectionEnrollmentRepository courseSubjectSectionEnrollmentRepository,
            StudentRoleGranter studentRoleGranter, EnrollmentDebtGuardPort enrollmentDebtGuard,
            EnrollmentWithdrawalDateResolver withdrawalDateResolver,
            EnrollmentWithdrawalBillingPort withdrawalBillingPort,
            CatalogAvailabilityGuard catalogAvailabilityGuard,
            SectionClosureGuard sectionClosureGuard,
            Clock clock,
            WaitlistPromoter waitlistPromoter,
            DebtBlockGuardPort debtBlockGuard,
            CourseWithdrawalRequestResolver withdrawalRequestResolver) {
        this.courseEnrollmentRepository = courseEnrollmentRepository;
        this.waitlistPromoter = waitlistPromoter;
        this.studentFinder = studentFinder;
        this.studentEnrollmentEligibility = studentEnrollmentEligibility;
        this.courseCatalogFinder = courseCatalogFinder;
        this.sectionFinder = sectionFinder;
        this.courseSubjectSectionEnrollmentRepository = courseSubjectSectionEnrollmentRepository;
        this.studentRoleGranter = studentRoleGranter;
        this.enrollmentDebtGuard = enrollmentDebtGuard;
        this.withdrawalDateResolver = withdrawalDateResolver;
        this.withdrawalBillingPort = withdrawalBillingPort;
        this.catalogAvailabilityGuard = catalogAvailabilityGuard;
        this.sectionClosureGuard = sectionClosureGuard;
        this.clock = clock;
        this.debtBlockGuard = debtBlockGuard;
        this.withdrawalRequestResolver = withdrawalRequestResolver;
    }

    @Transactional
    public CourseEnrollment enrollSelfService(Long studentId, CreateCourseEnrollmentRequest request) {
        CourseEnrollment enrollment = enroll(studentId, request);
        studentRoleGranter.grantStudentRoleIfMissing(enrollment.getStudent().getPerson());
        return enrollment;
    }

    @Transactional
    public CourseEnrollment enroll(Long studentId, CreateCourseEnrollmentRequest request) {
        Student student = studentFinder.requireByIdForUpdate(studentId);
        enrollmentDebtGuard.verifyNoOutstandingDebt(studentId);
        debtBlockGuard.verifyAllowed(studentId, DebtBlockContext.SUBJECT_ENROLLMENT, DebtBlockOverride.GENERAL);
        CourseRegistrationView registration = validateCanEnroll(student, request.courseId());
        LocalDateTime now = LocalDateTime.now(clock);

        List<CourseSectionView> resueltas = new ArrayList<>();
        for (CourseModuleView module : courseCatalogFinder.findActiveModules(registration.courseId())) {
            CourseSectionView section = resolveSection(module.id(), registration.termId(), request);
            sectionClosureGuard.requireNotClosed(SectionKind.COURSE, section.id());
            resueltas.add(section);
        }
        lockCourseThenSectionsAscending(registration.courseId(), resueltas.stream().map(CourseSectionView::id).toList());

        CourseEnrollment enrollment = new CourseEnrollment();
        enrollment.setStudent(student);
        enrollment.setCourse(courseCatalogFinder.findCourseEntity(registration.courseId()));
        enrollment.setStatus(calculateStatusByCourseCapacity(registration.courseId()));
        enrollment.setEnrollmentDate(now);
        enrollment.setAcademicOfferingCycleId(
                courseCatalogFinder.findSingleApprovedEditionId(registration.courseId()).orElse(null));
        CourseEnrollment savedEnrollment;
        try {
            savedEnrollment = courseEnrollmentRepository.saveAndFlush(enrollment);
        } catch (DataIntegrityViolationException violation) {
            if (!violatesActiveCourseEnrollmentIndex(violation)) {
                throw violation;
            }
            throw new AlreadyEnrolledInCourseException(student.getId(), registration.courseId());
        }

        for (CourseSectionView elegida : resueltas) {
            courseSubjectSectionEnrollmentRepository.save(
                    createOrReactivateSubEnrollment(student, savedEnrollment, elegida, now));
        }

        return savedEnrollment;
    }

    private static boolean violatesActiveCourseEnrollmentIndex(DataIntegrityViolationException violation) {
        return violation.getCause() instanceof ConstraintViolationException constraint
                && ACTIVE_COURSE_ENROLLMENT_INDEX.equals(constraint.getConstraintName());
    }

    CourseRegistrationView validateCanRequestAsStudent(Student student, Long courseId) {
        catalogAvailabilityGuard.requireCourseListed(courseCatalogFinder.findCourseEntity(courseId));
        return validateCanEnroll(student, courseId);
    }

    CourseRegistrationView validateCanEnroll(Student student, Long courseId) {
        studentEnrollmentEligibility.requireConfirmedAndActive(student);

        CourseRegistrationView registration = courseCatalogFinder.findRegistration(courseId, LocalDateTime.now(clock));
        if (registration.windowInverted()) {
            throw new InvalidWindowConfigurationException(
                    "El curso " + courseId + " tiene la ventana de inscripción mal configurada "
                            + "(registrationStart posterior a registrationEnd)");
        }
        if (!registration.open()) {
            throw new AdmissionWindowClosedException(
                    "Fuera de la ventana de inscripción del curso " + courseId);
        }

        List<CourseEnrollment> activas = courseEnrollmentRepository.findByStudentIdAndCourseIdAndStatusIn(
                student.getId(), courseId,
                EnrollmentStatus.attendingOrWaitlisted());
        if (!activas.isEmpty()) {
            throw new AlreadyEnrolledInCourseException(student.getId(), courseId);
        }
        return registration;
    }

    private CourseSectionView resolveSection(Long courseSubjectId, Long termId, CreateCourseEnrollmentRequest request) {
        List<CourseSectionView> secciones = courseCatalogFinder.findSectionsOpenForEnrollmentOfModule(courseSubjectId)
                .stream()
                .filter(section -> section.termId().equals(termId))
                .toList();

        if (secciones.isEmpty()) {
            throw new IncompleteSectionSetupException(courseSubjectId);
        }
        if (secciones.size() == 1) {
            return secciones.get(0);
        }

        Long elegidaId = request.sectionOverrides() == null ? null : request.sectionOverrides().get(courseSubjectId);
        if (elegidaId == null) {
            throw new AmbiguousSectionException(courseSubjectId);
        }
        return secciones.stream()
                .filter(section -> section.id().equals(elegidaId))
                .findFirst()
                .orElseThrow(() -> new AmbiguousSectionException(courseSubjectId));
    }

    private CourseSubjectSectionEnrollment createOrReactivateSubEnrollment(
            Student student, CourseEnrollment enrollment, CourseSectionView elegida, LocalDateTime now) {
        Optional<CourseSubjectSectionEnrollment> existente = courseSubjectSectionEnrollmentRepository
                .findByStudentIdAndCourseSubjectSectionId(student.getId(), elegida.id());
        if (existente.isPresent() && existente.get().getStatus() == EnrollmentStatus.WITHDRAWN) {
            CourseSubjectSectionEnrollment reactivada = existente.get();
            reactivada.setCourseEnrollment(enrollment);
            reactivada.setStatus(calculateStatusByCapacity(elegida));
            reactivada.setDroppedAt(null);
            reactivada.setEnrolledAt(now);
            return reactivada;
        }

        CourseSubjectSectionEnrollment nueva = new CourseSubjectSectionEnrollment();
        nueva.setStudent(student);
        nueva.setCourseEnrollment(enrollment);
        nueva.setCourseSubjectSection(sectionFinder.findCourseSectionEntity(elegida.id()));
        nueva.setStatus(calculateStatusByCapacity(elegida));
        nueva.setEnrolledAt(now);
        nueva.setAttemptNumber(1);
        return nueva;
    }

    private void lockCourseThenSectionsAscending(Long courseId, Collection<Long> sectionIds) {
        courseCatalogFinder.lockCourse(courseId);
        lockSectionsAscending(sectionIds);
    }

    private void lockSectionsAscending(Collection<Long> sectionIds) {
        sectionIds.stream().distinct().sorted().forEach(sectionFinder::lockCourseSection);
    }

    private EnrollmentStatus calculateStatusByCourseCapacity(Long courseId) {
        return courseCatalogFinder.hasCapacityFor(courseId, countOccupiedSeats(courseId))
                ? EnrollmentStatus.ENROLLED : EnrollmentStatus.WAITLISTED;
    }

    public long countOccupiedSeats(Long courseId) {
        return courseEnrollmentRepository.countByCourseIdAndStatusIn(
                courseId, EnrollmentStatus.attending());
    }

    private EnrollmentStatus calculateStatusByCapacity(CourseSectionView section) {
        int ocupadas = courseSubjectSectionEnrollmentRepository
                .findByCourseSubjectSectionIdAndStatusIn(section.id(),
                        EnrollmentStatus.occupyingSeat())
                .size();
        return section.capacity() == null || ocupadas < section.capacity()
                ? EnrollmentStatus.ENROLLED : EnrollmentStatus.WAITLISTED;
    }

    @Transactional
    public void withdrawForNonpayment(Long id, LocalDate effectiveDate) {
        withdraw(id, EnrollmentWithdrawal.forNonpaymentEffectiveOn(effectiveDate));
    }

    @Transactional
    public void withdraw(Long id, EnrollmentWithdrawal withdrawal) {
        CourseEnrollment enrollment = courseEnrollmentRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new CourseEnrollmentNotFoundException(id));
        if (enrollment.getStatus() != EnrollmentStatus.ENROLLED && enrollment.getStatus() != EnrollmentStatus.WAITLISTED) {
            throw new CannotWithdrawException("La matriculación " + id + " no está ENROLLED/WAITLISTED, no se puede dar de baja");
        }
        boolean liberaCupoDelCurso = enrollment.getStatus() == EnrollmentStatus.ENROLLED;
        boolean promotesWaitlist = withdrawal.cause() != WithdrawalCause.NONPAYMENT;
        if (liberaCupoDelCurso && promotesWaitlist) {
            courseCatalogFinder.lockCourse(enrollment.courseId());
        }
        LocalDate effectiveDate = effectiveWithdrawalDate(enrollment, withdrawal);
        LocalDate registeredOn = withdrawalDateResolver.registrationDate();
        enrollment.markWithdrawn(effectiveDate, withdrawalDateResolver.completionMomentOf(effectiveDate), registeredOn,
                withdrawal.registeredByPersonId());
        enrollment.setWithdrawalReason(withdrawal.reason());
        courseEnrollmentRepository.save(enrollment);
        withdrawalRequestResolver.confirmPendingOf(id, withdrawal.registeredByPersonId());
        cancelModuleEnrollments(enrollment, promotesWaitlist);
        if (liberaCupoDelCurso && promotesWaitlist) {
            promoteNextFromCourseWaitlist(enrollment.courseId());
        }
        withdrawalBillingPort.registerWithdrawalForBilling(WithdrawnEnrollmentFacts.ofCourseEnrollment(
                enrollment.getStudent().getId(), id, effectiveDate, registeredOn, withdrawal.cause()));
    }

    private LocalDate effectiveWithdrawalDate(CourseEnrollment enrollment, EnrollmentWithdrawal withdrawal) {
        LocalDate resolved = withdrawalDateResolver.resolveEffectiveDate(withdrawal, enrollment.getEnrollmentDate());
        if (withdrawal.cause() != WithdrawalCause.VOLUNTARY) {
            return resolved;
        }
        return withdrawalRequestResolver.requestDateOfPending(enrollment.getId()).orElse(resolved);
    }

    void cancelModuleEnrollments(CourseEnrollment enrollment) {
        cancelModuleEnrollments(enrollment, true);
    }

    private void cancelModuleEnrollments(CourseEnrollment enrollment, boolean promotesWaitlist) {
        LocalDateTime now = LocalDateTime.now(clock);
        List<CourseSubjectSectionEnrollment> subEnrollments =
                courseSubjectSectionEnrollmentRepository.findByCourseEnrollmentId(enrollment.getId());
        if (promotesWaitlist) {
            lockSectionsAscending(subEnrollments.stream()
                    .filter(sub -> sub.getStatus() == EnrollmentStatus.ENROLLED || sub.getStatus() == EnrollmentStatus.IN_PROGRESS)
                    .map(CourseSubjectSectionEnrollment::courseSubjectSectionId)
                    .toList());
        }
        for (CourseSubjectSectionEnrollment sub : subEnrollments) {
            EnrollmentStatus estadoAnterior = sub.getStatus();
            if (estadoAnterior == EnrollmentStatus.ENROLLED || estadoAnterior == EnrollmentStatus.IN_PROGRESS
                    || estadoAnterior == EnrollmentStatus.WAITLISTED) {
                sub.setStatus(EnrollmentStatus.WITHDRAWN);
                sub.setDroppedAt(now);
                courseSubjectSectionEnrollmentRepository.save(sub);
                if (promotesWaitlist && estadoAnterior != EnrollmentStatus.WAITLISTED) {
                    promoteNextFromWaitlist(sub.courseSubjectSectionId());
                }
            }
        }
    }

    private void promoteNextFromCourseWaitlist(Long courseId) {
        waitlistPromoter.promoteNext(WaitlistKind.COURSE, courseId);
    }

    private void promoteNextFromWaitlist(Long courseSubjectSectionId) {
        waitlistPromoter.promoteNext(WaitlistKind.COURSE_SECTION, courseSubjectSectionId);
    }

    public CourseEnrollment get(Long id) {
        return findOrThrow(id);
    }

    public List<CourseEnrollment> listByStudent(Long studentId) {
        return courseEnrollmentRepository.findByStudentId(studentId);
    }

    public CourseProgressResponse calculateProgress(Long id) {
        CourseEnrollment enrollment = findOrThrow(id);
        List<CourseModuleView> modulos = courseCatalogFinder.findActiveModules(enrollment.courseId());

        List<CourseSubjectSectionEnrollment> inscripciones = courseSubjectSectionEnrollmentRepository
                .findByCourseEnrollmentId(enrollment.getId());

        Set<Long> approvedModuleIds = inscripciones.stream()
                .filter(inscripcion -> inscripcion.getStatus() == EnrollmentStatus.APPROVED)
                .map(CourseSubjectSectionEnrollment::courseSubjectId)
                .collect(Collectors.toSet());
        List<String> modulosPendientes = modulos.stream()
                .filter(modulo -> !approvedModuleIds.contains(modulo.id()))
                .map(CourseModuleView::name)
                .toList();

        Map<Long, String> moduleNames = modulos.stream().collect(Collectors.toMap(CourseModuleView::id, CourseModuleView::name, (first, second) -> first));
        List<CourseProgressResponse.ModuleEnrollmentView> moduleEnrollments = inscripciones.stream()
                .map(inscripcion -> new CourseProgressResponse.ModuleEnrollmentView(inscripcion.getId(), inscripcion.courseSubjectId(),
                        moduleNames.getOrDefault(inscripcion.courseSubjectId(), inscripcion.getCourseSubjectSection().getModuleName()),
                        inscripcion.getCourseSubjectSection().getName(), inscripcion.getStatus()))
                .toList();

        return new CourseProgressResponse(enrollment.getId(), modulosPendientes, modulosPendientes.isEmpty(), moduleEnrollments);
    }

    public Optional<Percentage> calculateApprovedModulesPercentage(CourseEnrollment enrollment) {
        Set<Long> activeModuleIds = courseCatalogFinder.findActiveModules(enrollment.courseId()).stream()
                .map(CourseModuleView::id)
                .collect(Collectors.toSet());
        List<Long> approvedModuleIds = courseSubjectSectionEnrollmentRepository
                .findByCourseEnrollmentId(enrollment.getId()).stream()
                .filter(inscripcion -> inscripcion.getStatus() == EnrollmentStatus.APPROVED)
                .map(CourseSubjectSectionEnrollment::courseSubjectId)
                .toList();
        return CourseModuleProgressCalculator.calculateApprovedModulesPercentage(activeModuleIds, approvedModuleIds);
    }

    private CourseEnrollment findOrThrow(Long id) {
        return courseEnrollmentRepository.findById(id)
                .orElseThrow(() -> new CourseEnrollmentNotFoundException(id));
    }
}

package com.red_escuela.backend.enrollment.service;
import java.time.Clock;
import com.red_escuela.backend.academicstructure.api.CourseCatalogFinder;
import com.red_escuela.backend.academicstructure.api.CourseModuleView;
import com.red_escuela.backend.academicstructure.api.CourseEditionView;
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
import com.red_escuela.backend.enrollment.exception.AmbiguousCourseEditionException;
import com.red_escuela.backend.enrollment.exception.CourseEditionNotAvailableException;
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
    private final CourseAgreedPriceRecorder agreedPriceRecorder;

    private final CourseSeatHolds seatHolds;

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
            CourseWithdrawalRequestResolver withdrawalRequestResolver,
            CourseAgreedPriceRecorder agreedPriceRecorder,
            CourseSeatHolds seatHolds) {
        this.seatHolds = seatHolds;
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
        this.agreedPriceRecorder = agreedPriceRecorder;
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
        CourseEditionView edition = validateCanEnroll(student, request.courseId(), request.academicOfferingCycleId());
        LocalDateTime now = LocalDateTime.now(clock);

        List<CourseSectionView> resueltas = new ArrayList<>();
        for (CourseModuleView module : courseCatalogFinder.findActiveModules(edition.courseId())) {
            CourseSectionView section = resolveSection(module.id(), edition.id(), request);
            sectionClosureGuard.requireNotClosed(SectionKind.COURSE, section.id());
            resueltas.add(section);
        }
        lockEditionThenSectionsAscending(edition.id(), resueltas.stream().map(CourseSectionView::id).toList());

        CourseEnrollment enrollment = new CourseEnrollment();
        enrollment.setStudent(student);
        enrollment.setCourse(courseCatalogFinder.findCourseEntity(edition.courseId()));
        enrollment.setStatus(calculateStatusByEditionCapacity(edition));
        enrollment.setEnrollmentDate(now);
        enrollment.setAcademicOfferingCycleId(edition.id());
        if (enrollment.getStatus() == EnrollmentStatus.ENROLLED) {
            enrollment.agreePriceVersion(agreedPriceRecorder.findPriceVersionIdAgreedNow(edition.courseId(), edition.id()));
        }
        CourseEnrollment savedEnrollment;
        try {
            savedEnrollment = courseEnrollmentRepository.saveAndFlush(enrollment);
        } catch (DataIntegrityViolationException violation) {
            if (!violatesActiveCourseEnrollmentIndex(violation)) {
                throw violation;
            }
            throw new AlreadyEnrolledInCourseException(student.getId(), edition.courseId());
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

    CourseEditionView validateCanRequestAsStudent(Student student, Long courseId, Long editionId) {
        catalogAvailabilityGuard.requireCourseListed(courseCatalogFinder.findCourseEntity(courseId));
        return validateCanEnroll(student, courseId, editionId);
    }

    CourseEditionView validateCanEnroll(Student student, Long courseId, Long editionId) {
        studentEnrollmentEligibility.requireConfirmedAndActive(student);

        CourseEditionView edition = selectEditionForEnrollment(courseId, editionId);

        List<CourseEnrollment> activas = courseEnrollmentRepository.findByStudentIdAndCourseIdAndStatusIn(
                student.getId(), courseId,
                EnrollmentStatus.attendingOrWaitlisted());
        if (!activas.isEmpty()) {
            throw new AlreadyEnrolledInCourseException(student.getId(), courseId);
        }
        return edition;
    }

    private CourseEditionView selectEditionForEnrollment(Long courseId, Long editionId) {
        List<CourseEditionView> approved = courseCatalogFinder.findApprovedEditions(courseId, LocalDateTime.now(clock));
        if (editionId != null) {
            CourseEditionView requested = approved.stream()
                    .filter(edition -> edition.id().equals(editionId))
                    .findFirst()
                    .orElseThrow(() -> new CourseEditionNotAvailableException(courseId, editionId));
            if (!requested.open()) {
                throw admissionClosed(courseId);
            }
            return requested;
        }
        List<CourseEditionView> open = approved.stream().filter(CourseEditionView::open).toList();
        if (open.isEmpty()) {
            throw admissionClosed(courseId);
        }
        if (open.size() > 1) {
            throw new AmbiguousCourseEditionException(courseId);
        }
        return open.get(0);
    }

    private static AdmissionWindowClosedException admissionClosed(Long courseId) {
        return new AdmissionWindowClosedException("Fuera de la ventana de inscripción del curso " + courseId);
    }

    private CourseSectionView resolveSection(Long courseSubjectId, Long editionId, CreateCourseEnrollmentRequest request) {
        List<CourseSectionView> secciones = courseCatalogFinder.findSectionsOpenForEnrollmentOfModule(courseSubjectId)
                .stream()
                .filter(section -> editionId.equals(section.academicOfferingCycleId()))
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

    private void lockEditionThenSectionsAscending(Long editionId, Collection<Long> sectionIds) {
        courseCatalogFinder.lockEdition(editionId);
        lockSectionsAscending(sectionIds);
    }

    private void lockSectionsAscending(Collection<Long> sectionIds) {
        sectionIds.stream().distinct().sorted().forEach(sectionFinder::lockCourseSection);
    }

    private EnrollmentStatus calculateStatusByEditionCapacity(CourseEditionView edition) {
        long occupiedSeats = courseEnrollmentRepository.countTakenSeats(
                edition.id(), EnrollmentStatus.attending());
        return edition.hasCapacityFor(occupiedSeats) ? EnrollmentStatus.ENROLLED : EnrollmentStatus.WAITLISTED;
    }

    private EnrollmentStatus calculateStatusByCapacity(CourseSectionView section) {
        return calculateStatusByCapacity(section.id(), section.capacity());
    }

    private EnrollmentStatus calculateStatusByCapacity(Long sectionId, Integer capacity) {
        int ocupadas = courseSubjectSectionEnrollmentRepository
                .findByCourseSubjectSectionIdAndStatusIn(sectionId,
                        EnrollmentStatus.occupyingSeat())
                .size();
        return capacity == null || ocupadas < capacity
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
        boolean releasesHeldSeat = enrollment.isSeatHeld();
        boolean liberaCupoDelCurso = enrollment.getStatus() == EnrollmentStatus.ENROLLED || releasesHeldSeat;
        boolean promotesWaitlist = withdrawal.cause() != WithdrawalCause.NONPAYMENT && withdrawal.cause() != WithdrawalCause.COURSE_SUSPENDED;
        Long editionId = enrollment.getAcademicOfferingCycleId();
        boolean promotesCourseWaitlist = liberaCupoDelCurso && promotesWaitlist && editionId != null;
        if (promotesCourseWaitlist) {
            courseCatalogFinder.lockEdition(editionId);
        }
        LocalDate effectiveDate = effectiveWithdrawalDate(enrollment, withdrawal);
        LocalDate registeredOn = withdrawalDateResolver.registrationDate();
        enrollment.markWithdrawn(effectiveDate, withdrawalDateResolver.completionMomentOf(effectiveDate), registeredOn,
                withdrawal.registeredByPersonId());
        enrollment.setWithdrawalReason(withdrawal.reason());
        courseEnrollmentRepository.save(enrollment);
        withdrawalRequestResolver.confirmPendingOf(id, withdrawal.registeredByPersonId());
        cancelModuleEnrollments(enrollment, promotesWaitlist);
        if (releasesHeldSeat && withdrawal.cause() != WithdrawalCause.COURSE_SUSPENDED) {
            seatHolds.cancelChargesOfReleasedSeat(id);
        }
        if (promotesCourseWaitlist) {
            promoteNextFromCourseWaitlist(editionId);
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

    private void promoteNextFromCourseWaitlist(Long editionId) {
        waitlistPromoter.promoteNext(WaitlistKind.COURSE, editionId);
    }

    private void promoteNextFromWaitlist(Long courseSubjectSectionId) {
        waitlistPromoter.promoteNext(WaitlistKind.COURSE_SECTION, courseSubjectSectionId);
    }

    @Transactional
    public boolean confirmHeldSeat(Long id) {
        courseCatalogFinder.lockEdition(findOrThrow(id).getAcademicOfferingCycleId());
        CourseEnrollment enrollment = courseEnrollmentRepository.findByIdForUpdate(id).orElseThrow();
        if (!enrollment.isSeatHeld()) {
            return false;
        }
        List<CourseSubjectSectionEnrollment> suspended = courseSubjectSectionEnrollmentRepository.findByCourseEnrollmentId(id);
        lockSectionsAscending(suspended.stream().map(CourseSubjectSectionEnrollment::courseSubjectSectionId).toList());
        enrollment.confirmHeldSeat();
        for (CourseSubjectSectionEnrollment sub : suspended) {
            sub.setStatus(calculateStatusByCapacity(sub.courseSubjectSectionId(), sub.getCourseSubjectSection().getCapacity()));
            sub.setDroppedAt(null);
        }
        studentRoleGranter.grantStudentRoleIfMissing(enrollment.getStudent().getPerson());
        return true;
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

package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.entity.Term;
import java.time.Clock;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.module.ExamRightContext;
import com.red_escuela.backend.shared.module.ExamRightPort;
import com.red_escuela.backend.shared.module.ExamRightQuote;
import com.red_escuela.backend.enrollment.api.EnrollmentFeeRequirementPort;
import com.red_escuela.backend.enrollment.api.EnrollmentFeeRequirementPurpose;
import com.red_escuela.backend.enrollment.api.LateExamApprovalChecker;
import com.red_escuela.backend.enrollment.api.SectionEnrollmentFinder;
import com.red_escuela.backend.enrollment.entity.CourseSubjectSectionEnrollment;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardManualRegistrationCheck;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistrationStatus;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.evaluation.exception.AlreadyRegisteredInAnotherExamBoardException;
import com.red_escuela.backend.evaluation.exception.AlreadyRegisteredInExamBoardException;
import com.red_escuela.backend.evaluation.exception.ExamBoardClosedException;
import com.red_escuela.backend.evaluation.exception.ExamBoardNotFoundException;
import com.red_escuela.backend.evaluation.exception.ExamBoardRegistrationNotFoundException;
import com.red_escuela.backend.evaluation.exception.ExamBoardRegistrationNotWithdrawableException;
import com.red_escuela.backend.evaluation.exception.ExamBoardRegistrationAfterExamDateException;
import com.red_escuela.backend.evaluation.exception.ExamBoardRegistrationWindowClosedException;
import com.red_escuela.backend.evaluation.exception.StudentExamBoardOverlapException;
import com.red_escuela.backend.evaluation.exception.ExamBoardSubjectMismatchException;
import com.red_escuela.backend.evaluation.exception.MaxExamAttemptsExceededException;
import com.red_escuela.backend.evaluation.repository.ExamBoardRegistrationRepository;
import com.red_escuela.backend.evaluation.repository.ExamBoardRepository;
import com.red_escuela.backend.evaluation.repository.GradeItemRepository;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import com.red_escuela.backend.shared.module.DebtBlockDecision;
import com.red_escuela.backend.shared.module.DebtBlockGuardPort;
import com.red_escuela.backend.shared.module.DebtBlockOverride;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Set;

@Service
public class ExamBoardRegistrationManager {

    private static final java.util.List<ExamBoardRegistrationStatus> ATTEMPT_FREE_STATUSES =
            java.util.List.of(ExamBoardRegistrationStatus.WITHDRAWN, ExamBoardRegistrationStatus.ABSENT);

    private final ExamBoardRegistrationRepository examBoardRegistrationRepository;
    private final ExamBoardRepository examBoardRepository;
    private final SectionEnrollmentFinder sectionEnrollmentFinder;
    private final LateExamApprovalChecker lateExamApprovalChecker;
    private final FinalExamEligibilityEvaluator finalExamEligibilityEvaluator;
    private final FinalExamPrerequisiteChecker finalExamPrerequisiteChecker;
    private final EnrollmentFeeRequirementPort enrollmentFeeRequirementPort;
    private final GradeItemRepository gradeItemRepository;
    private final DebtBlockGuardPort debtBlockGuard;
    private final ExamBoardCapacityKeeper capacityKeeper;
    private final ExamRightPort examRight;
    private final Clock clock;

    public ExamBoardRegistrationManager(ExamBoardRegistrationRepository examBoardRegistrationRepository,
            ExamBoardRepository examBoardRepository,
            SectionEnrollmentFinder sectionEnrollmentFinder,
            LateExamApprovalChecker lateExamApprovalChecker,
            FinalExamEligibilityEvaluator finalExamEligibilityEvaluator,
            FinalExamPrerequisiteChecker finalExamPrerequisiteChecker,
            EnrollmentFeeRequirementPort enrollmentFeeRequirementPort,
            GradeItemRepository gradeItemRepository,
            DebtBlockGuardPort debtBlockGuard,
            ExamBoardCapacityKeeper capacityKeeper,
            ExamRightPort examRight,
            Clock clock) {
        this.examRight = examRight;
        this.enrollmentFeeRequirementPort = enrollmentFeeRequirementPort;
        this.examBoardRegistrationRepository = examBoardRegistrationRepository;
        this.examBoardRepository = examBoardRepository;
        this.sectionEnrollmentFinder = sectionEnrollmentFinder;
        this.lateExamApprovalChecker = lateExamApprovalChecker;
        this.finalExamEligibilityEvaluator = finalExamEligibilityEvaluator;
        this.finalExamPrerequisiteChecker = finalExamPrerequisiteChecker;
        this.gradeItemRepository = gradeItemRepository;
        this.debtBlockGuard = debtBlockGuard;
        this.capacityKeeper = capacityKeeper;
        this.clock = clock;
    }

    private Long termIdOf(ExamBoard examBoard) {
        Term term = examBoard.getTerm();
        return term == null ? null : term.getId();
    }

    private void requireEnrollmentFeeOfExamTerm(ExamBoard examBoard, SubjectSectionEnrollment enrollment) {
        Term term = examBoard.getTerm();
        if (term == null) {
            enrollmentFeeRequirementPort.requireForCurrentPeriod(enrollment.getProgramEnrollment().getId(), EnrollmentFeeRequirementPurpose.EXAM_REGISTRATION);
            return;
        }
        enrollmentFeeRequirementPort.requireForTerm(enrollment.getProgramEnrollment().getId(), term.getId(), EnrollmentFeeRequirementPurpose.EXAM_REGISTRATION);
    }

    @Transactional(readOnly = true)
    public DebtBlockDecision decideDebtBlockOfStudent(Long studentId, Long examBoardId, Long enrollmentId) {
        sectionEnrollmentFinder.requireProgramEnrollmentOf(enrollmentId, studentId);
        ExamBoard examBoard = findExamBoardOrThrow(examBoardId);
        SubjectSectionEnrollment enrollment = sectionEnrollmentFinder.findProgramEnrollment(enrollmentId);
        return debtBlockGuard.decideInTerm(studentId, DebtBlockContext.FINAL_EXAM, enrollment.getSubjectSection().getSubject().finalDebtBlock(), termIdOf(examBoard));
    }

    @Transactional(readOnly = true)
    public ExamRightQuote quoteExamRight(Long studentId, Long enrollmentId) {
        sectionEnrollmentFinder.requireProgramEnrollmentOf(enrollmentId, studentId);
        return examRight.quote(examRightContextOf(sectionEnrollmentFinder.findProgramEnrollment(enrollmentId)));
    }

    @Transactional(readOnly = true)
    public Map<Long, Money> issuedExamFees(Long studentId) {
        Map<Long, Money> fees = new LinkedHashMap<>();
        for (ExamBoardRegistration registration : listByStudent(studentId)) {
            Money amount = examRight.issuedFee(registration.getId());
            if (amount != null) {
                fees.put(registration.getId(), amount);
            }
        }
        return fees;
    }

    private ExamRightContext examRightContextOf(SubjectSectionEnrollment enrollment) {
        Term term = enrollment.getSubjectSection().getTerm();
        return new ExamRightContext(enrollment.getStudent().getId(), enrollment.getProgramEnrollment().getId(),
                enrollment.getSubjectSection().getSubject().getId(),
                term == null || term.getEndDate() == null ? null : term.getEndDate().toLocalDate());
    }

    @Transactional
    public ExamBoardRegistration registerProgramEnrollmentOfStudent(Long studentId, Long examBoardId, Long enrollmentId) {
        sectionEnrollmentFinder.requireProgramEnrollmentOf(enrollmentId, studentId);
        return registerProgramEnrollment(examBoardId, enrollmentId);
    }

    @Transactional
    public ExamBoardRegistration registerProgramEnrollment(Long examBoardId, Long enrollmentId) {
        return registerProgramEnrollment(examBoardId, enrollmentId, Set.of());
    }

    @Transactional
    public ExamBoardRegistration registerProgramEnrollment(Long examBoardId, Long enrollmentId,
            Set<ExamBoardManualRegistrationCheck> skippedChecks) {
        ExamBoard examBoard = findExamBoardOrThrow(examBoardId);
        requireScheduledExamBoard(examBoard);

        SubjectSectionEnrollment enrollment = sectionEnrollmentFinder.findProgramEnrollment(enrollmentId);
        enrollment.getProgramEnrollment().requireActive();
        requireEnrollmentFeeOfExamTerm(examBoard, enrollment);
        debtBlockGuard.verifyAllowedInTerm(enrollment.getStudent().getId(), DebtBlockContext.FINAL_EXAM, enrollment.getSubjectSection().getSubject().finalDebtBlock(),
                termIdOf(examBoard));
        Long programEnrollmentId = enrollment.getProgramEnrollment().getId();
        Long enrollmentSubjectId = enrollment.getSubjectSection().getSubject().getId();
        boolean windowSkipped = skippedChecks.contains(ExamBoardManualRegistrationCheck.REGISTRATION_WINDOW);
        boolean lateExamRequired = !windowSkipped && !isRegistrationWindowOpen(examBoard);
        if (windowSkipped && !isRegistrationWindowOpen(examBoard)) {
            requireBeforeExamDate(examBoard);
        }
        if (lateExamRequired) {
            if (!enrollment.getSubjectSection().getSubject().isLateExamAllowed()
                    || !lateExamApprovalChecker.hasApprovedLateExam(programEnrollmentId, enrollmentSubjectId)) {
                throw new ExamBoardRegistrationWindowClosedException(examBoard.getId());
            }
            requireBeforeExamDate(examBoard);
        }
        requireNoOverlappingExamBoard(examBoard, enrollment.getStudent().getId());
        finalExamEligibilityEvaluator.requireEligibleToRegister(enrollment);
        Long subjectId = enrollment.getSubjectSection().getSubject().getId();
        if (examBoard.getSubject() == null || !examBoard.getSubject().getId().equals(subjectId)) {
            throw new ExamBoardSubjectMismatchException(examBoardId, enrollmentId);
        }
        if (!skippedChecks.contains(ExamBoardManualRegistrationCheck.PREREQUISITES)) {
            finalExamPrerequisiteChecker.requireAllApprovedOrWaived(
                    enrollment.getProgramEnrollment().getId(), subjectId, enrollmentId);
        }

        examBoardRegistrationRepository
                .findByProgramSubjectSectionEnrollment_ProgramEnrollment_IdAndProgramSubjectSectionEnrollment_SubjectSection_Subject_IdAndStatus(
                        enrollment.getProgramEnrollment().getId(), subjectId, ExamBoardRegistrationStatus.REGISTERED)
                .stream()
                .filter(r -> !r.getExamBoard().getId().equals(examBoardId))
                .findFirst()
                .ifPresent(other -> {
                    throw new AlreadyRegisteredInAnotherExamBoardException(subjectId, other.getExamBoard().getId());
                });

        var existing = examBoardRegistrationRepository
                .findByExamBoardIdAndProgramSubjectSectionEnrollmentId(examBoardId, enrollmentId);
        if (existing.isPresent() && existing.get().getStatus() != ExamBoardRegistrationStatus.WITHDRAWN) {
            throw new AlreadyRegisteredInExamBoardException(examBoardId, enrollmentId);
        }

        Integer maxAttempts = examBoard.getSubject().getMaxFinalExamAttempts();
        if (maxAttempts != null) {
            long previousAttempts = examBoardRegistrationRepository
                    .countByProgramSubjectSectionEnrollmentIdAndStatusNotIn(enrollmentId, ATTEMPT_FREE_STATUSES);
            if (previousAttempts >= maxAttempts) {
                throw new MaxExamAttemptsExceededException(subjectId, maxAttempts);
            }
        }

        capacityKeeper.requireRoom(examBoardId);
        ExamRightContext examRightContext = examRightContextOf(enrollment);
        examRight.requireIssuable(examRightContext);

        if (lateExamRequired
                && !lateExamApprovalChecker.consumeApprovedLateExam(programEnrollmentId, enrollmentSubjectId)) {
            throw new ExamBoardRegistrationWindowClosedException(examBoard.getId());
        }

        if (existing.isPresent()) {
            ExamBoardRegistration registration = existing.get();
            registration.setStatus(ExamBoardRegistrationStatus.REGISTERED);
            registration.setRegisteredAt(LocalDateTime.now(clock));
            return charged(examBoardRegistrationRepository.save(registration), examRightContext);
        }

        ExamBoardRegistration created = new ExamBoardRegistration();
        created.setExamBoard(examBoard);
        created.setProgramSubjectSectionEnrollment(enrollment);
        created.setStatus(ExamBoardRegistrationStatus.REGISTERED);
        created.setRegisteredAt(LocalDateTime.now(clock));
        try {
            return charged(examBoardRegistrationRepository.saveAndFlush(created), examRightContext);
        } catch (DataIntegrityViolationException e) {
            throw new AlreadyRegisteredInExamBoardException(examBoardId, enrollmentId);
        }
    }

    private ExamBoardRegistration charged(ExamBoardRegistration registration, ExamRightContext context) {
        examRight.charge(context, registration.getId());
        return registration;
    }

    @Transactional
    public ExamBoardRegistration registerCourseEnrollment(Long examBoardId, Long enrollmentId) {
        return registerCourseEnrollment(examBoardId, enrollmentId, Set.of());
    }

    @Transactional
    public ExamBoardRegistration registerCourseEnrollment(Long examBoardId, Long enrollmentId,
            Set<ExamBoardManualRegistrationCheck> skippedChecks) {
        ExamBoard examBoard = findExamBoardOrThrow(examBoardId);
        requireScheduledExamBoard(examBoard);
        if (skippedChecks.contains(ExamBoardManualRegistrationCheck.REGISTRATION_WINDOW)) {
            if (!isRegistrationWindowOpen(examBoard)) {
                requireBeforeExamDate(examBoard);
            }
        } else {
            requireOpenExamBoard(examBoard);
        }

        CourseSubjectSectionEnrollment enrollment = sectionEnrollmentFinder.findCourseEnrollment(enrollmentId);
        debtBlockGuard.verifyAllowedInTerm(enrollment.getStudent().getId(), DebtBlockContext.FINAL_EXAM, DebtBlockOverride.GENERAL, termIdOf(examBoard));
        requireNoOverlappingExamBoard(examBoard, enrollment.getStudent().getId());
        finalExamEligibilityEvaluator.requireEligibleToRegister(enrollment);
        Long courseSubjectId = enrollment.getCourseSubjectSection().getCourseSubject().getId();
        if (examBoard.getCourseSubject() == null || !examBoard.getCourseSubject().getId().equals(courseSubjectId)) {
            throw new ExamBoardSubjectMismatchException(examBoardId, enrollmentId);
        }

        examBoardRegistrationRepository.findByCourseSubjectSectionEnrollmentId(enrollmentId).stream()
                .filter(r -> r.getStatus() == ExamBoardRegistrationStatus.REGISTERED && !r.getExamBoard().getId().equals(examBoardId))
                .findFirst()
                .ifPresent(other -> {
                    throw new AlreadyRegisteredInAnotherExamBoardException(courseSubjectId, other.getExamBoard().getId());
                });

        var existing = examBoardRegistrationRepository
                .findByExamBoardIdAndCourseSubjectSectionEnrollmentId(examBoardId, enrollmentId);
        if (existing.isPresent() && existing.get().getStatus() != ExamBoardRegistrationStatus.WITHDRAWN) {
            throw new AlreadyRegisteredInExamBoardException(examBoardId, enrollmentId);
        }

        Integer maxAttempts = examBoard.getCourseSubject().getMaxFinalExamAttempts();
        if (maxAttempts != null) {
            long previousAttempts = examBoardRegistrationRepository
                    .countByCourseSubjectSectionEnrollmentIdAndStatusNotIn(enrollmentId, ATTEMPT_FREE_STATUSES);
            if (previousAttempts >= maxAttempts) {
                throw new MaxExamAttemptsExceededException(courseSubjectId, maxAttempts);
            }
        }

        capacityKeeper.requireRoom(examBoardId);

        if (existing.isPresent()) {
            ExamBoardRegistration registration = existing.get();
            registration.setStatus(ExamBoardRegistrationStatus.REGISTERED);
            registration.setRegisteredAt(LocalDateTime.now(clock));
            return examBoardRegistrationRepository.save(registration);
        }

        ExamBoardRegistration created = new ExamBoardRegistration();
        created.setExamBoard(examBoard);
        created.setCourseSubjectSectionEnrollment(enrollment);
        created.setStatus(ExamBoardRegistrationStatus.REGISTERED);
        created.setRegisteredAt(LocalDateTime.now(clock));
        try {
            return examBoardRegistrationRepository.saveAndFlush(created);
        } catch (DataIntegrityViolationException e) {
            throw new AlreadyRegisteredInExamBoardException(examBoardId, enrollmentId);
        }
    }

    @Transactional
    public void withdraw(Long registrationId) {
        ExamBoardRegistration registration = examBoardRegistrationRepository.findById(registrationId)
                .orElseThrow(() -> new ExamBoardRegistrationNotFoundException(registrationId));
        if (registration.getStatus() != ExamBoardRegistrationStatus.REGISTERED) {
            throw new ExamBoardRegistrationNotWithdrawableException(
                    "La inscripción " + registrationId + " no está REGISTERED, no se puede dar de baja");
        }
        requireWithdrawalBeforeExamWithoutFinalGrade(registration);
        registration.setStatus(ExamBoardRegistrationStatus.WITHDRAWN);
        examBoardRegistrationRepository.save(registration);
        examRight.release(registration.getId());
    }

    private void requireWithdrawalBeforeExamWithoutFinalGrade(ExamBoardRegistration registration) {
        ExamBoard examBoard = registration.getExamBoard();
        if (examBoard.getExamDate() != null && !LocalDateTime.now(clock).isBefore(examBoard.getExamDate())) {
            throw new ExamBoardRegistrationNotWithdrawableException(
                    "La inscripción " + registration.getId() + " pertenece a una mesa cuya fecha de examen ya llegó, no se puede dar de baja");
        }
        boolean hasGrade = registration.getProgramSubjectSectionEnrollment() != null
                ? !gradeItemRepository.findByExamBoardIdAndProgramSubjectSectionEnrollmentId(
                        examBoard.getId(), registration.getProgramSubjectSectionEnrollment().getId()).isEmpty()
                : registration.getCourseSubjectSectionEnrollment() != null
                        && !gradeItemRepository.findByExamBoardIdAndCourseSubjectSectionEnrollmentId(
                                examBoard.getId(), registration.getCourseSubjectSectionEnrollment().getId()).isEmpty();
        if (hasGrade) {
            throw new ExamBoardRegistrationNotWithdrawableException(
                    "La inscripción " + registration.getId() + " ya tiene nota cargada, no se puede dar de baja");
        }
    }

    public ExamBoardRegistration get(Long id) {
        return examBoardRegistrationRepository.findById(id)
                .orElseThrow(() -> new ExamBoardRegistrationNotFoundException(id));
    }

    public List<ExamBoardRegistration> listByStudent(Long studentId) {
        return examBoardRegistrationRepository.findByProgramSubjectSectionEnrollment_ProgramEnrollment_Student_Id(studentId);
    }

    private ExamBoard findExamBoardOrThrow(Long examBoardId) {
        return examBoardRepository.findById(examBoardId)
                .orElseThrow(() -> new ExamBoardNotFoundException(examBoardId));
    }

    private void requireOpenExamBoard(ExamBoard examBoard) {
        requireScheduledExamBoard(examBoard);
        if (!isRegistrationWindowOpen(examBoard)) {
            throw new ExamBoardRegistrationWindowClosedException(examBoard.getId());
        }
    }

    private void requireBeforeExamDate(ExamBoard examBoard) {
        if (LocalDateTime.now(clock).isAfter(examBoard.getExamDate())) {
            throw new ExamBoardRegistrationAfterExamDateException(examBoard.getId());
        }
    }

    private void requireNoOverlappingExamBoard(ExamBoard examBoard, Long studentId) {
        if (examBoardRegistrationRepository.existsRegisteredOfStudentAt(studentId, examBoard.getId(), examBoard.getExamDate())) {
            throw new StudentExamBoardOverlapException(studentId, examBoard.getExamDate());
        }
    }

    private void requireScheduledExamBoard(ExamBoard examBoard) {
        if (examBoard.getStatus() != ExamBoardStatus.SCHEDULED) {
            throw new ExamBoardClosedException(examBoard.getId());
        }
    }

    private boolean isRegistrationWindowOpen(ExamBoard examBoard) {
        LocalDateTime now = LocalDateTime.now(clock);
        if (examBoard.getRegistrationStart() != null && now.isBefore(examBoard.getRegistrationStart())) {
            return false;
        }
        LocalDateTime registrationEnd = examBoard.getRegistrationEnd() != null
                ? examBoard.getRegistrationEnd() : examBoard.getExamDate();
        return !now.isAfter(registrationEnd);
    }
}

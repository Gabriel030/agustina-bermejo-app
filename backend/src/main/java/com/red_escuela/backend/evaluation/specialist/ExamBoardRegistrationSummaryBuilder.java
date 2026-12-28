package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.enrollment.api.FinalExamEligibilityResolver;
import com.red_escuela.backend.enrollment.api.FinalExamEligibilityResponse;
import com.red_escuela.backend.evaluation.dto.ExamBoardManualRegistrationResponse;
import com.red_escuela.backend.evaluation.dto.ExamBoardRegistrationSummaryResponse;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.ExamBoardEnrollmentKind;
import com.red_escuela.backend.evaluation.entity.ExamBoardFinalResult;
import com.red_escuela.backend.evaluation.entity.ExamBoardGradeChange;
import com.red_escuela.backend.evaluation.entity.ExamBoardGradeChangeStatus;
import com.red_escuela.backend.evaluation.entity.ExamBoardGradeField;
import com.red_escuela.backend.evaluation.entity.ExamBoardManualRegistrationCheck;
import com.red_escuela.backend.evaluation.entity.ExamBoardPriorCondition;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistrationStatus;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.evaluation.repository.ExamBoardGradeChangeRepository;
import com.red_escuela.backend.evaluation.repository.GradeItemRepository;
import com.red_escuela.backend.identity.api.PersonNameFinder;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.Grade;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class ExamBoardRegistrationSummaryBuilder {

    private static final String LOOSE_COURSE_LABEL = "Curso suelto";

    private final SectionEvaluationSchemeLoader schemeLoader;
    private final GradeItemRepository gradeItemRepository;
    private final FinalExamEligibilityResolver finalExamEligibilityResolver;
    private final PersonNameFinder personNameFinder;
    private final ExamBoardGradeChangeRepository gradeChangeRepository;

    public ExamBoardRegistrationSummaryBuilder(
            GradeItemRepository gradeItemRepository, FinalExamEligibilityResolver finalExamEligibilityResolver, SectionEvaluationSchemeLoader schemeLoader,
            PersonNameFinder personNameFinder, ExamBoardGradeChangeRepository gradeChangeRepository) {
        this.gradeChangeRepository = gradeChangeRepository;
        this.personNameFinder = personNameFinder;
        this.schemeLoader = schemeLoader;
        this.gradeItemRepository = gradeItemRepository;
        this.finalExamEligibilityResolver = finalExamEligibilityResolver;
    }

    public List<ExamBoardRegistrationSummaryResponse> build(Long examBoardId, List<ExamBoardRegistration> registrations) {
        List<GradeItem> grades = gradeItemRepository.findByExamBoardId(examBoardId);
        List<Long> actorIds = registrations.stream()
                .map(ExamBoardRegistration::getManualActorPersonId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, String> actorNames = personNameFinder.findFullNamesByPersonId(actorIds);
        Map<Long, ExamBoardGradeChange> pendingFinals = gradeChangeRepository
                .findByExamBoardIdAndStatus(examBoardId, ExamBoardGradeChangeStatus.PENDING_AUTHORIZATION).stream()
                .filter(change -> change.getField() == ExamBoardGradeField.FINAL)
                .collect(Collectors.toMap(ExamBoardGradeChange::getRegistrationId, Function.identity()));
        return registrations.stream().map(registration -> build(registration, grades, actorNames, pendingFinals)).toList();
    }

    private ExamBoardRegistrationSummaryResponse build(ExamBoardRegistration registration, List<GradeItem> grades,
                                                       Map<Long, String> actorNames,
                                                       Map<Long, ExamBoardGradeChange> pendingFinals) {
        boolean program = registration.getProgramSubjectSectionEnrollment() != null;
        Optional<GradeItem> graded = grades.stream()
                .filter(grade -> sameEnrollment(grade, registration))
                .filter(grade -> grade.getScore() != null)
                .findFirst();
        Grade finalScore = graded.map(GradeItem::getScore).orElse(null);
        EvaluationScheme scheme;
        boolean regular;
        Long enrollmentId;
        String carrera;
        Integer attemptNumber;
        Person person;
        FinalExamEligibilityResponse eligibility;
        if (program) {
            var enrollment = registration.getProgramSubjectSectionEnrollment();
            scheme = schemeLoader.ofProgramSection(enrollment.getSubjectSection());
            regular = enrollment.hasRegularCoursework();
            eligibility = finalExamEligibilityResolver.resolve(enrollment);
            enrollmentId = enrollment.getId();
            carrera = enrollment.getProgramEnrollment().getProgram().getName();
            attemptNumber = enrollment.getAttemptNumber();
            person = enrollment.getStudent().getPerson();
        } else {
            var enrollment = registration.getCourseSubjectSectionEnrollment();
            scheme = schemeLoader.ofCourseSection(enrollment.getCourseSubjectSection());
            regular = enrollment.hasRegularCoursework();
            eligibility = finalExamEligibilityResolver.resolve(enrollment);
            enrollmentId = enrollment.getId();
            carrera = LOOSE_COURSE_LABEL;
            attemptNumber = enrollment.getAttemptNumber();
            person = enrollment.getStudent().getPerson();
        }
        Optional<ExamBoardGradeChange> pendingFinal = Optional.ofNullable(pendingFinals.get(registration.getId()));
        Grade minApprovalGrade = scheme == null ? null : scheme.getMinApprovalGrade();
        return new ExamBoardRegistrationSummaryResponse(
                registration.getId(),
                person.getName() + " " + person.getLastname(),
                person.getDni(),
                carrera,
                attemptNumber,
                registration.getStatus().name(),
                Grade.valueOrNull(finalScore),
                enrollmentId,
                program ? ExamBoardEnrollmentKind.PROGRAM : ExamBoardEnrollmentKind.COURSE,
                regular || graded.isPresent() ? ExamBoardPriorCondition.REGULAR : ExamBoardPriorCondition.FREE,
                minApprovalGrade,
                graded.map(GradeItem::getId).orElse(null),
                resultOf(registration.getStatus(), finalScore, minApprovalGrade),
                eligibility,
                manualRegistrationOf(registration, actorNames),
                registration.getWrittenScore(),
                registration.getOralScore(),
                pendingFinal.map(ExamBoardGradeChange::getNewScore).orElse(null),
                pendingFinal.map(ExamBoardGradeChange::getId).orElse(null));
    }

    private ExamBoardManualRegistrationResponse manualRegistrationOf(ExamBoardRegistration registration,
                                                                    Map<Long, String> actorNames) {
        if (!registration.isManual()) {
            return null;
        }
        Long actorPersonId = registration.getManualActorPersonId();
        List<ExamBoardManualRegistrationCheck> skippedChecks = registration.getManualSkippedChecks().stream().sorted().toList();
        return new ExamBoardManualRegistrationResponse(registration.getManualReason(), skippedChecks, actorPersonId,
                actorPersonId == null ? null : actorNames.get(actorPersonId), registration.getRegisteredAt());
    }

    private ExamBoardFinalResult resultOf(ExamBoardRegistrationStatus status, Grade finalScore, Grade minApprovalGrade) {
        if (status == ExamBoardRegistrationStatus.ABSENT) {
            return ExamBoardFinalResult.ABSENT;
        }
        if (finalScore == null || minApprovalGrade == null) {
            return null;
        }
        return finalScore.meets(minApprovalGrade) ? ExamBoardFinalResult.PASSED : ExamBoardFinalResult.FAILED;
    }

    private boolean sameEnrollment(GradeItem grade, ExamBoardRegistration registration) {
        if (registration.getProgramSubjectSectionEnrollment() != null) {
            return grade.getProgramSubjectSectionEnrollment() != null
                    && grade.getProgramSubjectSectionEnrollment().getId()
                            .equals(registration.getProgramSubjectSectionEnrollment().getId());
        }
        return grade.getCourseSubjectSectionEnrollment() != null
                && grade.getCourseSubjectSectionEnrollment().getId()
                        .equals(registration.getCourseSubjectSectionEnrollment().getId());
    }
}

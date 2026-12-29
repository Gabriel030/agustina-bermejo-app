package com.red_escuela.backend.enrollment.specialist;

import com.red_escuela.backend.academicstructure.api.CurriculumPlanFinder;
import com.red_escuela.backend.academicstructure.api.ProgramCurriculumFinder;
import com.red_escuela.backend.academicstructure.api.ProgramSubjectView;
import com.red_escuela.backend.enrollment.api.EnrollmentGraduationRequestPort;
import com.red_escuela.backend.enrollment.api.EnrollmentOpenExamBoardPort;
import com.red_escuela.backend.enrollment.api.PendingCurriculumEvaluator;
import com.red_escuela.backend.enrollment.api.SubjectApprovalLookup;
import com.red_escuela.backend.enrollment.api.SubjectStanding;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.policy.CohortStartPolicy;
import com.red_escuela.backend.enrollment.policy.CourseworkAttempt;
import com.red_escuela.backend.enrollment.policy.PendingSubjectView;
import com.red_escuela.backend.enrollment.policy.TransitionCourseStatus;
import com.red_escuela.backend.enrollment.policy.TransitionCourseStatusPolicy;
import com.red_escuela.backend.enrollment.policy.TransitionEnrollmentStanding;
import com.red_escuela.backend.enrollment.policy.TransitionStudentFacts;
import com.red_escuela.backend.enrollment.policy.TransitionSubjectFact;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository.TransitionSourceRow;
import com.red_escuela.backend.enrollment.repository.SubjectSectionEnrollmentRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TransitionFactsReader {

    private static final Set<ProgramEnrollmentStatus> CANDIDATE_STATUSES =
            EnumSet.of(ProgramEnrollmentStatus.ENROLLED, ProgramEnrollmentStatus.PAUSED);

    private final CohortStartPolicy cohortStartPolicy = new CohortStartPolicy();
    private final TransitionCourseStatusPolicy courseStatusPolicy = new TransitionCourseStatusPolicy();
    private final ProgramEnrollmentRepository programEnrollmentRepository;
    private final SubjectSectionEnrollmentRepository subjectSectionEnrollmentRepository;
    private final SubjectApprovalLookup subjectApprovalLookup;
    private final PendingCurriculumEvaluator pendingCurriculumEvaluator;
    private final CurriculumPlanFinder curriculumPlanFinder;
    private final ProgramCurriculumFinder programCurriculumFinder;
    private final ExpectedGraduationDateResolver expectedGraduationDateResolver;
    private final EnrollmentGraduationRequestPort graduationRequestPort;
    private final EnrollmentOpenExamBoardPort openExamBoardPort;
    private final Clock clock;

    public TransitionFactsReader(ProgramEnrollmentRepository programEnrollmentRepository,
                                 SubjectSectionEnrollmentRepository subjectSectionEnrollmentRepository,
                                 SubjectApprovalLookup subjectApprovalLookup,
                                 PendingCurriculumEvaluator pendingCurriculumEvaluator,
                                 CurriculumPlanFinder curriculumPlanFinder,
                                 ProgramCurriculumFinder programCurriculumFinder,
                                 ExpectedGraduationDateResolver expectedGraduationDateResolver,
                                 EnrollmentGraduationRequestPort graduationRequestPort,
                                 EnrollmentOpenExamBoardPort openExamBoardPort, Clock clock) {
        this.programEnrollmentRepository = programEnrollmentRepository;
        this.subjectSectionEnrollmentRepository = subjectSectionEnrollmentRepository;
        this.subjectApprovalLookup = subjectApprovalLookup;
        this.pendingCurriculumEvaluator = pendingCurriculumEvaluator;
        this.curriculumPlanFinder = curriculumPlanFinder;
        this.programCurriculumFinder = programCurriculumFinder;
        this.expectedGraduationDateResolver = expectedGraduationDateResolver;
        this.graduationRequestPort = graduationRequestPort;
        this.openExamBoardPort = openExamBoardPort;
        this.clock = clock;
    }

    public TransitionPreviewContext contextOf(Long batchId, Long fromPlanId, Long toPlanId) {
        LocalDate effectiveFrom = curriculumPlanFinder.findOrThrow(toPlanId).validFrom();
        List<Long> requiredSubjectIds = programCurriculumFinder.findActiveProgramSubjectsOfPlan(fromPlanId).stream()
                .filter(subject -> !subject.isElective())
                .map(ProgramSubjectView::subjectId)
                .toList();
        return new TransitionPreviewContext(batchId, fromPlanId, toPlanId, effectiveFrom, LocalDate.now(clock),
                requiredSubjectIds);
    }

    public List<TransitionSourceRow> findSources(Long fromPlanId) {
        return programEnrollmentRepository.findTransitionSources(fromPlanId, CANDIDATE_STATUSES);
    }

    public Optional<TransitionSourceRow> findSource(Long fromPlanId, Long enrollmentId) {
        return programEnrollmentRepository.findTransitionSource(fromPlanId, CANDIDATE_STATUSES, enrollmentId);
    }

    public Map<Long, TransitionCourseStatus> findOpenCoursework(Long enrollmentId, LocalDate today) {
        return attemptsBySubject(enrollmentId, today).entrySet().stream()
                .map(entry -> Map.entry(entry.getKey(), courseStatusPolicy.statusOf(false, entry.getValue())))
                .filter(entry -> entry.getValue() == TransitionCourseStatus.IN_PROGRESS
                        || entry.getValue() == TransitionCourseStatus.REGULAR_FINAL_PENDING)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    public Set<Long> findOpenExamBoardSubjectIds(Long enrollmentId) {
        return openExamBoardPort.findSubjectIdsWithOpenExamBoard(enrollmentId);
    }

    public TransitionStudentFacts read(TransitionPreviewContext context, TransitionSourceRow source) {
        Long enrollmentId = source.getEnrollmentId();
        LocalDate cohortStart = cohortStartPolicy.cohortStartOf(source.getCursadaStart(), source.getEntryYear())
                .orElse(null);
        LocalDate expectedGraduationOn = expectedGraduationDateResolver
                .resolve(source.getExpectedGraduationOn(), cohortStart, context.fromPlanId())
                .orElse(null);
        boolean hasOtherEnrollment = programEnrollmentRepository.existsByStudentIdAndProgramIdAndIdNot(
                source.getStudentId(), source.getProgramId(), enrollmentId);
        boolean graduationRequestOpen = graduationRequestPort.hasOpenGraduationRequest(enrollmentId);
        List<PendingSubjectView> simulation = pendingCurriculumEvaluator.simulate(enrollmentId, context.toPlanId());
        return new TransitionStudentFacts(standingOf(source.getStatus()), hasOtherEnrollment, graduationRequestOpen,
                cohortStart, expectedGraduationOn, context.effectiveFrom(), context.today(),
                subjectFactsOf(context, enrollmentId), simulation);
    }

    private List<TransitionSubjectFact> subjectFactsOf(TransitionPreviewContext context, Long enrollmentId) {
        Map<Long, SubjectStanding> history = subjectApprovalLookup.findHistory(enrollmentId);
        Map<Long, List<CourseworkAttempt>> attempts = attemptsBySubject(enrollmentId, context.today());
        Set<Long> openExamBoardSubjectIds = openExamBoardPort.findSubjectIdsWithOpenExamBoard(enrollmentId);
        List<TransitionSubjectFact> facts = new ArrayList<>();
        for (Long subjectId : context.requiredSubjectIds()) {
            boolean approved = Optional.ofNullable(history.get(subjectId)).map(SubjectStanding::isApproved).orElse(false);
            TransitionCourseStatus status = courseStatusPolicy.statusOf(approved,
                    attempts.getOrDefault(subjectId, List.of()));
            facts.add(new TransitionSubjectFact(subjectId, status, openExamBoardSubjectIds.contains(subjectId)));
        }
        return facts;
    }

    private Map<Long, List<CourseworkAttempt>> attemptsBySubject(Long enrollmentId, LocalDate today) {
        return subjectSectionEnrollmentRepository.findDetailedByProgramEnrollmentId(enrollmentId).stream()
                .collect(Collectors.groupingBy(enrollment -> enrollment.getSubjectSection().getSubject().getId(),
                        Collectors.mapping(enrollment -> attemptOf(enrollment, today), Collectors.toList())));
    }

    private static CourseworkAttempt attemptOf(SubjectSectionEnrollment enrollment, LocalDate today) {
        return new CourseworkAttempt(enrollment.getStatus(), enrollment.isRegularityExpiredOn(today));
    }

    private static TransitionEnrollmentStanding standingOf(ProgramEnrollmentStatus status) {
        return switch (status) {
            case ENROLLED, PAUSED -> TransitionEnrollmentStanding.ACTIVE;
            case WITHDRAWN -> TransitionEnrollmentStanding.WITHDRAWN;
            case COMPLETED -> TransitionEnrollmentStanding.COMPLETED;
        };
    }
}

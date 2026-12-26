package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.academicstructure.api.AcademicOfferingFinder;
import com.red_escuela.backend.enrollment.repository.SubjectEquivalenceRepository;
import com.red_escuela.backend.enrollment.api.SubjectApprovalLookup;
import com.red_escuela.backend.academicstructure.api.ElectiveGroupRequirementView;
import com.red_escuela.backend.academicstructure.api.ProgramCurriculumFinder;
import com.red_escuela.backend.academicstructure.api.ProgramSubjectView;
import com.red_escuela.backend.academicstructure.api.SubjectRef;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentNotFoundException;
import com.red_escuela.backend.enrollment.repository.ProgramEnrollmentRepository;
import com.red_escuela.backend.enrollment.repository.SubjectSectionEnrollmentRepository;
import com.red_escuela.backend.shared.domain.Grade;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProgramProgressReaderTest {

    private static final Long ENROLLMENT_ID = 5L;
    private static final Long PROGRAM_ID = 9L;
    private static final Long PLAN_ID = 17L;

    private final ProgramEnrollmentRepository enrollmentRepository = mock(ProgramEnrollmentRepository.class);
    private final SubjectSectionEnrollmentRepository sectionRepository = mock(SubjectSectionEnrollmentRepository.class);
    private final ProgramCurriculumFinder curriculumFinder = mock(ProgramCurriculumFinder.class);
    private final AcademicOfferingFinder academicOfferingFinder = mock(AcademicOfferingFinder.class);
    private final ProgramProgressReader reader =
            new ProgramProgressReader(enrollmentRepository, sectionRepository, curriculumFinder,
                    new SubjectApprovalLookup(sectionRepository, mock(SubjectEquivalenceRepository.class)),
                    academicOfferingFinder);
    private final Program program = mock(Program.class);
    private final CurriculumPlan plan = mock(CurriculumPlan.class);
    private final ProgramEnrollment enrollment = mock(ProgramEnrollment.class);

    private final ProgramSubjectView mandatoryOne = subject(1L, "Algebra", 4, null);
    private final ProgramSubjectView mandatoryTwo = subject(2L, "Historia", 6, null);
    private final ProgramSubjectView electiveOne = subject(3L, "Taller", 2, 70L);
    private final ProgramSubjectView electiveTwo = subject(4L, "Seminario", 2, 70L);

    private final Map<List<EnrollmentStatus>, List<SubjectSectionEnrollmentRepository.PrerequisiteStatusRow>> marked = new HashMap<>();

    @BeforeEach
    void setUp() {
        when(enrollmentRepository.findById(ENROLLMENT_ID)).thenReturn(Optional.of(enrollment));
        when(enrollment.getId()).thenReturn(ENROLLMENT_ID);
        when(enrollment.getProgram()).thenReturn(program);
        when(enrollment.getPlan()).thenReturn(plan);
        when(plan.getId()).thenReturn(PLAN_ID);
        when(program.getId()).thenReturn(PROGRAM_ID);
        when(plan.getTotalCreditsRequired()).thenReturn(12);
        when(plan.isUsesCredits()).thenReturn(true);
        when(curriculumFinder.findActiveProgramSubjectsOfPlan(PLAN_ID))
                .thenReturn(List.of(mandatoryOne, mandatoryTwo, electiveOne, electiveTwo));
        when(curriculumFinder.findElectiveGroupRequirements(PROGRAM_ID))
                .thenReturn(List.of(new ElectiveGroupRequirementView(70L, "Optativas", 1, 2)));
        when(sectionRepository.findByProgramEnrollmentId(ENROLLMENT_ID)).thenReturn(List.of());
        when(sectionRepository.existsByProgramEnrollmentIdAndStatusIn(eq(ENROLLMENT_ID), any())).thenReturn(false);
        when(sectionRepository.findPrerequisiteStatusRows(any(), any(), any())).thenReturn(List.of());
    }

    private static ProgramSubjectView subject(Long id, String name, int credits, Long groupId) {
        return new ProgramSubjectView(id, id, name, credits, 1, null, groupId);
    }

    private void markAs(ProgramSubjectView subject, EnrollmentStatus... statuses) {
        markRowAs(subject, statuses[0], statuses);
    }

    private void markRowAs(ProgramSubjectView subject, EnrollmentStatus rowStatus, EnrollmentStatus... statuses) {
        SubjectSectionEnrollmentRepository.PrerequisiteStatusRow row = mock(SubjectSectionEnrollmentRepository.PrerequisiteStatusRow.class);
        when(row.getSubjectId()).thenReturn(subject.subjectId());
        when(row.getProgramEnrollmentId()).thenReturn(ENROLLMENT_ID);
        when(row.getStatus()).thenReturn(rowStatus);
        List<EnrollmentStatus> statusList = List.of(statuses);
        List<SubjectSectionEnrollmentRepository.PrerequisiteStatusRow> rows = marked.computeIfAbsent(statusList, key -> new ArrayList<>());
        rows.add(row);
        when(sectionRepository.findPrerequisiteStatusRows(eq(List.of(ENROLLMENT_ID)), any(), eq(statusList))).thenReturn(rows);
    }

    private void markApprovedWithScore(ProgramSubjectView subject, String score) {
        markRowAs(subject, EnrollmentStatus.APPROVED, EnrollmentStatus.APPROVED);
        List<SubjectSectionEnrollmentRepository.PrerequisiteStatusRow> rows = marked.get(List.of(EnrollmentStatus.APPROVED));
        when(rows.get(rows.size() - 1).getFinalScore()).thenReturn(score == null ? null : Grade.of(new BigDecimal(score)));
    }

    private void markAsCoursed(ProgramSubjectView... subjects) {
        for (int index = 0; index < subjects.length; index++) {
            markRowAs(subjects[index], index == 0 ? EnrollmentStatus.APPROVED : EnrollmentStatus.REGULAR,
                    EnrollmentStatus.APPROVED, EnrollmentStatus.REGULAR, EnrollmentStatus.APPROVAL_PENDING);
        }
    }

    @Test
    void progressWithAllRequirementsMetIsEligibleToComplete() {
        markAs(mandatoryOne, EnrollmentStatus.APPROVED);
        markAs(mandatoryTwo, EnrollmentStatus.APPROVED);
        markAs(electiveOne, EnrollmentStatus.APPROVED);

        ProgramProgressView progress = reader.calculateProgress(ENROLLMENT_ID);

        assertThat(progress.eligibleToComplete()).isTrue();
        assertThat(progress.accumulatedCredits()).isEqualTo(12);
        assertThat(progress.requiredCredits()).isEqualTo(12);
        assertThat(progress.programEnrollmentId()).isEqualTo(ENROLLMENT_ID);
    }

    @Test
    void accumulatedCreditsBelowRequiredBlockCompletion() {
        markAs(mandatoryOne, EnrollmentStatus.APPROVED);
        markAs(mandatoryTwo, EnrollmentStatus.APPROVED);
        markAs(electiveOne, EnrollmentStatus.APPROVED);
        when(plan.getTotalCreditsRequired()).thenReturn(13);

        assertThat(reader.calculateProgress(ENROLLMENT_ID).eligibleToComplete()).isFalse();
    }

    @Test
    void pendingMandatorySubjectsAreListedByNameAndBlockCompletion() {
        markAs(mandatoryOne, EnrollmentStatus.APPROVED);
        markAs(electiveOne, EnrollmentStatus.APPROVED);
        when(plan.getTotalCreditsRequired()).thenReturn(6);

        ProgramProgressView progress = reader.calculateProgress(ENROLLMENT_ID);

        assertThat(progress.pendingMandatorySubjects()).containsExactly("Historia");
        assertThat(progress.eligibleToComplete()).isFalse();
    }

    @Test
    void unmetElectiveGroupBlocksCompletionAndReportsCounts() {
        markAs(mandatoryOne, EnrollmentStatus.APPROVED);
        markAs(mandatoryTwo, EnrollmentStatus.APPROVED);
        when(plan.getTotalCreditsRequired()).thenReturn(10);

        ProgramProgressView progress = reader.calculateProgress(ENROLLMENT_ID);

        assertThat(progress.eligibleToComplete()).isFalse();
        assertThat(progress.electiveGroups()).containsExactly(
                new ElectiveGroupProgressView(70L, "Optativas", 0, 1, 2, false));
    }

    @Test
    void emptyStudyPlanIsNeverEligibleToComplete() {
        when(curriculumFinder.findActiveProgramSubjectsOfPlan(PLAN_ID)).thenReturn(List.of());
        when(curriculumFinder.findElectiveGroupRequirements(PROGRAM_ID)).thenReturn(List.of());
        when(plan.getTotalCreditsRequired()).thenReturn(0);

        assertThat(reader.calculateProgress(ENROLLMENT_ID).eligibleToComplete()).isFalse();
    }

    @Test
    void overallAverageIgnoresApprovedSubjectsWithoutFinalScore() {
        markApprovedWithScore(mandatoryOne, "8.00");
        markApprovedWithScore(mandatoryTwo, "6.00");
        markApprovedWithScore(electiveOne, null);

        assertThat(reader.calculateProgress(ENROLLMENT_ID).overallAverage().value()).isEqualByComparingTo("7.00");
    }

    @Test
    void overallAverageIgnoresScoresOfSubjectsThatWereNotApproved() {
        markApprovedWithScore(mandatoryOne, "8.00");
        SubjectSectionEnrollment failed = mock(SubjectSectionEnrollment.class);
        when(failed.getFinalScore()).thenReturn(Grade.of(new BigDecimal("2.00")));
        when(sectionRepository.findByProgramEnrollmentId(ENROLLMENT_ID)).thenReturn(List.of(failed));

        assertThat(reader.calculateProgress(ENROLLMENT_ID).overallAverage().value()).isEqualByComparingTo("8.00");
    }

    @Test
    void overallAverageIsNullWithoutFinalScores() {
        assertThat(reader.calculateProgress(ENROLLMENT_ID).overallAverage()).isNull();
    }

    @Test
    void progressReportsRegularWhenSomeSubjectIsStillActive() {
        when(sectionRepository.existsByProgramEnrollmentIdAndStatusIn(ENROLLMENT_ID,
                List.of(EnrollmentStatus.ENROLLED, EnrollmentStatus.IN_PROGRESS, EnrollmentStatus.REGULAR, EnrollmentStatus.APPROVAL_PENDING)))
                .thenReturn(true);

        assertThat(reader.calculateProgress(ENROLLMENT_ID).hasActiveCoursework()).isTrue();
        assertThat(reader.hasActiveCoursework(ENROLLMENT_ID)).isTrue();
    }

    @Test
    void listApprovedSubjectsReturnsOnlyApprovedEntries() {
        markAs(mandatoryOne, EnrollmentStatus.APPROVED);
        markAs(mandatoryTwo, EnrollmentStatus.REGULAR);

        assertThat(reader.listApprovedSubjects(ENROLLMENT_ID)).containsExactly(mandatoryOne);
    }

    private void recordOutOfPlanHistory(Long subjectId, String name, EnrollmentStatus status) {
        SubjectSectionEnrollmentRepository.CurriculumProgressRow row = mock(SubjectSectionEnrollmentRepository.CurriculumProgressRow.class);
        when(row.getSubjectId()).thenReturn(subjectId);
        when(row.getStatus()).thenReturn(status);
        when(sectionRepository.findCurriculumProgressRows(ENROLLMENT_ID)).thenReturn(List.of(row));
        when(academicOfferingFinder.findSubject(subjectId)).thenReturn(new SubjectRef(subjectId, name));
    }

    @Test
    void approvedSubjectOutsideCurrentPlanIsListedAsKeptOutOfPlanWithZeroCredits() {
        markAs(mandatoryOne, EnrollmentStatus.APPROVED);
        recordOutOfPlanHistory(99L, "Física", EnrollmentStatus.APPROVED);

        List<ApprovedSubjectView> approved = reader.listApprovedSubjectsWithSource(ENROLLMENT_ID);

        assertThat(approved).extracting(view -> view.subject().subjectId()).containsExactly(1L, 99L);
        ApprovedSubjectView kept = approved.get(1);
        assertThat(kept.keptOutOfPlan()).isTrue();
        assertThat(kept.subject().subjectName()).isEqualTo("Física");
        assertThat(kept.subject().credits()).isZero();
        assertThat(kept.approvalSource()).isEqualTo(ApprovalSource.COURSEWORK);
        assertThat(approved.get(0).keptOutOfPlan()).isFalse();
    }

    @Test
    void notApprovedSubjectOutsideCurrentPlanIsNotListed() {
        recordOutOfPlanHistory(99L, "Física", EnrollmentStatus.REGULAR);

        assertThat(reader.listApprovedSubjectsWithSource(ENROLLMENT_ID)).isEmpty();
    }

    @Test
    void keptOutOfPlanApprovalDoesNotCountForCreditsNorForCompletion() {
        markAs(mandatoryOne, EnrollmentStatus.APPROVED);
        recordOutOfPlanHistory(99L, "Física", EnrollmentStatus.APPROVED);

        ProgramProgressView progress = reader.calculateProgress(ENROLLMENT_ID);

        assertThat(progress.accumulatedCredits()).isEqualTo(4);
        assertThat(progress.eligibleToComplete()).isFalse();
        assertThat(reader.listApprovedSubjects(ENROLLMENT_ID)).containsExactly(mandatoryOne);
    }

    @Test
    void onlyFinalExamsLeftWhenEverythingIsCoursedAndNothingIsRunning() {
        markAsCoursed(mandatoryOne, mandatoryTwo, electiveOne);

        assertThat(reader.hasOnlyFinalExamsLeft(ENROLLMENT_ID)).isTrue();
    }

    @Test
    void onlyFinalExamsLeftWhenTheLastCoursedSubjectIsApprovalPending() {
        markAsCoursed(mandatoryOne, mandatoryTwo);
        markRowAs(electiveOne, EnrollmentStatus.APPROVAL_PENDING, EnrollmentStatus.APPROVED, EnrollmentStatus.REGULAR,
                EnrollmentStatus.APPROVAL_PENDING);

        assertThat(reader.hasOnlyFinalExamsLeft(ENROLLMENT_ID)).isTrue();
    }

    @Test
    void aRowThatIsNeitherRegularNorApprovedDoesNotCountAsCoursed() {
        markAsCoursed(mandatoryOne, mandatoryTwo);
        markRowAs(electiveOne, EnrollmentStatus.FAILED, EnrollmentStatus.APPROVED, EnrollmentStatus.REGULAR,
                EnrollmentStatus.APPROVAL_PENDING);

        assertThat(reader.hasOnlyFinalExamsLeft(ENROLLMENT_ID)).isFalse();
    }

    @Test
    void notOnlyFinalExamsLeftWhileASubjectIsEnrolledOrInProgress() {
        markAsCoursed(mandatoryOne, mandatoryTwo, electiveOne);
        when(sectionRepository.existsByProgramEnrollmentIdAndStatusIn(ENROLLMENT_ID,
                List.of(EnrollmentStatus.ENROLLED, EnrollmentStatus.IN_PROGRESS))).thenReturn(true);

        assertThat(reader.hasOnlyFinalExamsLeft(ENROLLMENT_ID)).isFalse();
    }

    @Test
    void notOnlyFinalExamsLeftWhenAMandatorySubjectWasNeverCoursed() {
        markAsCoursed(mandatoryOne, electiveOne);
        when(plan.getTotalCreditsRequired()).thenReturn(6);

        assertThat(reader.hasOnlyFinalExamsLeft(ENROLLMENT_ID)).isFalse();
    }

    @Test
    void notOnlyFinalExamsLeftWhenCoursedCreditsAreBelowRequired() {
        markAsCoursed(mandatoryOne, mandatoryTwo, electiveOne);
        when(plan.getTotalCreditsRequired()).thenReturn(13);

        assertThat(reader.hasOnlyFinalExamsLeft(ENROLLMENT_ID)).isFalse();
    }

    @Test
    void notOnlyFinalExamsLeftWhenAnElectiveGroupIsUnmet() {
        markAsCoursed(mandatoryOne, mandatoryTwo);
        when(plan.getTotalCreditsRequired()).thenReturn(10);

        assertThat(reader.hasOnlyFinalExamsLeft(ENROLLMENT_ID)).isFalse();
    }

    @Test
    void notOnlyFinalExamsLeftWhenProgramRequiresNoCredits() {
        markAsCoursed(mandatoryOne, mandatoryTwo, electiveOne);
        when(plan.getTotalCreditsRequired()).thenReturn(0);

        assertThat(reader.hasOnlyFinalExamsLeft(ENROLLMENT_ID)).isFalse();
    }

    @Test
    void planWithoutCreditsIsEligibleToCompleteWhenMandatoryAndElectiveGroupsAreApproved() {
        when(plan.isUsesCredits()).thenReturn(false);
        when(plan.getTotalCreditsRequired()).thenReturn(0);
        markAs(mandatoryOne, EnrollmentStatus.APPROVED);
        markAs(mandatoryTwo, EnrollmentStatus.APPROVED);
        markAs(electiveOne, EnrollmentStatus.APPROVED);

        ProgramProgressView progress = reader.calculateProgress(ENROLLMENT_ID);

        assertThat(progress.eligibleToComplete()).isTrue();
        assertThat(progress.usesCredits()).isFalse();
    }

    @Test
    void planWithoutCreditsIsNotEligibleToCompleteWhileAMandatorySubjectIsPending() {
        when(plan.isUsesCredits()).thenReturn(false);
        when(plan.getTotalCreditsRequired()).thenReturn(0);
        markAs(mandatoryOne, EnrollmentStatus.APPROVED);
        markAs(electiveOne, EnrollmentStatus.APPROVED);

        assertThat(reader.calculateProgress(ENROLLMENT_ID).eligibleToComplete()).isFalse();
    }

    @Test
    void planWithCreditsKeepsTheCreditsRuleWhenSubjectsAreApproved() {
        when(plan.getTotalCreditsRequired()).thenReturn(13);
        markAs(mandatoryOne, EnrollmentStatus.APPROVED);
        markAs(mandatoryTwo, EnrollmentStatus.APPROVED);
        markAs(electiveOne, EnrollmentStatus.APPROVED);

        ProgramProgressView progress = reader.calculateProgress(ENROLLMENT_ID);

        assertThat(progress.usesCredits()).isTrue();
        assertThat(progress.eligibleToComplete()).isFalse();
    }

    @Test
    void planWithoutCreditsHasOnlyFinalExamsLeftWhenEverythingIsCoursed() {
        when(plan.isUsesCredits()).thenReturn(false);
        when(plan.getTotalCreditsRequired()).thenReturn(0);
        markAsCoursed(mandatoryOne, mandatoryTwo, electiveOne);

        assertThat(reader.hasOnlyFinalExamsLeft(ENROLLMENT_ID)).isTrue();
    }

    @Test
    void planWithoutCreditsDoesNotHaveOnlyFinalExamsLeftWhenAMandatorySubjectWasNeverCoursed() {
        when(plan.isUsesCredits()).thenReturn(false);
        when(plan.getTotalCreditsRequired()).thenReturn(0);
        markAsCoursed(mandatoryOne, electiveOne);

        assertThat(reader.hasOnlyFinalExamsLeft(ENROLLMENT_ID)).isFalse();
    }

    @Test
    void notOnlyFinalExamsLeftWhenStudyPlanIsEmpty() {
        when(curriculumFinder.findActiveProgramSubjectsOfPlan(PLAN_ID)).thenReturn(List.of());

        assertThat(reader.hasOnlyFinalExamsLeft(ENROLLMENT_ID)).isFalse();
    }

    @Test
    void unknownEnrollmentThrowsNotFound() {
        when(enrollmentRepository.findById(77L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> reader.calculateProgress(77L)).isInstanceOf(ProgramEnrollmentNotFoundException.class);
        assertThatThrownBy(() -> reader.listApprovedSubjects(77L)).isInstanceOf(ProgramEnrollmentNotFoundException.class);
        assertThatThrownBy(() -> reader.hasOnlyFinalExamsLeft(77L)).isInstanceOf(ProgramEnrollmentNotFoundException.class);
    }

    private static ProgramSubjectView excludedFromGraduation(ProgramSubjectView view) {
        return new ProgramSubjectView(view.id(), view.subjectId(), view.subjectName(), view.credits(), view.curricularYear(),
                view.curricularTerm(), view.electiveGroupId(), true, view.excludedFromAverage());
    }

    private static ProgramSubjectView excludedFromAverage(ProgramSubjectView view) {
        return new ProgramSubjectView(view.id(), view.subjectId(), view.subjectName(), view.credits(), view.curricularYear(),
                view.curricularTerm(), view.electiveGroupId(), view.excludedFromGraduation(), true);
    }

    private void planIs(ProgramSubjectView... views) {
        when(curriculumFinder.findActiveProgramSubjectsOfPlan(PLAN_ID)).thenReturn(List.of(views));
    }

    @Test
    void givenPendingMandatoryExcludedFromGraduation_whenProgress_thenItDoesNotBlockNorAppearsAsPending() {
        ProgramSubjectView excluded = excludedFromGraduation(mandatoryTwo);
        planIs(mandatoryOne, excluded, electiveOne, electiveTwo);
        markAs(mandatoryOne, EnrollmentStatus.APPROVED);
        markAs(electiveOne, EnrollmentStatus.APPROVED);
        when(plan.getTotalCreditsRequired()).thenReturn(6);

        ProgramProgressView progress = reader.calculateProgress(ENROLLMENT_ID);

        assertThat(progress.pendingMandatorySubjects()).isEmpty();
        assertThat(progress.eligibleToComplete()).isTrue();
    }

    @Test
    void givenApprovedSubjectExcludedFromGraduation_whenProgress_thenItsCreditsDoNotSum() {
        ProgramSubjectView excluded = excludedFromGraduation(mandatoryTwo);
        planIs(mandatoryOne, excluded, electiveOne, electiveTwo);
        markAs(mandatoryOne, EnrollmentStatus.APPROVED);
        markAs(excluded, EnrollmentStatus.APPROVED);
        markAs(electiveOne, EnrollmentStatus.APPROVED);

        ProgramProgressView progress = reader.calculateProgress(ENROLLMENT_ID);

        assertThat(progress.accumulatedCredits()).isEqualTo(6);
        assertThat(progress.eligibleToComplete()).isFalse();
    }

    @Test
    void givenEveryMandatorySubjectApproved_whenNoneExcluded_thenBehaviorIsUnchanged() {
        markAs(mandatoryOne, EnrollmentStatus.APPROVED);
        markAs(mandatoryTwo, EnrollmentStatus.APPROVED);
        markAs(electiveOne, EnrollmentStatus.APPROVED);

        assertThat(reader.calculateProgress(ENROLLMENT_ID).eligibleToComplete()).isTrue();
    }

    @Test
    void givenSubjectExcludedFromAverage_whenProgress_thenItsScoreLeavesTheAverageButItStaysApproved() {
        ProgramSubjectView excluded = excludedFromAverage(mandatoryTwo);
        planIs(mandatoryOne, excluded, electiveOne, electiveTwo);
        markApprovedWithScore(mandatoryOne, "8.00");
        markApprovedWithScore(excluded, "2.00");

        ProgramProgressView progress = reader.calculateProgress(ENROLLMENT_ID);

        assertThat(progress.overallAverage().value()).isEqualByComparingTo("8.00");
        assertThat(progress.accumulatedCredits()).isEqualTo(10);
    }

    @Test
    void givenPendingMandatoryExcludedFromGraduation_whenOnlyFinalExamsLeft_thenItIsIgnored() {
        ProgramSubjectView excluded = excludedFromGraduation(mandatoryTwo);
        planIs(mandatoryOne, excluded, electiveOne, electiveTwo);
        markAsCoursed(mandatoryOne, electiveOne);
        when(plan.getTotalCreditsRequired()).thenReturn(6);

        assertThat(reader.hasOnlyFinalExamsLeft(ENROLLMENT_ID)).isTrue();
    }

    @Test
    void givenApprovedSubjectExcludedFromGraduation_whenListApproved_thenItIsOmittedFromTheTranscript() {
        ProgramSubjectView excluded = excludedFromGraduation(mandatoryTwo);
        planIs(mandatoryOne, excluded);
        markAs(mandatoryOne, EnrollmentStatus.APPROVED);
        markAs(excluded, EnrollmentStatus.APPROVED);

        assertThat(reader.listApprovedSubjectsWithSource(ENROLLMENT_ID)).extracting(view -> view.subject().subjectId())
                .containsExactly(mandatoryOne.subjectId());
    }

    @Test
    void givenApprovedSubjectExcludedFromAverage_whenListApproved_thenItStaysListedAndFlagged() {
        ProgramSubjectView excluded = excludedFromAverage(mandatoryTwo);
        planIs(mandatoryOne, excluded);
        markAs(mandatoryOne, EnrollmentStatus.APPROVED);
        markAs(excluded, EnrollmentStatus.APPROVED);

        assertThat(reader.listApprovedSubjectsWithSource(ENROLLMENT_ID)).extracting(view -> view.subject().excludedFromAverage())
                .containsExactlyInAnyOrder(false, true);
    }
}

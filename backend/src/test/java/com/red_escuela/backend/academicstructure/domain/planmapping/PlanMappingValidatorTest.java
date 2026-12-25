package com.red_escuela.backend.academicstructure.domain.planmapping;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.groups.Tuple.tuple;

import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import com.red_escuela.backend.academicstructure.domain.RequirementType;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectCategory;
import com.red_escuela.backend.academicstructure.entity.SubjectStatus;
import com.red_escuela.backend.shared.domain.Grade;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PlanMappingValidatorTest {

    private static final long MATH_1 = 1L;
    private static final long MATH_2 = 2L;
    private static final long ANATOMY = 3L;
    private static final long BIOLOGY = 4L;
    private static final long ETHICS = 5L;

    private static PlanSubjectEntry entry(long subjectId, String name, int credits, PlanPrerequisite... prerequisites) {
        return new PlanSubjectEntry(subjectId, name, SubjectStatus.ACTIVE, credits, 1, CurricularTerm.FIRST,
                null, ProgramSubjectCategory.MANDATORY, List.of(prerequisites), List.of(), null);
    }

    private static PlanPrerequisite approved(long subjectId) {
        return new PlanPrerequisite(subjectId, RequirementType.APPROVED, null);
    }

    private static PlanMappingFacts facts(List<PlanSubjectEntry> from, List<PlanSubjectEntry> to, List<PlanMappingRow> rows,
                                          Map<Long, Integer> approvals, int requiredCredits) {
        Map<Long, SubjectActivity> activity = new HashMap<>();
        approvals.forEach((subjectId, students) -> activity.put(subjectId, new SubjectActivity(students, 0)));
        return PlanMappingFacts.of(from, to, rows, activity, PlanCredits.of(3, requiredCredits, to));
    }

    private static List<PlanMappingIssueCode> codes(List<PlanMappingIssue> issues) {
        return issues.stream().map(PlanMappingIssue::code).toList();
    }

    @Test
    void identicalPlansMappedAsSameArePublishableWithoutWarnings() {
        List<PlanSubjectEntry> subjects = List.of(entry(MATH_1, "Matemática 1", 10), entry(MATH_2, "Matemática 2", 10));

        PlanMappingValidation validation = PlanMappingValidator.validate(facts(subjects, subjects,
                List.of(PlanMappingRow.same(MATH_1), PlanMappingRow.same(MATH_2)), Map.of(), 20));

        assertThat(validation.publishable()).isTrue();
        assertThat(validation.warnings()).isEmpty();
    }

    @Test
    void everyOldAndNewSubjectNeedsARow() {
        PlanMappingValidation validation = PlanMappingValidator.validate(facts(
                List.of(entry(MATH_1, "Matemática 1", 10), entry(ANATOMY, "Anatomía", 10)),
                List.of(entry(MATH_1, "Matemática 1", 10), entry(BIOLOGY, "Biología", 10)),
                List.of(PlanMappingRow.same(MATH_1)), Map.of(), 20));

        assertThat(validation.publishable()).isFalse();
        assertThat(validation.errors()).extracting(PlanMappingIssue::code, PlanMappingIssue::subjectId)
                .containsExactly(
                        tuple(PlanMappingIssueCode.FROM_SUBJECT_UNMAPPED, ANATOMY),
                        tuple(PlanMappingIssueCode.TO_SUBJECT_UNMAPPED, BIOLOGY));
    }

    @Test
    void approvedSubjectWithoutDefinedDestinationBlocksPublication() {
        List<PlanSubjectEntry> from = List.of(entry(ANATOMY, "Anatomía", 10));
        List<PlanSubjectEntry> to = List.of(entry(BIOLOGY, "Biología", 10));

        PlanMappingValidation validation = PlanMappingValidator.validate(facts(from, to,
                List.of(PlanMappingRow.proposedRemoval(ANATOMY), PlanMappingRow.proposedAddition(BIOLOGY)),
                Map.of(ANATOMY, 4), 10));

        assertThat(codes(validation.errors())).containsExactly(PlanMappingIssueCode.APPROVED_SUBJECT_UNCONFIRMED);
        assertThat(validation.errors().getFirst().message()).contains("Anatomía").contains("la aprobaron 4 alumnos")
                .contains("se conserva en el historial y no cuenta para el plan nuevo");
    }

    @Test
    void removedApprovedSubjectIsPublishableOnceConfirmed() {
        List<PlanSubjectEntry> from = List.of(entry(ANATOMY, "Anatomía", 10));
        List<PlanSubjectEntry> to = List.of(entry(BIOLOGY, "Biología", 10));
        PlanMappingRow confirmedRemoval = new PlanMappingRow(ANATOMY, null, PlanMappingKind.REMOVED, false, null, false, null,
                "Se conserva en el historial y no cuenta");

        PlanMappingValidation validation = PlanMappingValidator.validate(facts(from, to,
                List.of(confirmedRemoval, PlanMappingRow.proposedAddition(BIOLOGY)), Map.of(ANATOMY, 4), 10));

        assertThat(validation.publishable()).isTrue();
    }

    @Test
    void aRowPointingOutsideThePlansIsAnError() {
        List<PlanSubjectEntry> subjects = List.of(entry(MATH_1, "Matemática 1", 10));

        PlanMappingValidation validation = PlanMappingValidator.validate(facts(subjects, subjects,
                List.of(PlanMappingRow.same(MATH_1), PlanMappingRow.proposedRemoval(ETHICS),
                        PlanMappingRow.proposedAddition(BIOLOGY)), Map.of(), 10));

        assertThat(codes(validation.errors())).containsExactly(PlanMappingIssueCode.SUBJECT_OUTSIDE_FROM_PLAN,
                PlanMappingIssueCode.SUBJECT_OUTSIDE_TO_PLAN);
    }

    @Test
    void aSubjectCannotBeRemovedAndMappedAtTheSameTime() {
        List<PlanSubjectEntry> from = List.of(entry(ANATOMY, "Anatomía", 10));
        List<PlanSubjectEntry> to = List.of(entry(BIOLOGY, "Biología", 10));
        PlanMappingRow replaced = new PlanMappingRow(ANATOMY, BIOLOGY, PlanMappingKind.REPLACED, false, true, false, null, null);

        PlanMappingValidation validation = PlanMappingValidator.validate(facts(from, to,
                List.of(replaced, PlanMappingRow.proposedRemoval(ANATOMY), PlanMappingRow.proposedAddition(BIOLOGY)),
                Map.of(), 10));

        assertThat(codes(validation.errors())).containsExactly(PlanMappingIssueCode.REMOVED_SUBJECT_ALSO_MAPPED,
                PlanMappingIssueCode.ADDED_SUBJECT_ALSO_MAPPED);
    }

    @Test
    void insufficientCreditsBlockPublicationAndSayHowManyAreMissing() {
        List<PlanSubjectEntry> subjects = List.of(entry(MATH_1, "Matemática 1", 180));

        PlanMappingValidation validation = PlanMappingValidator.validate(facts(subjects, subjects,
                List.of(PlanMappingRow.same(MATH_1)), Map.of(), 200));

        assertThat(codes(validation.errors())).containsExactly(PlanMappingIssueCode.CREDITS_INSUFFICIENT);
        assertThat(validation.errors().getFirst().message()).contains("180").contains("200").contains("faltan 20");
    }

    @Test
    void planWithoutCreditsIgnoresMissingCreditsWhenValidating() {
        List<PlanSubjectEntry> subjects = List.of(entry(MATH_1, "Matemática 1", 0));

        PlanMappingValidation validation = PlanMappingValidator.validate(PlanMappingFacts.of(subjects, subjects,
                List.of(PlanMappingRow.same(MATH_1)), Map.of(), PlanCredits.of(3, null, false, subjects)));

        assertThat(codes(validation.errors())).isEmpty();
    }

    @Test
    void planWithCreditsStillReportsInsufficientCreditsWhenValidating() {
        List<PlanSubjectEntry> subjects = List.of(entry(MATH_1, "Matemática 1", 0));

        PlanMappingValidation validation = PlanMappingValidator.validate(PlanMappingFacts.of(subjects, subjects,
                List.of(PlanMappingRow.same(MATH_1)), Map.of(), PlanCredits.of(3, 10, true, subjects)));

        assertThat(codes(validation.errors())).containsExactly(PlanMappingIssueCode.CREDITS_INSUFFICIENT);
    }

    @Test
    void undefinedTotalsBlockPublication() {
        List<PlanSubjectEntry> subjects = List.of(entry(MATH_1, "Matemática 1", 10));

        PlanMappingValidation validation = PlanMappingValidator.validate(PlanMappingFacts.of(subjects, subjects,
                List.of(PlanMappingRow.same(MATH_1)), Map.of(), PlanCredits.of(null, 0, subjects)));

        assertThat(codes(validation.errors())).containsExactly(PlanMappingIssueCode.TOTALS_UNDEFINED);
    }

    @Test
    void aNewPrerequisiteBetweenSameSubjectsIsListedAsAWarning() {
        List<PlanSubjectEntry> from = List.of(entry(MATH_1, "Matemática 1", 10), entry(MATH_2, "Matemática 2", 10));
        List<PlanSubjectEntry> to = List.of(entry(MATH_1, "Matemática 1", 10),
                entry(MATH_2, "Matemática 2", 10, approved(MATH_1)));

        PlanMappingValidation validation = PlanMappingValidator.validate(facts(from, to,
                List.of(PlanMappingRow.same(MATH_1), PlanMappingRow.same(MATH_2)), Map.of(), 20));

        assertThat(validation.publishable()).isTrue();
        assertThat(codes(validation.warnings())).containsExactly(PlanMappingIssueCode.PREREQUISITE_ADDED);
        assertThat(validation.warnings().getFirst().message())
                .isEqualTo("«Matemática 2» ahora exige «Matemática 1» aprobada.");
    }

    @Test
    void removedAndRegradedPrerequisitesAreListedThroughTheMapping() {
        Grade six = Grade.of(new BigDecimal("6"));
        Grade seven = Grade.of(new BigDecimal("7"));
        List<PlanSubjectEntry> from = List.of(entry(ANATOMY, "Anatomía", 10), entry(MATH_1, "Matemática 1", 10),
                entry(MATH_2, "Matemática 2", 10, new PlanPrerequisite(ANATOMY, RequirementType.APPROVED, six),
                        approved(MATH_1)));
        List<PlanSubjectEntry> to = List.of(entry(BIOLOGY, "Biología", 10), entry(MATH_1, "Matemática 1", 10),
                entry(MATH_2, "Matemática 2", 10, new PlanPrerequisite(BIOLOGY, RequirementType.APPROVED, seven)));
        PlanMappingRow equivalent = new PlanMappingRow(ANATOMY, BIOLOGY, PlanMappingKind.EQUIVALENT, false, null, true, null, null);

        PlanMappingValidation validation = PlanMappingValidator.validate(facts(from, to,
                List.of(equivalent, PlanMappingRow.same(MATH_1), PlanMappingRow.same(MATH_2)), Map.of(), 30));

        assertThat(codes(validation.warnings())).containsExactlyInAnyOrder(
                PlanMappingIssueCode.PREREQUISITE_MIN_GRADE_CHANGED, PlanMappingIssueCode.PREREQUISITE_REMOVED);
    }

    @Test
    void aPrerequisiteOnAnAddedSubjectIsAWarning() {
        List<PlanSubjectEntry> from = List.of(entry(MATH_1, "Matemática 1", 10));
        List<PlanSubjectEntry> to = List.of(entry(MATH_1, "Matemática 1", 10, approved(ETHICS)), entry(ETHICS, "Ética", 10));

        PlanMappingValidation validation = PlanMappingValidator.validate(facts(from, to,
                List.of(PlanMappingRow.same(MATH_1), PlanMappingRow.proposedAddition(ETHICS)), Map.of(), 20));

        assertThat(codes(validation.warnings())).containsExactlyInAnyOrder(
                PlanMappingIssueCode.PREREQUISITE_ADDED, PlanMappingIssueCode.PREREQUISITE_ON_ADDED_SUBJECT);
    }

    private static PlanMappingValidation validateMerge(PlanMappingMergeRule firstRule, PlanMappingMergeRule secondRule) {
        List<PlanSubjectEntry> from = List.of(entry(MATH_1, "Matemática 1", 5), entry(MATH_2, "Matemática 2", 5));
        List<PlanSubjectEntry> to = List.of(entry(BIOLOGY, "Biología", 10));
        PlanMappingRow first = new PlanMappingRow(MATH_1, BIOLOGY, PlanMappingKind.EQUIVALENT, false, null, true, firstRule, null);
        PlanMappingRow second = new PlanMappingRow(MATH_2, BIOLOGY, PlanMappingKind.EQUIVALENT, false, null, true, secondRule, null);
        return PlanMappingValidator.validate(facts(from, to, List.of(first, second), Map.of(), 10));
    }

    @Test
    void mergingTwoSubjectsIntoOneWithTheSameRuleIsPublishable() {
        PlanMappingValidation validation = validateMerge(PlanMappingMergeRule.ALL, PlanMappingMergeRule.ALL);

        assertThat(validation.publishable()).isTrue();
    }

    @Test
    void mergingTwoSubjectsIntoOneWithoutRuleBlocksPublicationOncePerRow() {
        PlanMappingValidation validation = validateMerge(null, null);

        assertThat(validation.errors()).extracting(PlanMappingIssue::code, PlanMappingIssue::subjectId)
                .containsExactly(tuple(PlanMappingIssueCode.MERGE_RULE_MISSING, MATH_1),
                        tuple(PlanMappingIssueCode.MERGE_RULE_MISSING, MATH_2));
    }

    @Test
    void mergingTwoSubjectsIntoOneWithDifferentRulesIsInconsistent() {
        PlanMappingValidation validation = validateMerge(PlanMappingMergeRule.ALL, PlanMappingMergeRule.ANY);

        assertThat(validation.errors()).extracting(PlanMappingIssue::code, PlanMappingIssue::subjectId)
                .containsExactly(tuple(PlanMappingIssueCode.MERGE_RULE_INCONSISTENT, BIOLOGY));
    }

    @Test
    void oneRuleAndOneMissingRuleReportsOnlyTheMissingOne() {
        PlanMappingValidation validation = validateMerge(PlanMappingMergeRule.ANY, null);

        assertThat(validation.errors()).extracting(PlanMappingIssue::code, PlanMappingIssue::subjectId)
                .containsExactly(tuple(PlanMappingIssueCode.MERGE_RULE_MISSING, MATH_2));
    }

    @Test
    void aMergeRuleOnASingleOriginIsUnexpected() {
        List<PlanSubjectEntry> from = List.of(entry(MATH_1, "Matemática 1", 10));
        List<PlanSubjectEntry> to = List.of(entry(BIOLOGY, "Biología", 10));
        PlanMappingRow equivalent = new PlanMappingRow(MATH_1, BIOLOGY, PlanMappingKind.EQUIVALENT, false, null, true,
                PlanMappingMergeRule.ALL, null);

        PlanMappingValidation validation = PlanMappingValidator.validate(facts(from, to, List.of(equivalent), Map.of(), 10));

        assertThat(codes(validation.errors())).containsExactly(PlanMappingIssueCode.MERGE_RULE_UNEXPECTED);
    }

    @Test
    void aReplacedRowThatDoesNotTransferApprovalDoesNotCountAsAMergeOrigin() {
        List<PlanSubjectEntry> from = List.of(entry(MATH_1, "Matemática 1", 5), entry(MATH_2, "Matemática 2", 5));
        List<PlanSubjectEntry> to = List.of(entry(BIOLOGY, "Biología", 10));
        PlanMappingRow equivalent = new PlanMappingRow(MATH_1, BIOLOGY, PlanMappingKind.EQUIVALENT, false, null, true, null, null);
        PlanMappingRow replaced = new PlanMappingRow(MATH_2, BIOLOGY, PlanMappingKind.REPLACED, false, false, false, null, null);

        PlanMappingValidation validation = PlanMappingValidator.validate(facts(from, to, List.of(equivalent, replaced), Map.of(), 10));

        assertThat(validation.publishable()).isTrue();
    }

    @Test
    void aPrerequisiteOnASubjectSplitIntoTwoIsTranslatedToBothDestinations() {
        List<PlanSubjectEntry> from = List.of(entry(ANATOMY, "Anatomía", 5), entry(MATH_2, "Matemática 2", 5, approved(ANATOMY)));
        List<PlanSubjectEntry> to = List.of(entry(BIOLOGY, "Biología", 5), entry(ETHICS, "Ética", 5),
                entry(MATH_2, "Matemática 2", 5, approved(BIOLOGY), approved(ETHICS)));
        PlanMappingRow toBiology = new PlanMappingRow(ANATOMY, BIOLOGY, PlanMappingKind.EQUIVALENT, false, null, true, null, null);
        PlanMappingRow toEthics = new PlanMappingRow(ANATOMY, ETHICS, PlanMappingKind.EQUIVALENT, false, null, true, null, null);

        PlanMappingValidation validation = PlanMappingValidator.validate(facts(from, to,
                List.of(toBiology, toEthics, PlanMappingRow.same(MATH_2)), Map.of(), 15));

        assertThat(validation.warnings()).isEmpty();
    }

    @Test
    void aPrerequisiteAddedOnTheOtherHalfOfASplitIsStillListed() {
        List<PlanSubjectEntry> from = List.of(entry(ANATOMY, "Anatomía", 5), entry(MATH_2, "Matemática 2", 5, approved(ANATOMY)));
        List<PlanSubjectEntry> to = List.of(entry(BIOLOGY, "Biología", 5), entry(ETHICS, "Ética", 5),
                entry(MATH_2, "Matemática 2", 5, approved(BIOLOGY)));
        PlanMappingRow toBiology = new PlanMappingRow(ANATOMY, BIOLOGY, PlanMappingKind.EQUIVALENT, false, null, true, null, null);
        PlanMappingRow toEthics = new PlanMappingRow(ANATOMY, ETHICS, PlanMappingKind.EQUIVALENT, false, null, true, null, null);

        PlanMappingValidation validation = PlanMappingValidator.validate(facts(from, to,
                List.of(toBiology, toEthics, PlanMappingRow.same(MATH_2)), Map.of(), 15));

        assertThat(codes(validation.warnings())).containsExactly(PlanMappingIssueCode.PREREQUISITE_REMOVED);
    }

    @Test
    void prerequisitesAreComparedForAReplacedRowThatTransfersApproval() {
        List<PlanSubjectEntry> from = List.of(entry(MATH_1, "Matemática 1", 5),
                entry(ANATOMY, "Anatomía", 5, approved(MATH_1)));
        List<PlanSubjectEntry> to = List.of(entry(MATH_1, "Matemática 1", 5), entry(BIOLOGY, "Biología", 5));
        PlanMappingRow replaced = new PlanMappingRow(ANATOMY, BIOLOGY, PlanMappingKind.REPLACED, false, true, false, null, null);

        PlanMappingValidation validation = PlanMappingValidator.validate(facts(from, to,
                List.of(PlanMappingRow.same(MATH_1), replaced), Map.of(), 10));

        assertThat(codes(validation.warnings())).containsExactly(PlanMappingIssueCode.PREREQUISITE_REMOVED);
    }

    @Test
    void prerequisitesAreNotComparedForAReplacedRowThatDoesNotTransferApproval() {
        List<PlanSubjectEntry> from = List.of(entry(MATH_1, "Matemática 1", 5),
                entry(ANATOMY, "Anatomía", 5, approved(MATH_1)));
        List<PlanSubjectEntry> to = List.of(entry(MATH_1, "Matemática 1", 5), entry(BIOLOGY, "Biología", 5));
        PlanMappingRow replaced = new PlanMappingRow(ANATOMY, BIOLOGY, PlanMappingKind.REPLACED, false, false, false, null, null);

        PlanMappingValidation validation = PlanMappingValidator.validate(facts(from, to,
                List.of(PlanMappingRow.same(MATH_1), replaced), Map.of(), 10));

        assertThat(validation.warnings()).isEmpty();
    }

    @Test
    void aPrerequisiteOnARemovedSubjectIsReportedAsDropped() {
        List<PlanSubjectEntry> from = List.of(entry(ANATOMY, "Anatomía", 5), entry(MATH_2, "Matemática 2", 5, approved(ANATOMY)));
        List<PlanSubjectEntry> to = List.of(entry(MATH_2, "Matemática 2", 5));
        PlanMappingRow confirmedRemoval = new PlanMappingRow(ANATOMY, null, PlanMappingKind.REMOVED, false, null, false, null, null);

        PlanMappingValidation validation = PlanMappingValidator.validate(facts(from, to,
                List.of(confirmedRemoval, PlanMappingRow.same(MATH_2)), Map.of(), 5));

        assertThat(validation.warnings()).extracting(PlanMappingIssue::code, PlanMappingIssue::subjectId)
                .containsExactly(tuple(PlanMappingIssueCode.PREREQUISITE_DROPPED, MATH_2));
        assertThat(validation.warnings().getFirst().message()).contains("Matemática 2").contains("Anatomía");
    }

    @Test
    void aSubjectRemovedAndAddedAtTheSameTimeIsAnError() {
        List<PlanSubjectEntry> subjects = List.of(entry(MATH_1, "Matemática 1", 10));
        PlanMappingRow confirmedRemoval = new PlanMappingRow(MATH_1, null, PlanMappingKind.REMOVED, false, null, false, null, null);

        PlanMappingValidation validation = PlanMappingValidator.validate(facts(subjects, subjects,
                List.of(confirmedRemoval, PlanMappingRow.proposedAddition(MATH_1)), Map.of(), 10));

        assertThat(validation.errors()).extracting(PlanMappingIssue::code, PlanMappingIssue::subjectId)
                .containsExactly(tuple(PlanMappingIssueCode.SUBJECT_REMOVED_AND_ADDED, MATH_1));
    }

    @Test
    void identicalRowsAreReportedOnceAsDuplicates() {
        List<PlanSubjectEntry> subjects = List.of(entry(MATH_1, "Matemática 1", 10));

        PlanMappingValidation validation = PlanMappingValidator.validate(facts(subjects, subjects,
                List.of(PlanMappingRow.same(MATH_1), PlanMappingRow.same(MATH_1), PlanMappingRow.same(MATH_1)), Map.of(), 10));

        assertThat(validation.errors()).extracting(PlanMappingIssue::code, PlanMappingIssue::subjectId)
                .containsExactly(tuple(PlanMappingIssueCode.DUPLICATE_ROW, MATH_1));
    }

    @Test
    void rowsWithTheSameOriginButDifferentDestinationsAreNotDuplicates() {
        List<PlanSubjectEntry> from = List.of(entry(ANATOMY, "Anatomía", 5));
        List<PlanSubjectEntry> to = List.of(entry(BIOLOGY, "Biología", 5), entry(ETHICS, "Ética", 5));
        PlanMappingRow toBiology = new PlanMappingRow(ANATOMY, BIOLOGY, PlanMappingKind.EQUIVALENT, false, null, true, null, null);
        PlanMappingRow toEthics = new PlanMappingRow(ANATOMY, ETHICS, PlanMappingKind.EQUIVALENT, false, null, true, null, null);

        PlanMappingValidation validation = PlanMappingValidator.validate(facts(from, to, List.of(toBiology, toEthics), Map.of(), 10));

        assertThat(validation.publishable()).isTrue();
    }

    @Test
    void studentsWithRegularityOrCurrentlyAttendingAlsoRequireConfirmation() {
        List<PlanSubjectEntry> from = List.of(entry(ANATOMY, "Anatomía", 10));
        List<PlanSubjectEntry> to = List.of(entry(BIOLOGY, "Biología", 10));
        PlanMappingFacts facts = PlanMappingFacts.of(from, to,
                List.of(PlanMappingRow.proposedRemoval(ANATOMY), PlanMappingRow.proposedAddition(BIOLOGY)),
                Map.of(ANATOMY, new SubjectActivity(0, 3)), PlanCredits.of(3, 10, to));

        PlanMappingValidation validation = PlanMappingValidator.validate(facts);

        assertThat(codes(validation.errors())).containsExactly(PlanMappingIssueCode.APPROVED_SUBJECT_UNCONFIRMED);
        assertThat(validation.errors().getFirst().message()).contains("la tienen regular o la cursan 3 alumnos")
                .doesNotContain("la aprobaron");
    }
}

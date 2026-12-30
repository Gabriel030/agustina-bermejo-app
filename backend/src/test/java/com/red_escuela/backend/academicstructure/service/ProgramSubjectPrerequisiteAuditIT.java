package com.red_escuela.backend.academicstructure.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.RequesterAuthentication;
import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import com.red_escuela.backend.academicstructure.domain.RequirementType;
import com.red_escuela.backend.academicstructure.domain.planmapping.PlanMappingRow;
import com.red_escuela.backend.academicstructure.domain.prerequisite.PrerequisiteHistoryAction;
import com.red_escuela.backend.academicstructure.domain.prerequisite.PrerequisiteRejectionReason;
import com.red_escuela.backend.academicstructure.domain.prerequisite.PrerequisiteRelationKind;
import com.red_escuela.backend.academicstructure.dto.AddCorequisiteRequest;
import com.red_escuela.backend.academicstructure.dto.AddPrerequisiteRequest;
import com.red_escuela.backend.academicstructure.dto.AddPrerequisitesInBulkRequest;
import com.red_escuela.backend.academicstructure.dto.BulkPrerequisiteResponse;
import com.red_escuela.backend.academicstructure.dto.CreateProgramSubjectRequest;
import com.red_escuela.backend.academicstructure.dto.PrerequisiteHistoryEntryResponse;
import com.red_escuela.backend.academicstructure.dto.PrerequisiteResponse;
import com.red_escuela.backend.academicstructure.dto.UpdatePrerequisiteRequirementsRequest;
import com.red_escuela.backend.academicstructure.dto.PrerequisiteRemovalPreviewResponse;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanMapping;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectCategory;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectCorequisite;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectPrerequisite;
import com.red_escuela.backend.academicstructure.exception.InvalidPrerequisiteException;
import com.red_escuela.backend.academicstructure.entity.SubjectRecurrence;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectPrerequisiteRepository;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.pagination.PageResponse;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ProgramSubjectPrerequisiteAuditIT extends AbstractIntegrationTest {

    @Autowired
    private ProgramSubjectService service;
    @Autowired
    private PrerequisiteBatchCreator batchCreator;
    @Autowired
    private PrerequisiteHistoryReader historyReader;
    @Autowired
    private PrerequisiteRequirementsUpdater requirementsUpdater;
    @Autowired
    private PrerequisiteRemovalImpactReader impactReader;
    @Autowired
    private ProgramSubjectPrerequisiteRepository prerequisiteRepository;
    @Autowired
    private EntityManager entityManager;

    private CycleTestFixtures fixtures;
    private Program program;
    private Person requester;

    @BeforeEach
    void authenticateARequesterAndSeedAProgram() {
        fixtures = new CycleTestFixtures(entityManager);
        program = fixtures.program();
        requester = RequesterAuthentication.authenticateNewRequester(entityManager);
    }

    @AfterEach
    void clearAuthentication() {
        RequesterAuthentication.clear();
    }

    private ProgramSubject mandatory(Integer year, CurricularTerm term) {
        Subject subject = fixtures.subject();
        return service.addSubject(program.getId(), new CreateProgramSubjectRequest(subject.getId(),
                ProgramSubjectCategory.MANDATORY, year, term, 6, SubjectRecurrence.ANNUAL, 1, null));
    }

    private ProgramSubject unplaced() {
        Subject subject = fixtures.subject();
        return service.addSubject(program.getId(), new CreateProgramSubjectRequest(subject.getId(),
                ProgramSubjectCategory.ADDITIONAL_MANDATORY, null, null, 6, SubjectRecurrence.ANNUAL, 1, null));
    }

    private ProgramSubjectPrerequisite requires(ProgramSubject target, ProgramSubject required) {
        return service.addPrerequisite(target.getId(),
                new AddPrerequisiteRequest(required.getId(), RequirementType.APPROVED, null, null, null, null));
    }

    private static AddPrerequisitesInBulkRequest bulkOf(ProgramSubject... required) {
        List<Long> ids = java.util.Arrays.stream(required).map(ProgramSubject::getId).toList();
        return new AddPrerequisitesInBulkRequest(ids, null, RequirementType.APPROVED, null, null, null, null);
    }

    private static AddPrerequisitesInBulkRequest bulkOfYear(int year) {
        return new AddPrerequisitesInBulkRequest(null, year, RequirementType.APPROVED, null, null, null, null);
    }

    @Test
    void addingAPrerequisiteRecordsWhoCreatedItAndWhen() {
        ProgramSubject target = mandatory(2, CurricularTerm.FIRST);
        ProgramSubject required = mandatory(1, CurricularTerm.FIRST);
        LocalDateTime before = LocalDateTime.now().minusMinutes(1);

        requires(target, required);

        List<PrerequisiteHistoryEntryResponse> entries = planHistoryOf(target).items();
        assertThat(entries).hasSize(1);
        PrerequisiteHistoryEntryResponse entry = entries.get(0);
        assertThat(entry.action()).isEqualTo(PrerequisiteHistoryAction.CREATED);
        assertThat(entry.relationKind()).isEqualTo(PrerequisiteRelationKind.PREREQUISITE);
        assertThat(entry.requirementType()).isEqualTo(RequirementType.APPROVED);
        assertThat(entry.actorPersonId()).isEqualTo(requester.getId());
        assertThat(entry.actorName()).isEqualTo("Solicitante " + requester.getLastname());
        assertThat(entry.programSubjectName()).isEqualTo(target.getSubject().getName());
        assertThat(entry.prerequisiteSubjectName()).isEqualTo(required.getSubject().getName());
        assertThat(entry.occurredAt()).isAfter(before);
    }

    @Test
    void removingAPrerequisiteRecordsTheRemovalAndKeepsTheHistoryOfTheCreation() {
        ProgramSubject target = mandatory(2, CurricularTerm.FIRST);
        ProgramSubject required = mandatory(1, CurricularTerm.FIRST);
        ProgramSubjectPrerequisite prerequisite = requires(target, required);

        service.removePrerequisite(prerequisite.getId());

        List<PrerequisiteHistoryEntryResponse> entries = planHistoryOf(target).items();
        assertThat(entries).extracting(PrerequisiteHistoryEntryResponse::action)
                .containsExactly(PrerequisiteHistoryAction.REMOVED, PrerequisiteHistoryAction.CREATED);
        assertThat(entries.get(0).actorPersonId()).isEqualTo(requester.getId());
        assertThat(entries.get(0).prerequisiteSubjectName()).isEqualTo(required.getSubject().getName());
        assertThat(prerequisiteRepository.findByProgramSubjectId(target.getId())).isEmpty();
    }

    @Test
    void addingAndRemovingACorequisiteAreRecordedWithoutRequirementType() {
        ProgramSubject first = mandatory(1, CurricularTerm.FIRST);
        ProgramSubject second = mandatory(1, CurricularTerm.FIRST);

        ProgramSubjectCorequisite corequisite =
                service.addCorequisite(first.getId(), new AddCorequisiteRequest(second.getId()));
        service.removeCorequisite(corequisite.getId());

        List<PrerequisiteHistoryEntryResponse> entries = planHistoryOf(first).items();
        assertThat(entries).extracting(PrerequisiteHistoryEntryResponse::action)
                .containsExactly(PrerequisiteHistoryAction.REMOVED, PrerequisiteHistoryAction.CREATED);
        assertThat(entries).extracting(PrerequisiteHistoryEntryResponse::relationKind)
                .containsOnly(PrerequisiteRelationKind.COREQUISITE);
        assertThat(entries).extracting(PrerequisiteHistoryEntryResponse::requirementType).containsOnlyNulls();
    }

    @Test
    void historyOfASubjectIncludesTheEntriesWhereItIsTheRequiredSubject() {
        ProgramSubject target = mandatory(2, CurricularTerm.FIRST);
        ProgramSubject required = mandatory(1, CurricularTerm.FIRST);
        ProgramSubject unrelated = mandatory(1, CurricularTerm.SECOND);
        requires(target, required);

        assertThat(historyReader.listByProgramSubject(required.getId(), 0, 50).items()).hasSize(1);
        assertThat(historyReader.listByProgramSubject(target.getId(), 0, 50).items()).hasSize(1);
        assertThat(historyReader.listByProgramSubject(unrelated.getId(), 0, 50).items()).isEmpty();
    }

    @Test
    void anActionWithoutAuthenticatedUserIsRecordedWithoutActor() {
        RequesterAuthentication.clear();
        ProgramSubject target = mandatory(2, CurricularTerm.FIRST);
        ProgramSubject required = mandatory(1, CurricularTerm.FIRST);

        requires(target, required);

        PrerequisiteHistoryEntryResponse entry = planHistoryOf(target).items().get(0);
        assertThat(entry.actorPersonId()).isNull();
        assertThat(entry.actorName()).isNull();
    }

    @Test
    void bulkCreationCreatesEveryRequestedPrerequisiteAndRecordsEachOne() {
        ProgramSubject target = mandatory(3, CurricularTerm.FIRST);
        ProgramSubject first = mandatory(1, CurricularTerm.FIRST);
        ProgramSubject second = mandatory(2, CurricularTerm.FIRST);

        BulkPrerequisiteResponse response = batchCreator.create(target.getId(), bulkOf(first, second));

        assertThat(response.created()).extracting(created -> created.prerequisiteProgramSubjectId())
                .containsExactly(first.getId(), second.getId());
        assertThat(response.skipped()).isEmpty();
        assertThat(response.rejected()).isEmpty();
        assertThat(prerequisiteRepository.findByProgramSubjectId(target.getId())).hasSize(2);
        assertThat(planHistoryOf(target).items()).extracting(PrerequisiteHistoryEntryResponse::action)
                .containsOnly(PrerequisiteHistoryAction.CREATED).hasSize(2);
    }

    @Test
    void bulkCreationSkipsExistingPrerequisitesReportsThemAndCreatesTheRest() {
        ProgramSubject target = mandatory(3, CurricularTerm.FIRST);
        ProgramSubject existing = mandatory(1, CurricularTerm.FIRST);
        ProgramSubject fresh = mandatory(2, CurricularTerm.FIRST);
        requires(target, existing);

        BulkPrerequisiteResponse response = batchCreator.create(target.getId(), bulkOf(existing, fresh));

        assertThat(response.skipped()).extracting(skipped -> skipped.prerequisiteProgramSubjectId())
                .containsExactly(existing.getId());
        assertThat(response.created()).extracting(created -> created.prerequisiteProgramSubjectId())
                .containsExactly(fresh.getId());
        assertThat(prerequisiteRepository.findByProgramSubjectId(target.getId())).hasSize(2);
    }

    @Test
    void bulkCreationCountsRepeatedIdsOnce() {
        ProgramSubject target = mandatory(2, CurricularTerm.FIRST);
        ProgramSubject required = mandatory(1, CurricularTerm.FIRST);

        BulkPrerequisiteResponse response = batchCreator.create(target.getId(), bulkOf(required, required));

        assertThat(response.created()).hasSize(1);
        assertThat(response.skipped()).isEmpty();
    }

    @Test
    void bulkCreationWithACycleCreatesNothingAndReportsTheRejectedOne() {
        ProgramSubject target = unplaced();
        ProgramSubject harmless = unplaced();
        ProgramSubject closesCycle = unplaced();
        requires(closesCycle, target);

        BulkPrerequisiteResponse response = batchCreator.create(target.getId(), bulkOf(harmless, closesCycle));

        assertThat(response.created()).isEmpty();
        assertThat(response.rejected()).hasSize(1);
        assertThat(response.rejected().get(0).prerequisiteProgramSubjectId()).isEqualTo(closesCycle.getId());
        assertThat(response.rejected().get(0).reason()).isEqualTo(PrerequisiteRejectionReason.CYCLE);
        assertThat(prerequisiteRepository.findByProgramSubjectId(target.getId())).isEmpty();
        assertThat(planHistoryOf(target).items()).hasSize(1);
    }

    @Test
    void bulkCreationWithAChronologyViolationCreatesNothing() {
        ProgramSubject target = mandatory(2, CurricularTerm.FIRST);
        ProgramSubject earlier = mandatory(1, CurricularTerm.FIRST);
        ProgramSubject sameYear = mandatory(2, CurricularTerm.FIRST);

        BulkPrerequisiteResponse response = batchCreator.create(target.getId(), bulkOf(earlier, sameYear));

        assertThat(response.created()).isEmpty();
        assertThat(response.rejected()).extracting(rejected -> rejected.reason())
                .containsExactly(PrerequisiteRejectionReason.CHRONOLOGY);
        assertThat(prerequisiteRepository.findByProgramSubjectId(target.getId())).isEmpty();
    }

    @Test
    void bulkCreationByYearTakesEveryActiveSubjectOfThatYearAndNoOther() {
        ProgramSubject target = mandatory(3, CurricularTerm.FIRST);
        ProgramSubject firstOfYearOne = mandatory(1, CurricularTerm.FIRST);
        ProgramSubject secondOfYearOne = mandatory(1, CurricularTerm.SECOND);
        ProgramSubject yearTwo = mandatory(2, CurricularTerm.FIRST);

        BulkPrerequisiteResponse response = batchCreator.create(target.getId(), bulkOfYear(1));

        assertThat(response.created()).extracting(created -> created.prerequisiteProgramSubjectId())
                .containsExactlyInAnyOrder(firstOfYearOne.getId(), secondOfYearOne.getId())
                .doesNotContain(yearTwo.getId());
    }

    @Test
    void bulkCreationByTheYearOfTheTargetRejectsTheRestOfThatYear() {
        ProgramSubject target = mandatory(2, CurricularTerm.FIRST);
        mandatory(2, CurricularTerm.FIRST);

        BulkPrerequisiteResponse response = batchCreator.create(target.getId(), bulkOfYear(2));

        assertThat(response.created()).isEmpty();
        assertThat(response.rejected()).extracting(rejected -> rejected.reason())
                .containsExactly(PrerequisiteRejectionReason.CHRONOLOGY);
    }

    @Test
    void bulkCreationNeedsExactlyOneOfSubjectsOrYear() {
        ProgramSubject target = mandatory(2, CurricularTerm.FIRST);
        ProgramSubject required = mandatory(1, CurricularTerm.FIRST);
        AddPrerequisitesInBulkRequest neither =
                new AddPrerequisitesInBulkRequest(null, null, RequirementType.APPROVED, null, null, null, null);
        AddPrerequisitesInBulkRequest both =
                new AddPrerequisitesInBulkRequest(List.of(required.getId()), 1, RequirementType.APPROVED, null, null, null, null);

        assertThatThrownBy(() -> batchCreator.create(target.getId(), neither)).isInstanceOf(InvalidPrerequisiteException.class);
        assertThatThrownBy(() -> batchCreator.create(target.getId(), both)).isInstanceOf(InvalidPrerequisiteException.class);
    }

    @Test
    void removalPreviewListsThePlansOfTheSameProgramThatUseTheCorrelativeThroughAPublishedMapping() {
        ProgramSubject target = mandatory(2, CurricularTerm.FIRST);
        ProgramSubject required = mandatory(1, CurricularTerm.FIRST);
        ProgramSubjectPrerequisite prerequisite = requires(target, required);
        CurriculumPlan secondPlan = secondPlan();
        carryOverWithPrerequisite(secondPlan, target, required);
        publishMapping(target.getPlan().getId(), secondPlan.getId(), target, required);

        PrerequisiteRemovalPreviewResponse preview = impactReader.previewRemoval(prerequisite.getId());

        assertThat(preview.planId()).isEqualTo(target.getPlan().getId());
        assertThat(preview.programSubjectName()).isEqualTo(target.getSubject().getName());
        assertThat(preview.prerequisiteSubjectName()).isEqualTo(required.getSubject().getName());
        assertThat(preview.affectedPlans()).extracting(plan -> plan.planId()).containsExactly(secondPlan.getId());
    }

    @Test
    void removalPreviewFollowsAMappingPublishedInTheOppositeDirection() {
        ProgramSubject target = mandatory(2, CurricularTerm.FIRST);
        ProgramSubject required = mandatory(1, CurricularTerm.FIRST);
        ProgramSubjectPrerequisite prerequisite = requires(target, required);
        CurriculumPlan secondPlan = secondPlan();
        carryOverWithPrerequisite(secondPlan, target, required);
        publishMapping(secondPlan.getId(), target.getPlan().getId(), target, required);

        PrerequisiteRemovalPreviewResponse preview = impactReader.previewRemoval(prerequisite.getId());

        assertThat(preview.affectedPlans()).extracting(plan -> plan.planId()).containsExactly(secondPlan.getId());
    }

    @Test
    void removalPreviewIgnoresAPlanWithoutAPublishedMapping() {
        ProgramSubject target = mandatory(2, CurricularTerm.FIRST);
        ProgramSubject required = mandatory(1, CurricularTerm.FIRST);
        ProgramSubjectPrerequisite prerequisite = requires(target, required);
        CurriculumPlan secondPlan = secondPlan();
        carryOverWithPrerequisite(secondPlan, target, required);

        PrerequisiteRemovalPreviewResponse preview = impactReader.previewRemoval(prerequisite.getId());

        assertThat(preview.affectedPlans()).isEmpty();
    }

    @Test
    void removalPreviewIgnoresAMappingThatIsStillADraft() {
        ProgramSubject target = mandatory(2, CurricularTerm.FIRST);
        ProgramSubject required = mandatory(1, CurricularTerm.FIRST);
        ProgramSubjectPrerequisite prerequisite = requires(target, required);
        CurriculumPlan secondPlan = secondPlan();
        carryOverWithPrerequisite(secondPlan, target, required);
        entityManager.persist(CurriculumPlanMapping.draft(target.getPlan().getId(), secondPlan.getId(), 1,
                List.of(PlanMappingRow.same(target.getSubject().getId()), PlanMappingRow.same(required.getSubject().getId())),
                LocalDateTime.now()));
        entityManager.flush();

        PrerequisiteRemovalPreviewResponse preview = impactReader.previewRemoval(prerequisite.getId());

        assertThat(preview.affectedPlans()).isEmpty();
    }

    @Test
    void removalPreviewIgnoresAMappedPlanThatDoesNotHaveTheCorrelative() {
        ProgramSubject target = mandatory(2, CurricularTerm.FIRST);
        ProgramSubject required = mandatory(1, CurricularTerm.FIRST);
        ProgramSubjectPrerequisite prerequisite = requires(target, required);
        CurriculumPlan secondPlan = secondPlan();
        planEntry(secondPlan, target.getSubject(), 2);
        planEntry(secondPlan, required.getSubject(), 1);
        publishMapping(target.getPlan().getId(), secondPlan.getId(), target, required);

        PrerequisiteRemovalPreviewResponse preview = impactReader.previewRemoval(prerequisite.getId());

        assertThat(preview.affectedPlans()).isEmpty();
    }

    @Test
    void removingAPrerequisiteLeavesTheCorrelativeOfTheOtherPlanUntouched() {
        ProgramSubject target = mandatory(2, CurricularTerm.FIRST);
        ProgramSubject required = mandatory(1, CurricularTerm.FIRST);
        ProgramSubjectPrerequisite prerequisite = requires(target, required);
        CurriculumPlan secondPlan = secondPlan();
        ProgramSubject otherTarget = carryOverWithPrerequisite(secondPlan, target, required);
        publishMapping(target.getPlan().getId(), secondPlan.getId(), target, required);

        service.removePrerequisite(prerequisite.getId());

        assertThat(prerequisiteRepository.findByProgramSubjectId(target.getId())).isEmpty();
        assertThat(prerequisiteRepository.findByProgramSubjectId(otherTarget.getId())).hasSize(1);
    }

    @Test
    void givenRegularizedForCourseAndApprovedForExam_whenCreatedInBulk_thenEachMomentIsStoredAndRecordedInTheHistory() {
        ProgramSubject target = mandatory(2, CurricularTerm.FIRST);
        ProgramSubject required = mandatory(1, CurricularTerm.FIRST);
        AddPrerequisitesInBulkRequest request = new AddPrerequisitesInBulkRequest(
                List.of(required.getId()), null, RequirementType.PASSED_COURSEWORK, RequirementType.APPROVED,
                RequirementType.APPROVED, null, null);

        PrerequisiteResponse created = batchCreator.create(target.getId(), request).created().get(0);

        assertThat(created.requirementType()).isEqualTo(RequirementType.PASSED_COURSEWORK);
        assertThat(created.examRequirementType()).isEqualTo(RequirementType.APPROVED);
        assertThat(created.promotionRequirementType()).isEqualTo(RequirementType.APPROVED);
        PrerequisiteHistoryEntryResponse entry = planHistoryOf(target).items().get(0);
        assertThat(entry.requirementType()).isEqualTo(RequirementType.PASSED_COURSEWORK);
        assertThat(entry.examRequirementType()).isEqualTo(RequirementType.APPROVED);
        assertThat(entry.promotionRequirementType()).isEqualTo(RequirementType.APPROVED);
    }

    @Test
    void givenNoMomentsInTheRequest_whenCreatedInBulk_thenExamAndPromotionDefaultToApproved() {
        ProgramSubject target = mandatory(2, CurricularTerm.FIRST);
        ProgramSubject required = mandatory(1, CurricularTerm.FIRST);

        PrerequisiteResponse created = batchCreator.create(target.getId(), bulkOf(required)).created().get(0);

        assertThat(created.examRequirementType()).isEqualTo(RequirementType.APPROVED);
        assertThat(created.promotionRequirementType()).isEqualTo(RequirementType.APPROVED);
    }

    @Test
    void givenPromotionBelowCourse_whenCreatedInBulk_thenIsRejectedAndNothingIsStored() {
        ProgramSubject target = mandatory(2, CurricularTerm.FIRST);
        ProgramSubject required = mandatory(1, CurricularTerm.FIRST);
        AddPrerequisitesInBulkRequest request = new AddPrerequisitesInBulkRequest(
                List.of(required.getId()), null, RequirementType.APPROVED, RequirementType.APPROVED,
                RequirementType.NOT_REQUIRED, null, null);

        assertThatThrownBy(() -> batchCreator.create(target.getId(), request))
                .isInstanceOf(InvalidPrerequisiteException.class);
        assertThat(prerequisiteRepository.findByProgramSubjectId(target.getId())).isEmpty();
    }

    @Test
    void givenAnExistingPrerequisite_whenMomentsAreUpdated_thenTheyAreStoredAndTheHistoryRecordsWhoUpdatedIt() {
        ProgramSubject target = mandatory(2, CurricularTerm.FIRST);
        ProgramSubject required = mandatory(1, CurricularTerm.FIRST);
        ProgramSubjectPrerequisite prerequisite = requires(target, required);

        PrerequisiteResponse updated = requirementsUpdater.update(prerequisite.getId(),
                new UpdatePrerequisiteRequirementsRequest(
                        RequirementType.PASSED_COURSEWORK, RequirementType.APPROVED, RequirementType.APPROVED));

        assertThat(updated.requirementType()).isEqualTo(RequirementType.PASSED_COURSEWORK);
        assertThat(prerequisiteRepository.findById(prerequisite.getId()).orElseThrow().getRequirementType())
                .isEqualTo(RequirementType.PASSED_COURSEWORK);
        List<PrerequisiteHistoryEntryResponse> entries = planHistoryOf(target).items();
        assertThat(entries).extracting(PrerequisiteHistoryEntryResponse::action)
                .containsExactly(PrerequisiteHistoryAction.UPDATED, PrerequisiteHistoryAction.CREATED);
        assertThat(entries.get(0).requirementType()).isEqualTo(RequirementType.PASSED_COURSEWORK);
        assertThat(entries.get(0).actorPersonId()).isEqualTo(requester.getId());
    }

    @Test
    void givenSameMoments_whenUpdated_thenNoHistoryEntryIsAdded() {
        ProgramSubject target = mandatory(2, CurricularTerm.FIRST);
        ProgramSubject required = mandatory(1, CurricularTerm.FIRST);
        ProgramSubjectPrerequisite prerequisite = requires(target, required);

        requirementsUpdater.update(prerequisite.getId(), new UpdatePrerequisiteRequirementsRequest(
                RequirementType.APPROVED, RequirementType.APPROVED, RequirementType.APPROVED));

        assertThat(planHistoryOf(target).items()).hasSize(1);
    }

    @Test
    void givenPromotionBelowCourse_whenUpdated_thenIsRejectedAndKeepsTheStoredMoments() {
        ProgramSubject target = mandatory(2, CurricularTerm.FIRST);
        ProgramSubject required = mandatory(1, CurricularTerm.FIRST);
        ProgramSubjectPrerequisite prerequisite = requires(target, required);

        assertThatThrownBy(() -> requirementsUpdater.update(prerequisite.getId(),
                new UpdatePrerequisiteRequirementsRequest(
                        RequirementType.APPROVED, RequirementType.APPROVED, RequirementType.NOT_REQUIRED)))
                .isInstanceOf(InvalidPrerequisiteException.class);
        assertThat(prerequisiteRepository.findById(prerequisite.getId()).orElseThrow().getPromotionRequirementType())
                .isEqualTo(RequirementType.APPROVED);
    }

    private PageResponse<PrerequisiteHistoryEntryResponse> planHistoryOf(ProgramSubject subject) {
        return historyReader.listByPlan(subject.getPlan().getId(), 0, 50);
    }

    private CurriculumPlan secondPlan() {
        CurriculumPlan plan = CurriculumPlan.draftVersionOf(program, 2, "Plan v2", LocalDate.of(2027, 3, 1), 3, 0, null);
        entityManager.persist(plan);
        entityManager.flush();
        return plan;
    }

    private ProgramSubject planEntry(CurriculumPlan plan, Subject subject, int year) {
        return service.addSubjectToPlan(plan.getId(), new CreateProgramSubjectRequest(subject.getId(),
                ProgramSubjectCategory.MANDATORY, year, CurricularTerm.FIRST, 6, SubjectRecurrence.ANNUAL, 1, null));
    }

    private ProgramSubject carryOverWithPrerequisite(CurriculumPlan plan, ProgramSubject target, ProgramSubject required) {
        ProgramSubject otherTarget = planEntry(plan, target.getSubject(), 2);
        ProgramSubject otherRequired = planEntry(plan, required.getSubject(), 1);
        requires(otherTarget, otherRequired);
        return otherTarget;
    }

    private void publishMapping(Long fromPlanId, Long toPlanId, ProgramSubject target, ProgramSubject required) {
        LocalDateTime now = LocalDateTime.now();
        CurriculumPlanMapping mapping = CurriculumPlanMapping.draft(fromPlanId, toPlanId, 1,
                List.of(PlanMappingRow.same(target.getSubject().getId()), PlanMappingRow.same(required.getSubject().getId())),
                now);
        Person submitter = RequesterAuthentication.authenticateNewRequester(entityManager);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(String.valueOf(requester.getId()), null, List.of()));
        mapping.submit(submitter.getId(), now);
        mapping.publish(requester.getId(), now, "ok");
        entityManager.persist(mapping);
        entityManager.flush();
    }
}

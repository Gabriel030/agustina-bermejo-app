package com.red_escuela.backend.evaluation.usecase;

import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.evaluation.dto.CreateGradingRuleSetRequest;
import com.red_escuela.backend.evaluation.dto.GradingRuleRequest;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetFilter;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetSummaryResponse;
import com.red_escuela.backend.evaluation.dto.RuleConditionDto;
import com.red_escuela.backend.evaluation.dto.RuleInstanceDto;
import com.red_escuela.backend.evaluation.dto.SaveGradingRuleSetDraftRequest;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetStatus;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetVersionState;
import com.red_escuela.backend.evaluation.exception.GradingRuleSetHasNoDraftException;
import com.red_escuela.backend.evaluation.exception.GradingRuleSetNoUpcomingCycleException;
import com.red_escuela.backend.evaluation.exception.GradingRuleSetNotFoundException;
import com.red_escuela.backend.evaluation.exception.GradingRuleSetRetiredException;
import com.red_escuela.backend.evaluation.exception.GradingRuleSetRevisionMismatchException;
import com.red_escuela.backend.evaluation.rules.ComparisonOperator;
import com.red_escuela.backend.evaluation.rules.Connector;
import com.red_escuela.backend.evaluation.rules.InvalidGradingRuleSetException;
import com.red_escuela.backend.evaluation.rules.RuleInstanceKind;
import com.red_escuela.backend.evaluation.rules.RuleOutcome;
import com.red_escuela.backend.evaluation.usecase.gradingrules.CopyGradingRuleSetUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.CreateGradingRuleSetUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.GetGradingRuleSetUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.ListGradingRuleSetsUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.PublishGradingRuleSetUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.RetireGradingRuleSetUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.SaveGradingRuleSetDraftCommand;
import com.red_escuela.backend.evaluation.usecase.gradingrules.SaveGradingRuleSetDraftUseCase;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.audit.AuditAction;
import com.red_escuela.backend.shared.audit.AuditEntityType;
import com.red_escuela.backend.shared.audit.AuditLogEntry;
import com.red_escuela.backend.shared.audit.AuditLogRepository;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.TermFixtures;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class GradingRuleSetLifecycleIT extends AbstractIntegrationTest {

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private AuditLogRepository auditLogRepository;
    @Autowired
    private ListGradingRuleSetsUseCase listUseCase;
    @Autowired
    private GetGradingRuleSetUseCase getUseCase;
    @Autowired
    private CreateGradingRuleSetUseCase createUseCase;
    @Autowired
    private SaveGradingRuleSetDraftUseCase saveDraftUseCase;
    @Autowired
    private PublishGradingRuleSetUseCase publishUseCase;
    @Autowired
    private CopyGradingRuleSetUseCase copyUseCase;
    @Autowired
    private RetireGradingRuleSetUseCase retireUseCase;

    private long actorId;

    @BeforeEach
    void authenticate() {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Director");
        person.setLastname("Rules");
        person.setDni("30111222");
        person.setUsername("director-rules");
        person.setEmail("director-rules@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        entityManager.persist(person);
        actorId = person.getId();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(String.valueOf(actorId), null, List.of()));
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    private Term persistTerm(String description, LocalDateTime start, StatusType status) {
        Term term = TermFixtures.newTerm();
        term.setYear(start.getYear());
        term.setDescription(description);
        term.setStatus(status);
        term.setStartDate(start);
        entityManager.persist(term);
        return term;
    }

    private static Grade grade(String value) {
        return Grade.of(new BigDecimal(value));
    }

    private static RuleConditionDto examBelow(int number, String threshold) {
        return new RuleConditionDto(new RuleInstanceDto(RuleInstanceKind.EXAM, number), ComparisonOperator.LESS, grade(threshold), null);
    }

    private static List<GradingRuleRequest> failsOrGoesToFinal() {
        GradingRuleRequest fails = new GradingRuleRequest("Parcial desaprobado", Connector.OR, RuleOutcome.FAILED,
                List.of(examBelow(1, "4"), examBelow(2, "4")), List.of());
        GradingRuleRequest otherwise = new GradingRuleRequest("Regular, va a final", Connector.AND, RuleOutcome.GOES_TO_FINAL,
                List.of(), List.of());
        return List.of(fails, otherwise);
    }

    private GradingRuleSetDetailResponse createFromSystemDefault(String name) {
        return createUseCase.createGradingRuleSet(new CreateGradingRuleSetRequest(name, null, true, null));
    }

    private GradingRuleSetDetailResponse saveDraft(GradingRuleSetDetailResponse current, String name, List<GradingRuleRequest> rules) {
        return saveDraftUseCase.saveGradingRuleSetDraft(
                new SaveGradingRuleSetDraftCommand(current.id(), new SaveGradingRuleSetDraftRequest(name, current.revision(), rules)));
    }

    private List<AuditLogEntry> auditOf(Long id) {
        entityManager.flush();
        return auditLogRepository.findAll().stream()
                .filter(entry -> entry.getEntityType() == AuditEntityType.GRADING_RULE_SET && entry.getEntityId().equals(id))
                .toList();
    }

    @Test
    void givenTheSystemDefaultOption_whenCreated_thenTheSetIsADraftWithVersionOneHoldingTheDefaultRules() {
        GradingRuleSetDetailResponse created = createFromSystemDefault("Con final y dos parciales");

        assertThat(created.status()).isEqualTo(GradingRuleSetStatus.DRAFT);
        assertThat(created.publishedVersion()).isNull();
        assertThat(created.draftVersion().number()).isEqualTo(1);
        assertThat(created.draftVersion().state()).isEqualTo(GradingRuleSetVersionState.DRAFT);
        assertThat(created.draftVersion().rules()).extracting("name").containsExactly(
                "Trabajo práctico desaprobado", "Promociona con todos los parciales", "Parcial desaprobado", "Regular, va a final");
        assertThat(created.createdById()).isEqualTo(actorId);
    }

    @Test
    void givenNoSource_whenCreated_thenTheDraftStartsWithoutRules() {
        GradingRuleSetDetailResponse created = createUseCase.createGradingRuleSet(new CreateGradingRuleSetRequest("Desde cero", null, null, null));

        assertThat(created.draftVersion().rules()).isEmpty();
    }

    @Test
    void givenTwoSources_whenCreated_thenIsRejected() {
        assertThatThrownBy(() -> createUseCase.createGradingRuleSet(new CreateGradingRuleSetRequest("Ambiguo", 1L, true, null)))
                .isInstanceOf(InvalidGradingRuleSetException.class);
    }

    @Test
    void givenAnExistingSet_whenCreatedAsACopyOfIt_thenTheCopyHasTheSameRulesAsADraft() {
        GradingRuleSetDetailResponse original = createFromSystemDefault("Original");

        GradingRuleSetDetailResponse copy = createUseCase.createGradingRuleSet(new CreateGradingRuleSetRequest("Derivado", original.id(), null, null));

        assertThat(copy.id()).isNotEqualTo(original.id());
        assertThat(copy.draftVersion().rules()).hasSize(4);
        assertThat(copy.status()).isEqualTo(GradingRuleSetStatus.DRAFT);
    }

    @Test
    void givenADraft_whenTheDraftIsReplaced_thenTheNewRulesAndNameAreStoredAndTheRevisionAdvances() {
        GradingRuleSetDetailResponse created = createFromSystemDefault("Original");

        GradingRuleSetDetailResponse saved = saveDraft(created, "Renombrado", failsOrGoesToFinal());

        assertThat(saved.name()).isEqualTo("Renombrado");
        assertThat(saved.draftVersion().rules()).extracting("name").containsExactly("Parcial desaprobado", "Regular, va a final");
        assertThat(saved.draftVersion().rules().get(0).conditions()).hasSize(2);
        assertThat(saved.revision()).isGreaterThan(created.revision());
        assertThat(getUseCase.getGradingRuleSet(created.id()).draftVersion().rules()).hasSize(2);
    }

    @Test
    void givenAStaleRevision_whenTheDraftIsReplaced_thenIsRejectedAndNothingChanges() {
        GradingRuleSetDetailResponse created = createFromSystemDefault("Original");
        saveDraft(created, "Primero", failsOrGoesToFinal());

        assertThatThrownBy(() -> saveDraft(created, "Segundo", failsOrGoesToFinal()))
                .isInstanceOf(GradingRuleSetRevisionMismatchException.class);
        assertThat(getUseCase.getGradingRuleSet(created.id()).name()).isEqualTo("Primero");
    }

    @Test
    void givenRulesWithoutAnOtherwiseRule_whenTheDraftIsReplaced_thenIsRejected() {
        GradingRuleSetDetailResponse created = createFromSystemDefault("Original");
        List<GradingRuleRequest> withoutOtherwise = failsOrGoesToFinal().subList(0, 1);

        assertThatThrownBy(() -> saveDraft(created, "Original", withoutOtherwise)).isInstanceOf(InvalidGradingRuleSetException.class);
    }

    @Test
    void givenARuleUsingAnInstanceBeyondTheLimits_whenTheDraftIsReplaced_thenIsRejected() {
        GradingRuleSetDetailResponse created = createFromSystemDefault("Original");
        GradingRuleRequest fifthExam = new GradingRuleRequest("Quinto parcial", Connector.AND, RuleOutcome.FAILED,
                List.of(examBelow(5, "4")), List.of());
        GradingRuleRequest otherwise = failsOrGoesToFinal().get(1);

        assertThatThrownBy(() -> saveDraft(created, "Original", List.of(fifthExam, otherwise)))
                .isInstanceOf(InvalidGradingRuleSetException.class);
    }

    @Test
    void givenADraft_whenPublished_thenTheSetIsActiveAndTheVersionIsPublishedWithItsAuthor() {
        GradingRuleSetDetailResponse created = createFromSystemDefault("Original");

        GradingRuleSetDetailResponse published = publishUseCase.publishGradingRuleSet(created.id());

        assertThat(published.status()).isEqualTo(GradingRuleSetStatus.ACTIVE);
        assertThat(published.draftVersion()).isNull();
        assertThat(published.publishedVersion().number()).isEqualTo(1);
        assertThat(published.publishedVersion().state()).isEqualTo(GradingRuleSetVersionState.PUBLISHED);
        assertThat(published.publishedVersion().publishedById()).isEqualTo(actorId);
        assertThat(published.publishedVersion().publishedAt()).isNotNull();
    }

    @Test
    void givenADraftWithoutRules_whenPublished_thenIsRejectedAndTheSetStaysADraft() {
        GradingRuleSetDetailResponse created = createUseCase.createGradingRuleSet(new CreateGradingRuleSetRequest("Vacío", null, null, null));

        assertThatThrownBy(() -> publishUseCase.publishGradingRuleSet(created.id())).isInstanceOf(InvalidGradingRuleSetException.class);
        assertThat(getUseCase.getGradingRuleSet(created.id()).status()).isEqualTo(GradingRuleSetStatus.DRAFT);
    }

    @Test
    void givenAPublishedSetWithoutDraft_whenPublished_thenIsRejected() {
        GradingRuleSetDetailResponse created = createFromSystemDefault("Original");
        publishUseCase.publishGradingRuleSet(created.id());

        assertThatThrownBy(() -> publishUseCase.publishGradingRuleSet(created.id())).isInstanceOf(GradingRuleSetHasNoDraftException.class);
    }

    @Test
    void givenAPublishedSet_whenTheDraftIsReplaced_thenANewDraftWithTheNextNumberLivesNextToThePublishedVersion() {
        GradingRuleSetDetailResponse created = createFromSystemDefault("Original");
        GradingRuleSetDetailResponse published = publishUseCase.publishGradingRuleSet(created.id());

        GradingRuleSetDetailResponse edited = saveDraft(published, "Original", failsOrGoesToFinal());

        assertThat(edited.status()).isEqualTo(GradingRuleSetStatus.ACTIVE);
        assertThat(edited.publishedVersion().number()).isEqualTo(1);
        assertThat(edited.publishedVersion().rules()).hasSize(4);
        assertThat(edited.draftVersion().number()).isEqualTo(2);
        assertThat(edited.draftVersion().rules()).hasSize(2);
    }

    @Test
    void givenAPublishedVersionAndANewDraft_whenThatDraftIsPublished_thenTheNewVersionIsTheCurrentOneAndTheOldOneIsKept() {
        GradingRuleSetDetailResponse created = createFromSystemDefault("Original");
        GradingRuleSetDetailResponse published = publishUseCase.publishGradingRuleSet(created.id());
        GradingRuleSetDetailResponse edited = saveDraft(published, "Original", failsOrGoesToFinal());
        persistTerm("2999-1C", LocalDateTime.of(2999, 3, 1, 0, 0), StatusType.ACTIVE);

        GradingRuleSetDetailResponse republished = publishUseCase.publishGradingRuleSet(edited.id());

        assertThat(republished.publishedVersion().number()).isEqualTo(2);
        assertThat(republished.publishedVersion().rules()).hasSize(2);
        assertThat(republished.draftVersion()).isNull();
        entityManager.flush();
        Long storedVersions = entityManager.createQuery(
                "select count(v) from GradingRuleSetVersionEntity v where v.ruleSet.id = :id", Long.class)
                .setParameter("id", created.id()).getSingleResult();
        assertThat(storedVersions).isEqualTo(2L);
    }

    @Test
    void givenTheFirstPublication_whenPublished_thenTheVersionIsInForceFromAlways() {
        GradingRuleSetDetailResponse created = createFromSystemDefault("Original");

        GradingRuleSetDetailResponse published = publishUseCase.publishGradingRuleSet(created.id());

        assertThat(published.publishedVersion().validFromCycleId()).isNull();
    }

    @Test
    void givenAPublishedSetAndSeveralTerms_whenANewVersionIsPublished_thenItRulesFromTheNearestUpcomingActiveTerm() {
        GradingRuleSetDetailResponse created = createFromSystemDefault("Original");
        GradingRuleSetDetailResponse published = publishUseCase.publishGradingRuleSet(created.id());
        GradingRuleSetDetailResponse edited = saveDraft(published, "Original", failsOrGoesToFinal());
        persistTerm("2000-1C", LocalDateTime.of(2000, 3, 1, 0, 0), StatusType.ACTIVE);
        persistTerm("2998-1C", LocalDateTime.of(2998, 3, 1, 0, 0), StatusType.INACTIVE);
        Term nearest = persistTerm("2999-1C", LocalDateTime.of(2999, 3, 1, 0, 0), StatusType.ACTIVE);
        persistTerm("2999-2C", LocalDateTime.of(2999, 8, 1, 0, 0), StatusType.ACTIVE);

        GradingRuleSetDetailResponse republished = publishUseCase.publishGradingRuleSet(edited.id());

        assertThat(republished.publishedVersion().validFromCycleId()).isEqualTo(nearest.getId());
    }

    @Test
    void givenAPublishedSetAndNoUpcomingTerm_whenANewVersionIsPublished_thenIsRejectedAndTheDraftIsKept() {
        GradingRuleSetDetailResponse created = createFromSystemDefault("Original");
        GradingRuleSetDetailResponse published = publishUseCase.publishGradingRuleSet(created.id());
        GradingRuleSetDetailResponse edited = saveDraft(published, "Original", failsOrGoesToFinal());
        persistTerm("2000-1C", LocalDateTime.of(2000, 3, 1, 0, 0), StatusType.ACTIVE);

        assertThatThrownBy(() -> publishUseCase.publishGradingRuleSet(edited.id()))
                .isInstanceOf(GradingRuleSetNoUpcomingCycleException.class);

        assertThat(getUseCase.getGradingRuleSet(created.id()).draftVersion().number()).isEqualTo(2);
    }

    @Test
    void givenASet_whenCopied_thenTheCopyIsANewDraftNamedAfterTheOriginal() {
        GradingRuleSetDetailResponse created = createFromSystemDefault("Original");
        publishUseCase.publishGradingRuleSet(created.id());

        GradingRuleSetDetailResponse copy = copyUseCase.copyGradingRuleSet(created.id());

        assertThat(copy.id()).isNotEqualTo(created.id());
        assertThat(copy.name()).isEqualTo("Copia de Original");
        assertThat(copy.status()).isEqualTo(GradingRuleSetStatus.DRAFT);
        assertThat(copy.draftVersion().number()).isEqualTo(1);
        assertThat(copy.draftVersion().rules()).hasSize(4);
        assertThat(copy.publishedVersion()).isNull();
    }

    @Test
    void givenALongName_whenCopied_thenTheCopyNameFitsTheLimit() {
        GradingRuleSetDetailResponse created = createFromSystemDefault("N".repeat(120));

        GradingRuleSetDetailResponse copy = copyUseCase.copyGradingRuleSet(created.id());

        assertThat(copy.name()).hasSize(120).startsWith("Copia de N");
    }

    @Test
    void givenAnActiveSet_whenRetired_thenItIsRetiredAndKeepsItsVersions() {
        GradingRuleSetDetailResponse created = createFromSystemDefault("Original");
        publishUseCase.publishGradingRuleSet(created.id());

        GradingRuleSetDetailResponse retired = retireUseCase.retireGradingRuleSet(created.id());

        assertThat(retired.status()).isEqualTo(GradingRuleSetStatus.RETIRED);
        assertThat(retired.publishedVersion().rules()).hasSize(4);
    }

    @Test
    void givenARetiredSet_whenEditedPublishedOrRetiredAgain_thenEachIsRejected() {
        GradingRuleSetDetailResponse created = createFromSystemDefault("Original");
        publishUseCase.publishGradingRuleSet(created.id());
        GradingRuleSetDetailResponse retired = retireUseCase.retireGradingRuleSet(created.id());

        assertThatThrownBy(() -> saveDraft(retired, "Otro", failsOrGoesToFinal())).isInstanceOf(GradingRuleSetRetiredException.class);
        assertThatThrownBy(() -> publishUseCase.publishGradingRuleSet(created.id())).isInstanceOf(GradingRuleSetRetiredException.class);
        assertThatThrownBy(() -> retireUseCase.retireGradingRuleSet(created.id())).isInstanceOf(GradingRuleSetRetiredException.class);
    }

    @Test
    void givenARetiredSet_whenCopied_thenTheCopyIsAnEditableDraft() {
        GradingRuleSetDetailResponse created = createFromSystemDefault("Original");
        publishUseCase.publishGradingRuleSet(created.id());
        retireUseCase.retireGradingRuleSet(created.id());

        GradingRuleSetDetailResponse copy = copyUseCase.copyGradingRuleSet(created.id());

        assertThat(copy.status()).isEqualTo(GradingRuleSetStatus.DRAFT);
        assertThat(copy.draftVersion().rules()).hasSize(4);
    }

    @Test
    void givenAnUnknownId_whenFetched_thenIsNotFound() {
        assertThatThrownBy(() -> getUseCase.getGradingRuleSet(987654L)).isInstanceOf(GradingRuleSetNotFoundException.class);
    }

    @Test
    void givenStoredSets_whenListed_thenTheSystemDefaultComesFirstWithoutIdAndTheSetsShowTheirVersions() {
        GradingRuleSetDetailResponse published = createFromSystemDefault("Publicado");
        publishUseCase.publishGradingRuleSet(published.id());
        GradingRuleSetDetailResponse draftOnly = createFromSystemDefault("Solo borrador");

        List<GradingRuleSetSummaryResponse> rows = listUseCase.listGradingRuleSets(GradingRuleSetFilter.all());

        assertThat(rows.get(0).systemDefault()).isTrue();
        assertThat(rows.get(0).id()).isNull();
        assertThat(rows.get(0).status()).isEqualTo(GradingRuleSetStatus.ACTIVE);
        GradingRuleSetSummaryResponse publishedRow = rows.stream().filter(row -> published.id().equals(row.id())).findFirst().orElseThrow();
        assertThat(publishedRow.publishedVersionNumber()).isEqualTo(1);
        assertThat(publishedRow.draftVersionNumber()).isNull();
        GradingRuleSetSummaryResponse draftRow = rows.stream().filter(row -> draftOnly.id().equals(row.id())).findFirst().orElseThrow();
        assertThat(draftRow.publishedVersionNumber()).isNull();
        assertThat(draftRow.draftVersionNumber()).isEqualTo(1);
        assertThat(draftRow.systemDefault()).isFalse();
    }

    @Test
    void givenAFullLifecycle_whenItRuns_thenEveryStepIsAuditedWithItsActor() {
        GradingRuleSetDetailResponse created = createFromSystemDefault("Original");
        GradingRuleSetDetailResponse saved = saveDraft(created, "Original", failsOrGoesToFinal());
        publishUseCase.publishGradingRuleSet(saved.id());
        GradingRuleSetDetailResponse copy = copyUseCase.copyGradingRuleSet(saved.id());
        retireUseCase.retireGradingRuleSet(saved.id());

        assertThat(auditOf(saved.id())).extracting(AuditLogEntry::getAction).containsExactlyInAnyOrder(
                AuditAction.GRADING_RULE_SET_CREATED, AuditAction.GRADING_RULE_SET_DRAFT_SAVED,
                AuditAction.GRADING_RULE_SET_PUBLISHED, AuditAction.GRADING_RULE_SET_RETIRED);
        assertThat(auditOf(saved.id())).allSatisfy(entry -> assertThat(entry.getActorPersonId()).isEqualTo(actorId));
        assertThat(auditOf(copy.id())).extracting(AuditLogEntry::getAction).containsExactly(AuditAction.GRADING_RULE_SET_COPIED);
    }

    @Test
    void givenADraftSave_whenAudited_thenBeforeAndAfterDescribeTheRulesAndFitTheColumn() {
        GradingRuleSetDetailResponse created = createFromSystemDefault("N".repeat(120));
        saveDraft(created, "M".repeat(120), failsOrGoesToFinal());

        AuditLogEntry saved = auditOf(created.id()).stream()
                .filter(entry -> entry.getAction() == AuditAction.GRADING_RULE_SET_DRAFT_SAVED).findFirst().orElseThrow();

        assertThat(saved.getBeforeValue()).startsWith("v1 borrador, 4 reglas").hasSizeLessThanOrEqualTo(100);
        assertThat(saved.getAfterValue()).startsWith("v1 borrador, 2 reglas").hasSizeLessThanOrEqualTo(100);
    }
}

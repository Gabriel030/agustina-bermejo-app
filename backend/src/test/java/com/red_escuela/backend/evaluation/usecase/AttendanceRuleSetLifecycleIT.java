package com.red_escuela.backend.evaluation.usecase;

import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.evaluation.dto.CreateGradingRuleSetRequest;
import com.red_escuela.backend.evaluation.dto.GradingRuleRequest;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetDetailResponse;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetFilter;
import com.red_escuela.backend.evaluation.dto.GradingRuleSetSummaryResponse;
import com.red_escuela.backend.evaluation.dto.RuleConditionDto;
import com.red_escuela.backend.evaluation.dto.RuleInstanceDto;
import com.red_escuela.backend.evaluation.dto.SaveGradingRuleSetDraftRequest;
import com.red_escuela.backend.evaluation.entity.GradingRuleFamily;
import com.red_escuela.backend.evaluation.entity.GradingRuleSetStatus;
import com.red_escuela.backend.evaluation.rules.ComparisonOperator;
import com.red_escuela.backend.evaluation.rules.Connector;
import com.red_escuela.backend.evaluation.rules.InvalidGradingRuleSetException;
import com.red_escuela.backend.evaluation.rules.RuleInstanceKind;
import com.red_escuela.backend.evaluation.rules.RuleOutcome;
import com.red_escuela.backend.evaluation.usecase.gradingrules.CopyGradingRuleSetUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.CreateGradingRuleSetUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.ListGradingRuleSetsUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.PublishGradingRuleSetUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.RetireGradingRuleSetUseCase;
import com.red_escuela.backend.evaluation.usecase.gradingrules.SaveGradingRuleSetDraftCommand;
import com.red_escuela.backend.evaluation.usecase.gradingrules.SaveGradingRuleSetDraftUseCase;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.domain.StatusType;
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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AttendanceRuleSetLifecycleIT extends AbstractIntegrationTest {

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private ListGradingRuleSetsUseCase listUseCase;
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

    @BeforeEach
    void authenticate() {
        Address address = new Address();
        entityManager.persist(address);
        Person person = new Person();
        person.setName("Director");
        person.setLastname("Attendance");
        person.setDni("30111999");
        person.setUsername("director-attendance");
        person.setEmail("director-attendance@example.com");
        person.setAddress(address);
        person.setStatus(StatusType.ACTIVE);
        entityManager.persist(person);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(String.valueOf(person.getId()), null, List.of()));
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    private static RuleConditionDto absenceAbove(String points) {
        return new RuleConditionDto(new RuleInstanceDto(RuleInstanceKind.ABSENCE_TOTAL, 0), ComparisonOperator.GREATER, null,
                Percentage.ofPoints(new BigDecimal(points)));
    }

    private static List<GradingRuleRequest> freeAboveThirtyElseRegular() {
        GradingRuleRequest free = new GradingRuleRequest("Libre", Connector.AND, RuleOutcome.FREE, List.of(absenceAbove("30")), List.of());
        GradingRuleRequest otherwise = new GradingRuleRequest("Regular", Connector.AND, RuleOutcome.REGULAR, List.of(), List.of());
        return List.of(free, otherwise);
    }

    private GradingRuleSetDetailResponse createAttendanceFromTemplate(String name) {
        return createUseCase.createGradingRuleSet(new CreateGradingRuleSetRequest(name, null, true, GradingRuleFamily.ATTENDANCE));
    }

    private GradingRuleSetDetailResponse saveDraft(GradingRuleSetDetailResponse current, List<GradingRuleRequest> rules) {
        return saveDraftUseCase.saveGradingRuleSetDraft(
                new SaveGradingRuleSetDraftCommand(current.id(), new SaveGradingRuleSetDraftRequest(current.name(), current.revision(), rules)));
    }

    @Test
    void givenTheAttendanceFamilyAndTheSystemTemplate_whenCreated_thenTheDraftHasTheFreeAndRegularRules() {
        GradingRuleSetDetailResponse created = createAttendanceFromTemplate("Asistencia 25");

        assertThat(created.family()).isEqualTo(GradingRuleFamily.ATTENDANCE);
        assertThat(created.status()).isEqualTo(GradingRuleSetStatus.DRAFT);
        assertThat(created.draftVersion().rules()).extracting("outcome").containsExactly(RuleOutcome.FREE, RuleOutcome.REGULAR);
        assertThat(created.draftVersion().rules().get(0).conditions().get(0).thresholdPercent().points()).isEqualByComparingTo("25");
        assertThat(created.draftVersion().rules().get(0).conditions().get(0).threshold()).isNull();
    }

    @Test
    void givenAnAttendanceDraft_whenSavedAndPublished_thenTheThresholdAndRulesArePersisted() {
        GradingRuleSetDetailResponse created = createAttendanceFromTemplate("Asistencia 30");

        GradingRuleSetDetailResponse saved = saveDraft(created, freeAboveThirtyElseRegular());
        GradingRuleSetDetailResponse published = publishUseCase.publishGradingRuleSet(saved.id());
        entityManager.flush();
        entityManager.clear();

        assertThat(published.status()).isEqualTo(GradingRuleSetStatus.ACTIVE);
        assertThat(published.publishedVersion().rules().get(0).conditions().get(0).thresholdPercent().points())
                .isEqualByComparingTo("30");
    }

    @Test
    void givenAGradesOutcomeInAnAttendanceDraft_whenSaved_thenIsRejected() {
        GradingRuleSetDetailResponse created = createAttendanceFromTemplate("Mezcla");
        GradingRuleRequest promotes = new GradingRuleRequest("Promociona", Connector.AND, RuleOutcome.PROMOTES, List.of(), List.of());

        assertThatThrownBy(() -> saveDraft(created, List.of(promotes))).isInstanceOf(InvalidGradingRuleSetException.class);
    }

    @Test
    void givenAnAttendanceConditionWithAGradeThreshold_whenSaved_thenIsRejected() {
        GradingRuleSetDetailResponse created = createAttendanceFromTemplate("Umbral cruzado");
        RuleConditionDto withGrade = new RuleConditionDto(
                new RuleInstanceDto(RuleInstanceKind.ABSENCE_TOTAL, 0), ComparisonOperator.GREATER, Grade.of(new BigDecimal("7")), null);
        GradingRuleRequest free = new GradingRuleRequest("Libre", Connector.AND, RuleOutcome.FREE, List.of(withGrade), List.of());
        GradingRuleRequest otherwise = new GradingRuleRequest("Regular", Connector.AND, RuleOutcome.REGULAR, List.of(), List.of());

        assertThatThrownBy(() -> saveDraft(created, List.of(free, otherwise))).isInstanceOf(InvalidGradingRuleSetException.class);
    }

    @Test
    void givenAnAbsenceConditionInAGradesDraft_whenSaved_thenIsRejected() {
        GradingRuleSetDetailResponse grades = createUseCase.createGradingRuleSet(new CreateGradingRuleSetRequest("Notas", null, true, null));
        GradingRuleRequest failed = new GradingRuleRequest("Inasistencia", Connector.AND, RuleOutcome.FAILED, List.of(absenceAbove("30")), List.of());
        GradingRuleRequest otherwise = new GradingRuleRequest("Resto", Connector.AND, RuleOutcome.GOES_TO_FINAL, List.of(), List.of());

        assertThatThrownBy(() -> saveDraft(grades, List.of(failed, otherwise))).isInstanceOf(InvalidGradingRuleSetException.class);
    }

    @Test
    void givenAnAttendanceSet_whenCopied_thenTheCopyKeepsTheFamilyAndTheThresholds() {
        GradingRuleSetDetailResponse original = createAttendanceFromTemplate("Original");

        GradingRuleSetDetailResponse copy = copyUseCase.copyGradingRuleSet(original.id());

        assertThat(copy.family()).isEqualTo(GradingRuleFamily.ATTENDANCE);
        assertThat(copy.draftVersion().rules().get(0).conditions().get(0).thresholdPercent().points()).isEqualByComparingTo("25");
    }

    @Test
    void givenAGradesSet_whenCreatedAsAnAttendanceCopy_thenIsRejected() {
        GradingRuleSetDetailResponse grades = createUseCase.createGradingRuleSet(new CreateGradingRuleSetRequest("Notas", null, true, null));

        assertThatThrownBy(() -> createUseCase.createGradingRuleSet(
                new CreateGradingRuleSetRequest("Cruzada", grades.id(), null, GradingRuleFamily.ATTENDANCE)))
                .isInstanceOf(InvalidGradingRuleSetException.class);
    }

    @Test
    void givenSetsOfBothFamilies_whenListedByFamily_thenEachListHasOnlyItsFamilyAndItsSystemTemplate() {
        GradingRuleSetDetailResponse attendance = createAttendanceFromTemplate("Asistencia");
        GradingRuleSetDetailResponse grades = createUseCase.createGradingRuleSet(new CreateGradingRuleSetRequest("Notas", null, true, null));

        List<GradingRuleSetSummaryResponse> attendanceRows = listUseCase.listGradingRuleSets(new GradingRuleSetFilter(GradingRuleFamily.ATTENDANCE));
        List<GradingRuleSetSummaryResponse> gradesRows = listUseCase.listGradingRuleSets(new GradingRuleSetFilter(GradingRuleFamily.GRADES));

        assertThat(attendanceRows.get(0).systemDefault()).isTrue();
        assertThat(attendanceRows.get(0).family()).isEqualTo(GradingRuleFamily.ATTENDANCE);
        assertThat(attendanceRows).extracting(GradingRuleSetSummaryResponse::id).contains(attendance.id()).doesNotContain(grades.id());
        assertThat(gradesRows).extracting(GradingRuleSetSummaryResponse::id).contains(grades.id()).doesNotContain(attendance.id());
    }

    @Test
    void givenAnAttendanceSet_whenRetired_thenItsStatusIsRetired() {
        GradingRuleSetDetailResponse created = createAttendanceFromTemplate("Baja");

        assertThat(retireUseCase.retireGradingRuleSet(created.id()).status()).isEqualTo(GradingRuleSetStatus.RETIRED);
    }
}

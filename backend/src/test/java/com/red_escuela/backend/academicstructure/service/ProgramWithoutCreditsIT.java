package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import com.red_escuela.backend.academicstructure.domain.CurriculumPlanCreditsInsufficientException;
import com.red_escuela.backend.academicstructure.dto.ActivateCurriculumPlanRequest;
import com.red_escuela.backend.academicstructure.dto.CreateCurriculumPlanRequest;
import com.red_escuela.backend.academicstructure.dto.CreateProgramRequest;
import com.red_escuela.backend.academicstructure.dto.CreateProgramSubjectRequest;
import com.red_escuela.backend.academicstructure.dto.CurriculumPlanPrecheckResponse;
import com.red_escuela.backend.academicstructure.dto.CurriculumPlanResponse;
import com.red_escuela.backend.academicstructure.dto.UpdateCurriculumPlanRequest;
import com.red_escuela.backend.academicstructure.dto.UpdateProgramRequest;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanStatus;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectCategory;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectStatus;
import com.red_escuela.backend.academicstructure.domain.CreditsNotAllowedException;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import com.red_escuela.backend.academicstructure.usecase.curriculumplan.ActivateCurriculumPlanUseCase;
import com.red_escuela.backend.academicstructure.usecase.curriculumplan.CreateCurriculumPlanUseCase;
import com.red_escuela.backend.academicstructure.usecase.curriculumplan.UpdateCurriculumPlanUseCase;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.TestSubjectCodes;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.exception.RequestFieldRequiredException;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ProgramWithoutCreditsIT extends AbstractIntegrationTest {

    @Autowired
    private ProgramService programService;
    @Autowired
    private ProgramSubjectService programSubjectService;
    @Autowired
    private CreateCurriculumPlanUseCase createCurriculumPlanUseCase;
    @Autowired
    private ActivateCurriculumPlanUseCase activateCurriculumPlanUseCase;
    @Autowired
    private UpdateCurriculumPlanUseCase updateCurriculumPlanUseCase;
    @Autowired
    private CurriculumPlanPrecheckReader precheckReader;
    @Autowired
    private CurriculumPlanRepository curriculumPlanRepository;
    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void authenticateAStaffMember() {
        Person staff = new CycleTestFixtures(entityManager).person();
        entityManager.flush();
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(staff.getId().toString(), null));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private static Money ars(String amount) {
        return Money.of(new BigDecimal(amount), Currency.ARS);
    }

    private Program createProgram(String name, Integer credits, Boolean usesCredits) {
        return programService.create(new CreateProgramRequest(name, 3, ars("1000"), ars("500"), credits, null, null, null,
                null, null, null, null, usesCredits));
    }

    private Subject persistSubject(String name) {
        Subject subject = new Subject();
        subject.setStatus(SubjectStatus.ACTIVE);
        subject.setCode(TestSubjectCodes.next());
        subject.setName(name);
        entityManager.persist(subject);
        entityManager.flush();
        return subject;
    }

    private ProgramSubject addSubject(Program program, Integer credits) {
        return programSubjectService.addSubject(program.getId(), new CreateProgramSubjectRequest(
                persistSubject("Materia").getId(), ProgramSubjectCategory.MANDATORY, 1, CurricularTerm.FIRST, credits,
                null, null, null));
    }

    private CurriculumPlanResponse draftFrom(ProgramSubject entry) {
        return createCurriculumPlanUseCase.createDraftVersion(entry.getProgram().getId(), new CreateCurriculumPlanRequest(
                "Plan 2028", LocalDate.of(2028, 3, 1), null, null, null, entry.getPlan().getId()));
    }

    @Test
    void creatingProgramWithoutCreditsStoresTheFlagAndZeroCreditsOnProgramAndInitialPlan() {
        Program program = createProgram("Tecnicatura sin créditos", null, false);

        CurriculumPlan plan = curriculumPlanRepository.findByProgramIdOrderByVersionNumberAsc(program.getId()).getFirst();

        assertThat(program.isUsesCredits()).isFalse();
        assertThat(program.getTotalCreditsRequired()).isZero();
        assertThat(plan.isUsesCredits()).isFalse();
        assertThat(plan.getTotalCreditsRequired()).isZero();
    }

    @Test
    void creatingProgramWithoutCreditsRejectsPositiveRequiredCredits() {
        assertThatThrownBy(() -> createProgram("Tecnicatura rechazada", 120, false))
                .isInstanceOf(CreditsNotAllowedException.class);
    }

    @Test
    void creatingProgramWithCreditsKeepsTheFlagByDefaultAndRequiresTheTotal() {
        Program program = createProgram("Licenciatura con créditos", 120, null);

        assertThat(program.isUsesCredits()).isTrue();
        assertThat(program.getTotalCreditsRequired()).isEqualTo(120);
        assertThatThrownBy(() -> createProgram("Licenciatura sin total", null, true))
                .isInstanceOf(RequestFieldRequiredException.class);
    }

    @Test
    void updatingProgramToWithoutCreditsResetsCreditsAndMirrorsTheCurrentPlan() {
        Program program = createProgram("Carrera que cambia", 120, true);
        UpdateProgramRequest request = new UpdateProgramRequest();
        request.setUsesCredits(false);

        programService.update(program.getId(), request);
        entityManager.flush();
        entityManager.clear();

        Program reloaded = entityManager.find(Program.class, program.getId());
        CurriculumPlan plan = curriculumPlanRepository.findByProgramIdOrderByVersionNumberAsc(program.getId()).getFirst();
        assertThat(reloaded.isUsesCredits()).isFalse();
        assertThat(reloaded.getTotalCreditsRequired()).isZero();
        assertThat(plan.isUsesCredits()).isFalse();
        assertThat(plan.getTotalCreditsRequired()).isZero();
    }

    @Test
    void addingSubjectWithoutCreditsToProgramWithoutCreditsStoresZero() {
        Program program = createProgram("Tecnicatura materias", null, false);

        ProgramSubject entry = addSubject(program, null);

        assertThat(entry.getCredits()).isZero();
    }

    @Test
    void addingSubjectWithPositiveCreditsToProgramWithoutCreditsIsRejected() {
        Program program = createProgram("Tecnicatura rechaza materia", null, false);

        assertThatThrownBy(() -> addSubject(program, 6)).isInstanceOf(CreditsNotAllowedException.class);
    }

    @Test
    void addingSubjectWithoutCreditsToProgramWithCreditsIsRejected() {
        Program program = createProgram("Licenciatura materias", 120, true);

        assertThatThrownBy(() -> addSubject(program, null)).isInstanceOf(RequestFieldRequiredException.class);
    }

    @Test
    void activatingPlanOfProgramWithoutCreditsIsNotBlockedByCredits() {
        Program program = createProgram("Tecnicatura activa", null, false);
        CurriculumPlanResponse draft = draftFrom(addSubject(program, null));

        CurriculumPlanResponse activated = activateCurriculumPlanUseCase.activate(draft.id(), ActivateCurriculumPlanRequest.empty());

        assertThat(activated.status()).isEqualTo(CurriculumPlanStatus.ACTIVE);
        assertThat(activated.usesCredits()).isFalse();
    }

    @Test
    void activatingPlanOfProgramWithCreditsIsBlockedWhenSubjectsDoNotReachTheTotal() {
        Program program = createProgram("Licenciatura activa", 120, true);
        CurriculumPlanResponse draft = draftFrom(addSubject(program, 10));

        assertThatThrownBy(() -> activateCurriculumPlanUseCase.activate(draft.id(), ActivateCurriculumPlanRequest.empty()))
                .isInstanceOf(CurriculumPlanCreditsInsufficientException.class);
    }

    @Test
    void precheckOfPlanWithoutCreditsIsNotBlocked() {
        Program program = createProgram("Tecnicatura precheck", null, false);
        CurriculumPlanResponse draft = draftFrom(addSubject(program, null));

        CurriculumPlanPrecheckResponse precheck = precheckReader.precheck(draft.id());

        assertThat(precheck.usesCredits()).isFalse();
        assertThat(precheck.blocked()).isFalse();
        assertThat(precheck.missingCredits()).isZero();
    }

    @Test
    void precheckOfPlanWithCreditsIsBlockedWhenCreditsAreMissing() {
        Program program = createProgram("Licenciatura precheck", 120, true);
        CurriculumPlanResponse draft = draftFrom(addSubject(program, 10));

        CurriculumPlanPrecheckResponse precheck = precheckReader.precheck(draft.id());

        assertThat(precheck.usesCredits()).isTrue();
        assertThat(precheck.blocked()).isTrue();
        assertThat(precheck.missingCredits()).isEqualTo(110);
    }

    @Test
    void draftVersionCanSwitchToWithoutCreditsAndDropsTheCopiedCredits() {
        Program program = createProgram("Carrera con versión", 120, true);
        ProgramSubject entry = addSubject(program, 10);

        CurriculumPlanResponse draft = createCurriculumPlanUseCase.createDraftVersion(program.getId(),
                new CreateCurriculumPlanRequest("Plan sin créditos", LocalDate.of(2028, 3, 1), null, null, null,
                        entry.getPlan().getId(), null, false));

        assertThat(draft.usesCredits()).isFalse();
        assertThat(draft.totalCreditsRequired()).isZero();
        assertThat(programSubjectService.listByPlan(draft.id())).allSatisfy(copy -> assertThat(copy.getCredits()).isZero());
    }

    @Test
    void updatingDraftWithoutCreditsRejectsPositiveCreditsAndAcceptsThemWhenSwitchingBackToCredits() {
        Program program = createProgram("Carrera que vuelve", null, false);
        CurriculumPlanResponse draft = draftFrom(addSubject(program, null));

        assertThatThrownBy(() -> updateCurriculumPlanUseCase.update(draft.id(),
                new UpdateCurriculumPlanRequest(null, null, null, null, 90, null, null, null)))
                .isInstanceOf(CreditsNotAllowedException.class);
        CurriculumPlanResponse updated = updateCurriculumPlanUseCase.update(draft.id(),
                new UpdateCurriculumPlanRequest(null, null, null, null, 90, null, null, true));

        assertThat(updated.usesCredits()).isTrue();
        assertThat(updated.totalCreditsRequired()).isEqualTo(90);
    }
}

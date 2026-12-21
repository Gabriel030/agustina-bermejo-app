package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.api.CurriculumPlanFinder;
import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import com.red_escuela.backend.academicstructure.dto.ActivateCurriculumPlanRequest;
import com.red_escuela.backend.academicstructure.dto.CreateCurriculumPlanRequest;
import com.red_escuela.backend.academicstructure.dto.CreateProgramRequest;
import com.red_escuela.backend.academicstructure.dto.CreateProgramSubjectRequest;
import com.red_escuela.backend.academicstructure.dto.CurriculumPlanResponse;
import com.red_escuela.backend.academicstructure.dto.ExpireCurriculumPlanRequest;
import com.red_escuela.backend.academicstructure.dto.UpdateCurriculumPlanRequest;
import com.red_escuela.backend.academicstructure.dto.UpdateProgramRequest;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectCategory;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectStatus;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.exception.SubjectNotOfferableInProgramPlanException;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import com.red_escuela.backend.academicstructure.usecase.curriculumplan.ActivateCurriculumPlanUseCase;
import com.red_escuela.backend.academicstructure.usecase.curriculumplan.CreateCurriculumPlanUseCase;
import com.red_escuela.backend.academicstructure.usecase.curriculumplan.ExpireCurriculumPlanUseCase;
import com.red_escuela.backend.academicstructure.usecase.curriculumplan.UpdateCurriculumPlanUseCase;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.TestSubjectCodes;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.Currency;
import com.red_escuela.backend.shared.domain.Money;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.shared.time.MutableClock;
import com.red_escuela.backend.testsupport.TermFixtures;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.support.AopUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class FutureCurriculumPlanIT extends AbstractIntegrationTest {
    @Autowired
    private ProgramService programService;
    @Autowired
    private ProgramSubjectService programSubjectService;
    @Autowired
    private CreateCurriculumPlanUseCase createCurriculumPlanUseCase;
    @Autowired
    private UpdateCurriculumPlanUseCase updateCurriculumPlanUseCase;
    @Autowired
    private ActivateCurriculumPlanUseCase activateCurriculumPlanUseCase;
    @Autowired
    private ExpireCurriculumPlanUseCase expireCurriculumPlanUseCase;
    @Autowired
    private CurriculumPlanRepository curriculumPlanRepository;
    @Autowired
    private CurriculumPlanFinder curriculumPlanFinder;
    @Autowired
    private AdoptStartedCurriculumPlanTotalsJob adoptStartedCurriculumPlanTotalsJob;
    @Autowired
    private AdoptStartedCurriculumPlanTotalsOnStartup adoptStartedCurriculumPlanTotalsOnStartup;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private SubjectOfferingGuard subjectOfferingGuard;
    @Autowired
    private Clock clock;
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

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private Program persistProgramWithStartedPlan(String name, Subject... subjects) {
        Money amount = Money.of(new BigDecimal("1000"), Currency.ARS);
        Program program = programService.create(new CreateProgramRequest(name, 3, amount, amount, 100, 900, null, null, null, null));
        programSubjectService.addSubject(program.getId(), subjectRequest(persistSubject("Base " + name)));
        for (Subject subject : subjects) {
            programSubjectService.addSubject(program.getId(), subjectRequest(subject));
        }
        entityManager.flush();
        entityManager.createQuery("select p from CurriculumPlan p where p.program.id = :id", CurriculumPlan.class)
                .setParameter("id", program.getId()).getResultList()
                .forEach(plan -> plan.setValidFrom(plan.getValidFrom().minusDays(60)));
        entityManager.flush();
        return program;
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

    private CreateProgramSubjectRequest subjectRequest(Subject subject) {
        return new CreateProgramSubjectRequest(subject.getId(), ProgramSubjectCategory.MANDATORY, 1, CurricularTerm.FIRST, 300, null, null, null);
    }

    private Long currentPlanIdOf(Program program) {
        return curriculumPlanFinder.findCurrentPlanOfProgram(program.getId()).orElseThrow().id();
    }

    private CurriculumPlan planOf(Long planId) {
        entityManager.flush();
        entityManager.clear();
        return curriculumPlanRepository.findById(planId).orElseThrow();
    }

    private Program reload(Program program) {
        entityManager.flush();
        entityManager.clear();
        return entityManager.find(Program.class, program.getId());
    }

    private Long initialPlanIdOf(Program program) {
        return curriculumPlanRepository.findByProgramIdOrderByVersionNumberAsc(program.getId()).get(0).getId();
    }

    private CurriculumPlanResponse activateVersion(Program program, Long copyFromPlanId, LocalDate start, int years, int credits,
                                                  Integer hours, ActivateCurriculumPlanRequest activation) {
        CurriculumPlanResponse draft = createCurriculumPlanUseCase.createDraftVersion(program.getId(),
                new CreateCurriculumPlanRequest("Plan " + credits, start, null, null, null, copyFromPlanId));
        updateCurriculumPlanUseCase.update(draft.id(), new UpdateCurriculumPlanRequest(null, null, null, years, credits, hours));
        activateCurriculumPlanUseCase.activate(draft.id(), activation);
        entityManager.flush();
        return draft;
    }

    private CurriculumPlanResponse activateVersion(Program program, Long copyFromPlanId, LocalDate start, int years, int credits, Integer hours) {
        return activateVersion(program, copyFromPlanId, start, years, credits, hours, ActivateCurriculumPlanRequest.empty());
    }

    private UpdateProgramRequest updateRequest(Integer years, Integer credits, Optional<Integer> hours) {
        UpdateProgramRequest request = new UpdateProgramRequest();
        request.setTotalYears(years);
        request.setTotalCreditsRequired(credits);
        request.setTotalHoursRequired(hours);
        return request;
    }

    private Term persistTerm(LocalDate start, LocalDate end) {
        Term term = TermFixtures.newTerm();
        term.setYear(start.getYear());
        term.setDescription("Ciclo " + start + " " + java.util.UUID.randomUUID());
        term.setStartDate(start.atStartOfDay());
        term.setEndDate(end.atStartOfDay());
        term.setStatus(StatusType.ACTIVE);
        entityManager.persist(term);
        entityManager.flush();
        return term;
    }

    @Test
    void editingTheProgramOnTheStartDateKeepsTheTotalsOfTheStartedPlanThatTheJobHasNotAdoptedYet() {
        Program program = persistProgramWithStartedPlan("Carrera Ventana");
        LocalDate start = today().plusDays(10);
        CurriculumPlanResponse next = activateVersion(program, initialPlanIdOf(program), start, 4, 150, 1200);
        MutableClock.INSTANCE.setDate(start);

        programService.update(program.getId(), updateRequest(null, 200, null));

        CurriculumPlan updated = planOf(next.id());
        assertThat(updated.getTotalYears()).isEqualTo(4);
        assertThat(updated.getTotalCreditsRequired()).isEqualTo(200);
        assertThat(updated.getTotalHoursRequired()).isEqualTo(1200);
        Program stored = entityManager.find(Program.class, program.getId());
        assertThat(stored.getTotalYears()).isEqualTo(4);
        assertThat(stored.getTotalHoursRequired()).isEqualTo(1200);
    }

    @Test
    void editingAllThreeTotalsOnTheStartDateChangesOnlyTheStartedPlan() {
        Program program = persistProgramWithStartedPlan("Carrera Tres Totales");
        Long previousId = initialPlanIdOf(program);
        LocalDate start = today().plusDays(10);
        CurriculumPlanResponse next = activateVersion(program, previousId, start, 4, 150, 1200);
        MutableClock.INSTANCE.setDate(start);

        programService.update(program.getId(), updateRequest(5, 250, Optional.of(1500)));

        CurriculumPlan updated = planOf(next.id());
        assertThat(updated.getTotalYears()).isEqualTo(5);
        assertThat(updated.getTotalCreditsRequired()).isEqualTo(250);
        assertThat(updated.getTotalHoursRequired()).isEqualTo(1500);
        CurriculumPlan previous = planOf(previousId);
        assertThat(previous.getTotalYears()).isEqualTo(3);
        assertThat(previous.getTotalCreditsRequired()).isEqualTo(100);
        assertThat(previous.getTotalHoursRequired()).isEqualTo(900);
    }

    @Test
    void jobRunningDaysAfterTheStartDateRecoversTheTotalsOfTheStartedPlan() {
        Program program = persistProgramWithStartedPlan("Carrera Sin Job");
        LocalDate start = today().plusDays(10);
        activateVersion(program, initialPlanIdOf(program), start, 4, 150, 1200);
        MutableClock.INSTANCE.setDate(start.plusDays(3));

        int adopted = adoptStartedCurriculumPlanTotalsJob.adoptTotalsOfStartedPlansOn(today());

        assertThat(adopted).isPositive();
        Program stored = reload(program);
        assertThat(stored.getTotalYears()).isEqualTo(4);
        assertThat(stored.getTotalCreditsRequired()).isEqualTo(150);
        assertThat(stored.getTotalHoursRequired()).isEqualTo(1200);
    }

    @Test
    void clearingTheHoursOfTheProgramIsNotUndoneByTheJob() {
        Program program = persistProgramWithStartedPlan("Carrera Sin Horas");

        programService.update(program.getId(), updateRequest(null, null, Optional.empty()));
        adoptStartedCurriculumPlanTotalsJob.adoptTotalsOfStartedPlansOn(today());

        assertThat(reload(program).getTotalHoursRequired()).isNull();
        assertThat(planOf(initialPlanIdOf(program)).getTotalHoursRequired()).isNull();
    }

    @Test
    void gapBetweenAnExpiredVersionAndTheNextOneKeepsTheExpiredVersionAsCurrentUntilTheNextStarts() {
        Program program = persistProgramWithStartedPlan("Carrera Hueco");
        Long previousId = initialPlanIdOf(program);
        LocalDate start = today().plusDays(10);
        CurriculumPlanResponse next = activateVersion(program, previousId, start, 4, 150, 1200,
                new ActivateCurriculumPlanRequest(today().plusDays(5), null));

        MutableClock.INSTANCE.setDate(today().plusDays(7));
        assertThat(currentPlanIdOf(program)).isEqualTo(previousId);
        adoptStartedCurriculumPlanTotalsJob.adoptTotalsOfStartedPlansOn(today());
        assertThat(reload(program).getTotalCreditsRequired()).isEqualTo(100);

        MutableClock.INSTANCE.setDate(start);
        assertThat(currentPlanIdOf(program)).isEqualTo(next.id());
        adoptStartedCurriculumPlanTotalsJob.adoptTotalsOfStartedPlansOn(today());
        assertThat(reload(program).getTotalCreditsRequired()).isEqualTo(150);
    }

    @Test
    void versionAlreadyExpiredWhenTheNextIsActivatedStaysCurrentUntilTheNextStarts() {
        Program program = persistProgramWithStartedPlan("Carrera Vencida Antes");
        Long previousId = initialPlanIdOf(program);
        expireCurriculumPlanUseCase.expire(previousId, new ExpireCurriculumPlanRequest(today().minusDays(1), today().plusDays(400)));
        LocalDate start = today().plusDays(10);
        CurriculumPlanResponse next = activateVersion(program, previousId, start, 4, 150, 1200);

        assertThat(currentPlanIdOf(program)).isEqualTo(previousId);
        adoptStartedCurriculumPlanTotalsJob.adoptTotalsOfStartedPlansOn(today());
        assertThat(reload(program).getTotalCreditsRequired()).isEqualTo(100);

        MutableClock.INSTANCE.setDate(start);
        assertThat(currentPlanIdOf(program)).isEqualTo(next.id());
        adoptStartedCurriculumPlanTotalsJob.adoptTotalsOfStartedPlansOn(today());
        assertThat(reload(program).getTotalCreditsRequired()).isEqualTo(150);
    }

    @Test
    void subjectsOfTheFuturePlanCanBeOfferedInTermsThatReachItsStartDate() {
        Subject repeated = persistSubject("Anatomía");
        Subject added = persistSubject("Bioética");
        Subject unplanned = persistSubject("Sin plan");
        Program program = persistProgramWithStartedPlan("Carrera Oferta", repeated);
        LocalDate start = today().plusDays(30);
        CurriculumPlanResponse draft = createCurriculumPlanUseCase.createDraftVersion(program.getId(),
                new CreateCurriculumPlanRequest("Plan 2", start, null, null, null, initialPlanIdOf(program)));
        programSubjectService.addSubjectToPlan(draft.id(), subjectRequest(added));
        activateCurriculumPlanUseCase.activate(draft.id(), ActivateCurriculumPlanRequest.empty());
        entityManager.flush();
        Term beginsBeforeStart = persistTerm(today().plusDays(10), today().plusDays(90));
        Term beginsAfterStart = persistTerm(start.plusDays(10), start.plusDays(100));
        Term endsBeforeStart = persistTerm(today().plusDays(1), today().plusDays(20));

        assertThatCode(() -> subjectOfferingGuard.requireOfferableInProgram(program.getId(), added, beginsBeforeStart)).doesNotThrowAnyException();
        assertThatCode(() -> subjectOfferingGuard.requireOfferableInProgram(program.getId(), repeated, beginsBeforeStart)).doesNotThrowAnyException();
        assertThatCode(() -> subjectOfferingGuard.requireOfferableInProgram(program.getId(), added, beginsAfterStart)).doesNotThrowAnyException();
        assertThatCode(() -> subjectOfferingGuard.requireOfferableInProgram(program.getId(), repeated, endsBeforeStart)).doesNotThrowAnyException();
        assertThatThrownBy(() -> subjectOfferingGuard.requireOfferableInProgram(program.getId(), added, endsBeforeStart))
                .isInstanceOf(SubjectNotOfferableInProgramPlanException.class);
        assertThatThrownBy(() -> subjectOfferingGuard.requireOfferableInProgram(program.getId(), unplanned, beginsBeforeStart))
                .isInstanceOf(SubjectNotOfferableInProgramPlanException.class);
        assertThatThrownBy(() -> subjectOfferingGuard.requireOfferableInProgram(program.getId(), unplanned, beginsAfterStart))
                .isInstanceOf(SubjectNotOfferableInProgramPlanException.class);
        MutableClock.INSTANCE.setDate(start.plusDays(1));
        assertThatCode(() -> subjectOfferingGuard.requireOfferableInProgram(program.getId(), added, beginsAfterStart)).doesNotThrowAnyException();
    }

    @Test
    void startupRunsTheJobThroughItsShedLockProxyWhenTheApplicationIsReady() {
        assertThat(AopUtils.isAopProxy(adoptStartedCurriculumPlanTotalsJob)).isTrue();
        assertThat(jdbc.queryForObject("select count(*) from shedlock where name = 'AdoptStartedCurriculumPlanTotalsJob'",
                Integer.class)).isEqualTo(1);
        assertThatCode(adoptStartedCurriculumPlanTotalsOnStartup::adoptTotalsOnStartup).doesNotThrowAnyException();
    }

    @Test
    void programWithoutAnyStartedPlanTakesTheLatestPublishedAsCurrent() {
        Program program = persistProgramWithStartedPlan("Carrera Sin Plan Iniciado");
        Long planId = initialPlanIdOf(program);
        entityManager.createQuery("select p from CurriculumPlan p where p.id = :id", CurriculumPlan.class)
                .setParameter("id", planId).getSingleResult().setValidFrom(today().plusDays(5));
        entityManager.flush();

        assertThat(curriculumPlanRepository.findCurrentByProgramId(program.getId(), today()).orElseThrow().getId()).isEqualTo(planId);
    }

    @Test
    void offeringRuleFollowsThePlansInEffectDuringTheTerm() {
        MutableClock.INSTANCE.setDate(LocalDate.of(2026, 12, 3));
        Subject onlyInFirst = persistSubject("Solo v1");
        Subject onlyInSecond = persistSubject("Solo v2");
        Subject onlyInThird = persistSubject("Solo v3");
        Program program = persistProgramWithStartedPlan("Carrera Regla de Oferta", onlyInFirst);
        activateOnlyWith(program, LocalDate.of(2027, 1, 1), onlyInSecond);
        activateOnlyWith(program, LocalDate.of(2027, 4, 1), onlyInThird);
        Long id = program.getId();
        Term yearAfter = persistTerm(LocalDate.of(2027, 3, 1), LocalDate.of(2027, 12, 15));
        Term secondHalf = persistTerm(LocalDate.of(2027, 7, 1), LocalDate.of(2027, 12, 15));
        Term touchingStart = persistTerm(LocalDate.of(2026, 12, 1), LocalDate.of(2027, 1, 31));
        Term endingTheDayBefore = persistTerm(LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31));
        Term endingOnTheStartDay = persistTerm(LocalDate.of(2026, 10, 1), LocalDate.of(2027, 1, 1));

        assertThatThrownBy(() -> subjectOfferingGuard.requireOfferableInProgram(id, onlyInFirst, yearAfter))
                .isInstanceOf(SubjectNotOfferableInProgramPlanException.class);
        assertThatCode(() -> subjectOfferingGuard.requireOfferableInProgram(id, onlyInSecond, yearAfter)).doesNotThrowAnyException();
        assertThatThrownBy(() -> subjectOfferingGuard.requireOfferableInProgram(id, onlyInSecond, secondHalf))
                .isInstanceOf(SubjectNotOfferableInProgramPlanException.class);
        assertThatCode(() -> subjectOfferingGuard.requireOfferableInProgram(id, onlyInThird, secondHalf)).doesNotThrowAnyException();
        assertThatCode(() -> subjectOfferingGuard.requireOfferableInProgram(id, onlyInSecond, touchingStart)).doesNotThrowAnyException();
        assertThatCode(() -> subjectOfferingGuard.requireOfferableInProgram(id, onlyInFirst, endingTheDayBefore)).doesNotThrowAnyException();
        assertThatThrownBy(() -> subjectOfferingGuard.requireOfferableInProgram(id, onlyInSecond, endingTheDayBefore))
                .isInstanceOf(SubjectNotOfferableInProgramPlanException.class);
        assertThatCode(() -> subjectOfferingGuard.requireOfferableInProgram(id, onlyInSecond, endingOnTheStartDay)).doesNotThrowAnyException();
    }

    private void activateOnlyWith(Program program, LocalDate start, Subject subject) {
        CurriculumPlanResponse draft = createCurriculumPlanUseCase.createDraftVersion(program.getId(),
                new CreateCurriculumPlanRequest("Plan " + start, start, null, null, null, null));
        programSubjectService.addSubjectToPlan(draft.id(), subjectRequest(subject));
        activateCurriculumPlanUseCase.activate(draft.id(), ActivateCurriculumPlanRequest.empty());
        entityManager.flush();
    }
}

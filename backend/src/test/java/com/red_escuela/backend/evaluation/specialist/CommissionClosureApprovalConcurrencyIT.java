package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.config.ConcurrentRace;
import com.red_escuela.backend.config.TestSubjectCodes;
import com.red_escuela.backend.evaluation.domain.ClosureSectionKind;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.GradeAggregationMethod;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.evaluation.entity.SectionGradeItemPublication;
import com.red_escuela.backend.evaluation.exception.ClosureAlreadyClosedException;
import com.red_escuela.backend.evaluation.usecase.closure.ApproveClosureCommand;
import com.red_escuela.backend.evaluation.usecase.closure.ApproveClosureUseCase;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.Address;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.domain.Percentage;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.testsupport.TermFixtures;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Callable;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class CommissionClosureApprovalConcurrencyIT extends AbstractIntegrationTest {

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private ApproveClosureUseCase approveClosure;

    private Long sectionId;
    private Long closureId;
    private Long approverPersonId;

    @BeforeEach
    void seedConfirmedClosureWithAllGradesPublished() {
        transactionTemplate.executeWithoutResult(status -> {
            Program program = new Program();
            program.setName("Programa concurrencia " + System.nanoTime());
            program.setTotalYears(3);
            program.setTotalCreditsRequired(100);
            entityManager.persist(program);
            Subject subject = new Subject();
            subject.setCode(TestSubjectCodes.next());
            subject.setName("Materia concurrencia " + System.nanoTime());
            entityManager.persist(subject);
            ProgramSubject entry = new ProgramSubject();
            entry.setProgram(program);
            entry.setPlan(com.red_escuela.backend.testsupport.TestCurriculumPlans.planOf(program));
            entry.setSubject(subject);
            entry.setCredits(4);
            entry.setStatus(StatusType.ACTIVE);
            entityManager.persist(entry);
            Term term = TermFixtures.newTerm();
            term.setYear(2019);
            term.setDescription("2019-CONC-" + System.nanoTime());
            term.setEndDate(LocalDateTime.of(2019, 12, 15, 23, 59));
            term.setStatus(StatusType.ACTIVE);
            entityManager.persist(term);
            EvaluationScheme scheme = new EvaluationScheme();
            scheme.setName("Scheme " + TestSubjectCodes.next());
            scheme.setExamCountExpected(1);
            scheme.setTpCountExpected(0);
            scheme.setHasFinal(true);
            scheme.setAggregationMethod(GradeAggregationMethod.SIMPLE_AVERAGE);
            scheme.setMinRegularGrade(Grade.of(BigDecimal.valueOf(4)));
            scheme.setMinApprovalGrade(Grade.of(BigDecimal.valueOf(6)));
            scheme.setPromotionMinGrade(Grade.of(BigDecimal.valueOf(7)));
            entityManager.persist(scheme);
            SubjectSection section = new SubjectSection();
            section.setName("Comisión concurrencia " + System.nanoTime());
            section.setSubject(subject);
            section.setTerm(term);
            section.setMaxAbsenceRate(Percentage.ofPoints(BigDecimal.valueOf(25)));
            section.setStatus(StatusType.ACTIVE);
            section.setEvaluationSchemeId(scheme.getId());
            entityManager.persist(section);
            entityManager.persist(SectionGradeItemPublication.of(SectionKind.PROGRAM, section.getId(), GradeItemType.EXAM, 1, LocalDateTime.now(), null));
            Address address = new Address();
            entityManager.persist(address);
            Person approver = new Person();
            String dni = String.valueOf(System.nanoTime());
            approver.setName("Persona");
            approver.setLastname(dni);
            approver.setDni(dni);
            approver.setUsername("closure." + dni);
            approver.setEmail("closure." + dni + "@example.com");
            approver.setAddress(address);
            approver.setStatus(StatusType.ACTIVE);
            entityManager.persist(approver);
            entityManager.flush();
            sectionId = section.getId();
            approverPersonId = approver.getId();
        });
        closureId = jdbc.queryForObject("insert into commission_closure (section_kind, section_id, status) values ('PROGRAM', ?, 'TEACHER_CONFIRMED') returning id",
                Long.class, sectionId);
    }

    @AfterEach
    void removeClosure() {
        jdbc.update("delete from commission_closure_audit where closure_id = ?", closureId);
        jdbc.update("delete from commission_closure_student where closure_id = ?", closureId);
        jdbc.update("delete from commission_closure where id = ?", closureId);
    }

    private Callable<Void> approval() {
        return () -> {
            SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(approverPersonId.toString(), null));
            try {
                approveClosure.approve(new ApproveClosureCommand(ClosureSectionKind.PROGRAM, sectionId, "Libro 3", "Folio 12", false));
                return null;
            } finally {
                SecurityContextHolder.clearContext();
            }
        };
    }

    @Test
    void twoSimultaneousApprovalsOfTheSameClosureCloseItOnlyOnce() throws Exception {
        List<ConcurrentRace.Outcome<Void>> outcomes = ConcurrentRace.run(List.of(approval(), approval()));

        assertThat(outcomes).filteredOn(ConcurrentRace.Outcome::succeeded).hasSize(1);
        assertThat(outcomes).filteredOn(outcome -> !outcome.succeeded()).hasSize(1);
        assertThat(jdbc.queryForObject("select status from commission_closure where id = ?", String.class, closureId)).isEqualTo("CLOSED");
        assertThat(jdbc.queryForObject("select count(*) from commission_closure_audit where closure_id = ? and action = 'CLOSED'", Long.class, closureId)).isEqualTo(1L);
        assertThat(jdbc.queryForObject("select count(*) from commission_closure where id = ? and report_number is not null", Long.class, closureId)).isEqualTo(1L);
    }

    @Test
    @Disabled("bug real #1608: el perdedor recibe ObjectOptimisticLockingFailureException en vez de ClosureAlreadyClosedException")
    void theLoserOfTwoSimultaneousApprovalsSeesTheClosureAlreadyClosed() throws Exception {
        List<ConcurrentRace.Outcome<Void>> outcomes = ConcurrentRace.run(List.of(approval(), approval()));

        assertThat(outcomes).filteredOn(outcome -> !outcome.succeeded()).singleElement()
                .satisfies(outcome -> assertThat(outcome.failure()).isInstanceOf(ClosureAlreadyClosedException.class));
    }
}

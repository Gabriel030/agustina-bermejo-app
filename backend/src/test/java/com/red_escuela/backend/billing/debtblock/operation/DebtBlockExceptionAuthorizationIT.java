package com.red_escuela.backend.billing.debtblock.operation;

import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.billing.authorization.usecase.ApproveAuthorizationRequestUseCase;
import com.red_escuela.backend.billing.debtblock.dto.DebtBlockExceptionResponse;
import com.red_escuela.backend.billing.debtblock.dto.GrantDebtBlockExceptionRequest;
import com.red_escuela.backend.billing.debtblock.dto.RevokeDebtBlockExceptionRequest;
import com.red_escuela.backend.billing.debtblock.exception.DebtBlockExceptionGrantedByDirectorException;
import com.red_escuela.backend.billing.debtblock.exception.DebtBlockExceptionTermAlreadyEndedException;
import com.red_escuela.backend.billing.debtblock.repository.DebtBlockExceptionRepository;
import com.red_escuela.backend.billing.debtblock.service.DebtBlockExceptionExpirer;
import com.red_escuela.backend.billing.debtblock.usecase.GrantDebtBlockExceptionUseCase;
import com.red_escuela.backend.billing.debtblock.usecase.ListDebtBlockExceptionsUseCase;
import com.red_escuela.backend.billing.debtblock.usecase.RevokeDebtBlockExceptionUseCase;
import com.red_escuela.backend.billing.discount.operation.AbstractStudentDiscountIssuingIT;
import com.red_escuela.backend.billing.operation.BillingOperationOutcome;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import com.red_escuela.backend.testsupport.TermFixtures;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("D-559")
class DebtBlockExceptionAuthorizationIT extends AbstractStudentDiscountIssuingIT {

    private static final LocalDateTime TERM_END = LocalDateTime.of(2027, 7, 31, 23, 59);

    @Autowired
    private GrantDebtBlockExceptionUseCase grantUseCase;
    @Autowired
    private RevokeDebtBlockExceptionUseCase revokeUseCase;
    @Autowired
    private ListDebtBlockExceptionsUseCase listUseCase;
    @Autowired
    private DebtBlockExceptionExpirer expirer;
    @Autowired
    private DebtBlockExceptionRepository repository;
    @Autowired
    private ApproveAuthorizationRequestUseCase approveAuthorization;
    @Autowired
    private EntityManager entityManager;

    private Long termId;

    @AfterEach
    void removeDebtBlockRows() {
        jdbc.update("delete from audit_log where entity_type = 'DEBT_BLOCK_EXCEPTION' and entity_id in (select id from debt_block_exception where student_id = ?)",
                learner.studentId());
        jdbc.update("delete from debt_block_exception where student_id = ?", learner.studentId());
        if (termId != null) {
            jdbc.update("delete from term where id = ?", termId);
        }
    }

    private Long newTermEndingAt(LocalDateTime end) {
        termId = transactionTemplate.execute(status -> {
            Term term = TermFixtures.newTerm();
            term.setYear(end.getYear());
            term.setDescription("Debt block scope");
            term.setStartDate(end.minusMonths(4));
            term.setEndDate(end);
            entityManager.persist(term);
            return term.getId();
        });
        return termId;
    }

    private BillingOperationOutcome<DebtBlockExceptionResponse> grantAs(Person actor, DebtBlockContext context) {
        authenticateAs(actor);
        return grantUseCase.grantOrRequestDebtBlockException(learner.studentId(), new GrantDebtBlockExceptionRequest(context, termId, "Plan de pagos acordado"));
    }

    private long requestsOf(Person person) {
        return jdbc.queryForObject("select count(*) from authorization_request where operation_type = 'GRANT_DEBT_BLOCK_EXCEPTION' and requested_by_id = ?", Long.class,
                person.getId());
    }

    private List<Map<String, Object>> auditRows(String action) {
        return jdbc.queryForList("select actor_person_id, after_value from audit_log where action = ? and entity_id in (select id from debt_block_exception where student_id = ?)",
                action, learner.studentId());
    }

    private long exceptionRows() {
        return jdbc.queryForObject("select count(*) from debt_block_exception where student_id = ?", Long.class, learner.studentId());
    }

    @Test
    void administrativeRequestWaitsForTheDirectorAndNothingIsGranted() {
        newTermEndingAt(TERM_END);

        BillingOperationOutcome<DebtBlockExceptionResponse> outcome = grantAs(administrative, DebtBlockContext.FINAL_EXAM);

        assertThat(outcome).isInstanceOf(BillingOperationOutcome.AwaitingAuthorization.class);
        assertThat(requestsOf(administrative)).isEqualTo(1L);
        assertThat(exceptionRows()).isZero();
        assertThat(auditRows("DEBT_BLOCK_EXCEPTION_GRANTED")).isEmpty();
    }

    @Test
    void subdirectorGrantsDirectlyAuditedWithTheSubdirectorAsActor() {
        newTermEndingAt(TERM_END);
        Person subdirector = persistPerson("sdi.subdirector", "SUBDIRECTOR");

        BillingOperationOutcome<DebtBlockExceptionResponse> outcome = grantAs(subdirector, DebtBlockContext.FINAL_EXAM);

        assertThat(outcome).isInstanceOf(BillingOperationOutcome.Processed.class);
        assertThat(requestsOf(subdirector)).isZero();
        assertThat(exceptionRows()).isEqualTo(1L);
        assertThat(auditRows("DEBT_BLOCK_EXCEPTION_GRANTED")).singleElement().satisfies(row -> assertThat(row.get("actor_person_id")).isEqualTo(subdirector.getId()));
        assertThat(listUseCase.listDebtBlockExceptions(learner.studentId()).get(0).grantedByDirector()).isTrue();
    }

    @Test
    void directorApprovalGrantsTheExceptionAuditedWithTheDirectorAsActorAndTheRequesterAsGrantor() {
        newTermEndingAt(TERM_END);
        BillingOperationOutcome.AwaitingAuthorization<DebtBlockExceptionResponse> pending =
                (BillingOperationOutcome.AwaitingAuthorization<DebtBlockExceptionResponse>) grantAs(administrative, DebtBlockContext.FINAL_EXAM);

        authenticateAs(director);
        approveAuthorization.approve(pending.authorizationRequestId(), "ok");

        assertThat(exceptionRows()).isEqualTo(1L);
        assertThat(jdbc.queryForObject("select granted_by_id from debt_block_exception where student_id = ?", Long.class, learner.studentId())).isEqualTo(administrative.getId());
        assertThat(jdbc.queryForObject("select expires_at from debt_block_exception where student_id = ?", LocalDateTime.class, learner.studentId())).isEqualTo(TERM_END);
        assertThat(auditRows("DEBT_BLOCK_EXCEPTION_GRANTED")).singleElement().satisfies(row -> {
            assertThat(row.get("actor_person_id")).isEqualTo(director.getId());
            assertThat((String) row.get("after_value")).contains("\"requestedBy\":" + administrative.getId());
        });
    }

    @Test
    void directorGrantsDirectlyWithoutARequestAndTheGrantIsAudited() {
        newTermEndingAt(TERM_END);

        BillingOperationOutcome<DebtBlockExceptionResponse> outcome = grantAs(director, DebtBlockContext.SUBJECT_ENROLLMENT);

        assertThat(outcome).isInstanceOf(BillingOperationOutcome.Processed.class);
        assertThat(requestsOf(director)).isZero();
        assertThat(auditRows("DEBT_BLOCK_EXCEPTION_GRANTED")).singleElement().satisfies(row -> assertThat(row.get("actor_person_id")).isEqualTo(director.getId()));
        DebtBlockExceptionResponse listed = listUseCase.listDebtBlockExceptions(learner.studentId()).get(0);
        assertThat(listed.expiresAt()).isEqualTo(TERM_END);
        assertThat(listed.termId()).isEqualTo(termId);
        assertThat(listed.grantedByDirector()).isTrue();
        assertThat(listed.active()).isTrue();
    }

    @Test
    void exceptionExpiresWithItsTermIsAuditedWithoutActorAndAllowsAGrantAgain() {
        newTermEndingAt(TERM_END);
        grantAs(director, DebtBlockContext.FINAL_EXAM);
        today(TERM_END.toLocalDate().minusDays(1));
        assertThat(repository.existsInEffect(learner.studentId(), DebtBlockContext.FINAL_EXAM, termId, LocalDateTime.now(com.red_escuela.backend.shared.time.MutableClock.INSTANCE)))
                .isTrue();
        assertThat(expirer.expireDue()).isZero();

        today(TERM_END.toLocalDate().plusDays(1));
        assertThat(repository.existsInEffect(learner.studentId(), DebtBlockContext.FINAL_EXAM, termId, LocalDateTime.now(com.red_escuela.backend.shared.time.MutableClock.INSTANCE)))
                .isFalse();
        assertThat(listUseCase.listDebtBlockExceptions(learner.studentId()).get(0).active()).isFalse();
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
        assertThat(expirer.expireDue()).isEqualTo(1);

        assertThat(auditRows("DEBT_BLOCK_EXCEPTION_EXPIRED")).singleElement().satisfies(row -> assertThat(row.get("actor_person_id")).isNull());
        assertThat(jdbc.queryForObject("select expired_at is not null from debt_block_exception where student_id = ?", Boolean.class, learner.studentId())).isTrue();
        assertThatThrownBy(() -> grantAs(director, DebtBlockContext.FINAL_EXAM)).isInstanceOf(DebtBlockExceptionTermAlreadyEndedException.class);
        today(LocalDate.of(2027, 3, 1));
        assertThat(grantAs(director, DebtBlockContext.FINAL_EXAM)).isInstanceOf(BillingOperationOutcome.Processed.class);
    }

    @Test
    void exceptionIsOnlyInEffectForItsOwnTerm() {
        newTermEndingAt(TERM_END);
        grantAs(director, DebtBlockContext.FINAL_EXAM);
        LocalDateTime now = LocalDateTime.now(com.red_escuela.backend.shared.time.MutableClock.INSTANCE);

        assertThat(repository.existsInEffect(learner.studentId(), DebtBlockContext.FINAL_EXAM, termId, now)).isTrue();
        assertThat(repository.existsInEffect(learner.studentId(), DebtBlockContext.FINAL_EXAM, termId + 1000, now)).isFalse();
        assertThat(repository.existsInEffect(learner.studentId(), DebtBlockContext.SUBJECT_ENROLLMENT, termId, now)).isFalse();
    }

    @Test
    void delegatedRoleCannotRevokeWhatTheDirectorGrantedButTheDirectorCan() {
        newTermEndingAt(TERM_END);
        DebtBlockExceptionResponse granted = ((BillingOperationOutcome.Processed<DebtBlockExceptionResponse>) grantAs(director, DebtBlockContext.FINAL_EXAM)).result();

        authenticateAs(administrative);
        assertThatThrownBy(() -> revokeUseCase.revokeDebtBlockException(granted.id(), new RevokeDebtBlockExceptionRequest("No corresponde")))
                .isInstanceOf(DebtBlockExceptionGrantedByDirectorException.class);
        assertThat(repository.findById(granted.id()).orElseThrow().isActive()).isTrue();

        authenticateAs(director);
        revokeUseCase.revokeDebtBlockException(granted.id(), new RevokeDebtBlockExceptionRequest("Se resolvió"));
        assertThat(repository.findById(granted.id()).orElseThrow().isActive()).isFalse();
        assertThat(auditRows("DEBT_BLOCK_EXCEPTION_REVOKED")).singleElement().satisfies(row -> assertThat(row.get("actor_person_id")).isEqualTo(director.getId()));
    }

    @Test
    void administrativeCannotRevokeWhatTheSubdirectorGrantedButTheSubdirectorAndTheDirectorCan() {
        newTermEndingAt(TERM_END);
        Person subdirector = persistPerson("sdi.subdirector", "SUBDIRECTOR");
        DebtBlockExceptionResponse granted = ((BillingOperationOutcome.Processed<DebtBlockExceptionResponse>) grantAs(subdirector, DebtBlockContext.FINAL_EXAM)).result();

        authenticateAs(administrative);
        assertThatThrownBy(() -> revokeUseCase.revokeDebtBlockException(granted.id(), new RevokeDebtBlockExceptionRequest("No corresponde")))
                .isInstanceOf(DebtBlockExceptionGrantedByDirectorException.class);
        assertThat(repository.findById(granted.id()).orElseThrow().isActive()).isTrue();

        authenticateAs(subdirector);
        revokeUseCase.revokeDebtBlockException(granted.id(), new RevokeDebtBlockExceptionRequest("Se resolvió"));
        assertThat(repository.findById(granted.id()).orElseThrow().isActive()).isFalse();
        assertThat(auditRows("DEBT_BLOCK_EXCEPTION_REVOKED")).singleElement().satisfies(row -> assertThat(row.get("actor_person_id")).isEqualTo(subdirector.getId()));
    }

    @Test
    void subdirectorRevokesWhatTheDirectorGrantedDirectly() {
        newTermEndingAt(TERM_END);
        Person subdirector = persistPerson("sdi.subdirector", "SUBDIRECTOR");
        DebtBlockExceptionResponse granted = ((BillingOperationOutcome.Processed<DebtBlockExceptionResponse>) grantAs(director, DebtBlockContext.FINAL_EXAM)).result();

        authenticateAs(subdirector);
        revokeUseCase.revokeDebtBlockException(granted.id(), new RevokeDebtBlockExceptionRequest("Se resolvió"));

        assertThat(repository.findById(granted.id()).orElseThrow().isActive()).isFalse();
    }

    @Test
    void delegatedRoleRevokesWhatItRequestedAndTheDirectorApproved() {
        newTermEndingAt(TERM_END);
        BillingOperationOutcome.AwaitingAuthorization<DebtBlockExceptionResponse> pending =
                (BillingOperationOutcome.AwaitingAuthorization<DebtBlockExceptionResponse>) grantAs(administrative, DebtBlockContext.FINAL_EXAM);
        authenticateAs(director);
        approveAuthorization.approve(pending.authorizationRequestId(), "ok");
        Long exceptionId = jdbc.queryForObject("select id from debt_block_exception where student_id = ?", Long.class, learner.studentId());

        authenticateAs(administrative);
        revokeUseCase.revokeDebtBlockException(exceptionId, new RevokeDebtBlockExceptionRequest("Ya no hace falta"));

        assertThat(repository.findById(exceptionId).orElseThrow().isActive()).isFalse();
    }

    @Test
    void requestForATermThatAlreadyEndedIsRejectedWithoutOpeningARequest() {
        newTermEndingAt(LocalDateTime.of(2027, 2, 1, 0, 0));

        assertThatThrownBy(() -> grantAs(administrative, DebtBlockContext.FINAL_EXAM)).isInstanceOf(DebtBlockExceptionTermAlreadyEndedException.class);

        assertThat(requestsOf(administrative)).isZero();
        assertThat(exceptionRows()).isZero();
    }

    @Test
    void grantAndRevokePermissionsAreSensitive() {
        assertThat(jdbc.queryForList("select code from permission where sensitive and code in ('billing.grant_debt_block_exception', 'billing.revoke_debt_block_exception')",
                String.class)).containsExactlyInAnyOrder("billing.grant_debt_block_exception", "billing.revoke_debt_block_exception");
    }
}

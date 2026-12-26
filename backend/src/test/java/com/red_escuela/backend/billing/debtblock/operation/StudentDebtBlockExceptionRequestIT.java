package com.red_escuela.backend.billing.debtblock.operation;

import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.billing.authorization.usecase.RejectAuthorizationRequestUseCase;
import com.red_escuela.backend.billing.debtblock.domain.DebtBlockExceptionRequestStatus;
import com.red_escuela.backend.billing.debtblock.dto.DebtBlockExceptionPendingAuthorizationResponse;
import com.red_escuela.backend.billing.debtblock.dto.DebtBlockExceptionRequestStateResponse;
import com.red_escuela.backend.billing.debtblock.dto.RequestDebtBlockExceptionRequest;
import com.red_escuela.backend.billing.debtblock.exception.DebtBlockExceptionNotNeededException;
import com.red_escuela.backend.billing.debtblock.exception.DebtBlockExceptionRequestAlreadyPendingException;
import com.red_escuela.backend.billing.debtblock.exception.DebtBlockExceptionTermAlreadyEndedException;
import com.red_escuela.backend.billing.debtblock.usecase.GetDebtBlockExceptionRequestStateUseCase;
import com.red_escuela.backend.billing.debtblock.usecase.RequestDebtBlockExceptionUseCase;
import com.red_escuela.backend.billing.discount.operation.AbstractStudentDiscountIssuingIT;
import com.red_escuela.backend.billing.invoice.operation.IssuingScenarioFactory;
import com.red_escuela.backend.shared.module.DebtBlockContext;
import com.red_escuela.backend.testsupport.TermFixtures;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("D-559")
class StudentDebtBlockExceptionRequestIT extends AbstractStudentDiscountIssuingIT {

    private static final LocalDateTime TERM_END = LocalDateTime.of(2027, 7, 31, 23, 59);
    private static final DebtBlockContext CONTEXT = DebtBlockContext.SUBJECT_ENROLLMENT;

    @Autowired
    private RequestDebtBlockExceptionUseCase requestUseCase;
    @Autowired
    private GetDebtBlockExceptionRequestStateUseCase stateUseCase;
    @Autowired
    private RejectAuthorizationRequestUseCase rejectAuthorization;
    @Autowired
    private EntityManager entityManager;

    private Long termId;

    @AfterEach
    void removeStudentRequestRows() {
        learnerStudentIds.forEach(studentId -> {
            Long personId = personIdOf(studentId);
            jdbc.update("delete from audit_log where entity_type = 'DEBT_BLOCK_EXCEPTION' and entity_id in (select id from debt_block_exception where student_id = ?)", studentId);
            jdbc.update("delete from debt_block_exception where student_id = ?", studentId);
            jdbc.update("delete from authorization_request_status_change where authorization_request_id in (select id from authorization_request where requested_by_id = ?)", personId);
            jdbc.update("delete from authorization_request where requested_by_id = ?", personId);
        });
        if (termId != null) {
            jdbc.update("delete from term where id = ?", termId);
        }
    }

    private Long personIdOf(Long studentId) {
        return jdbc.queryForObject("select person_id from student where id = ?", Long.class, studentId);
    }

    private void newTermEndingAt(LocalDateTime end) {
        termId = transactionTemplate.execute(status -> {
            Term term = TermFixtures.newTerm();
            term.setYear(end.getYear());
            term.setDescription("Student request scope");
            term.setStartDate(end.minusMonths(4));
            term.setEndDate(end);
            entityManager.persist(term);
            return term.getId();
        });
    }

    private void becomeOverdue(IssuingScenarioFactory.Learner target) {
        learner = target;
        issueInstallment(YearMonth.of(2027, 3));
        today(LocalDate.of(2027, 4, 20));
    }

    private void authenticateAsStudent(IssuingScenarioFactory.Learner target, String... extraRoles) {
        String[] authorities = new String[extraRoles.length + 1];
        authorities[0] = "ROLE_ALUMNO";
        for (int index = 0; index < extraRoles.length; index++) {
            authorities[index + 1] = "ROLE_" + extraRoles[index];
        }
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(personIdOf(target.studentId()).toString(), null, authorities));
    }

    private DebtBlockExceptionPendingAuthorizationResponse requestAsStudent(IssuingScenarioFactory.Learner target, String... extraRoles) {
        authenticateAsStudent(target, extraRoles);
        return requestUseCase.requestDebtBlockException(new RequestDebtBlockExceptionRequest(CONTEXT, termId, "  Estoy armando un plan de pagos  "));
    }

    private DebtBlockExceptionRequestStateResponse stateOf(IssuingScenarioFactory.Learner target) {
        authenticateAsStudent(target);
        return stateUseCase.getDebtBlockExceptionRequestState(CONTEXT, termId);
    }

    @Test
    void blockedStudentRequestLeavesAPendingRequestForTheDirectorAndNothingIsGranted() {
        newTermEndingAt(TERM_END);
        becomeOverdue(learner);

        DebtBlockExceptionPendingAuthorizationResponse response = requestAsStudent(learner);

        Map<String, Object> request = jdbc.queryForMap("select requested_by_id, status, required_permission, reason from authorization_request where id = ?", response.authorizationRequestId());
        assertThat(request.get("requested_by_id")).isEqualTo(personIdOf(learner.studentId()));
        assertThat(request.get("status")).isEqualTo("PENDING");
        assertThat(request.get("required_permission")).isEqualTo("billing.decide_authorization_request");
        assertThat(request.get("reason")).isEqualTo("Estoy armando un plan de pagos");
        assertThat(jdbc.queryForObject("select count(*) from debt_block_exception where student_id = ?", Long.class, learner.studentId())).isZero();
        DebtBlockExceptionRequestStateResponse state = stateOf(learner);
        assertThat(state.status()).isEqualTo(DebtBlockExceptionRequestStatus.PENDING);
        assertThat(state.requestedAt()).isNotNull();
    }

    @Test
    void studentWithAStaffRoleStillWaitsForTheDirector() {
        newTermEndingAt(TERM_END);
        becomeOverdue(learner);

        DebtBlockExceptionPendingAuthorizationResponse response = requestAsStudent(learner, "DIRECTOR");

        assertThat(response.authorizationRequestId()).isNotNull();
        assertThat(jdbc.queryForObject("select count(*) from debt_block_exception where student_id = ?", Long.class, learner.studentId())).isZero();
    }

    @Test
    void secondRequestForTheSameTermWhileOneIsPendingIsRejected() {
        newTermEndingAt(TERM_END);
        becomeOverdue(learner);
        requestAsStudent(learner);

        assertThatThrownBy(() -> requestAsStudent(learner)).isInstanceOf(DebtBlockExceptionRequestAlreadyPendingException.class);

        assertThat(jdbc.queryForObject("select count(*) from authorization_request where requested_by_id = ?", Long.class, personIdOf(learner.studentId()))).isEqualTo(1L);
    }

    @Test
    void studentWithoutOverdueDebtHasNothingToRequest() {
        newTermEndingAt(TERM_END);

        assertThatThrownBy(() -> requestAsStudent(learner)).isInstanceOf(DebtBlockExceptionNotNeededException.class);
    }

    @Test
    void requestForATermThatAlreadyEndedIsRejected() {
        newTermEndingAt(LocalDateTime.of(2027, 2, 1, 0, 0));
        becomeOverdue(learner);

        assertThatThrownBy(() -> requestAsStudent(learner)).isInstanceOf(DebtBlockExceptionTermAlreadyEndedException.class);
    }

    @Test
    void directorApprovalShowsApprovedWithTheTermEndAsExpiry() {
        newTermEndingAt(TERM_END);
        becomeOverdue(learner);
        Long requestId = requestAsStudent(learner).authorizationRequestId();

        authenticateAs(director);
        approveRequest.approve(requestId, "ok");

        DebtBlockExceptionRequestStateResponse state = stateOf(learner);
        assertThat(state.status()).isEqualTo(DebtBlockExceptionRequestStatus.APPROVED);
        assertThat(state.expiresAt()).isEqualTo(TERM_END);
        assertThat(jdbc.queryForObject("select granted_by_director from debt_block_exception where student_id = ?", Boolean.class, learner.studentId())).isFalse();
        assertThat(jdbc.queryForObject("select granted_by_id from debt_block_exception where student_id = ?", Long.class, learner.studentId()))
                .isEqualTo(personIdOf(learner.studentId()));
    }

    @Test
    void directorRejectionShowsRejectedWithTheReasonAndAllowsAskingAgain() {
        newTermEndingAt(TERM_END);
        becomeOverdue(learner);
        Long requestId = requestAsStudent(learner).authorizationRequestId();

        authenticateAs(director);
        rejectAuthorization.reject(requestId, "Primero regularizá la cuota de marzo");

        DebtBlockExceptionRequestStateResponse state = stateOf(learner);
        assertThat(state.status()).isEqualTo(DebtBlockExceptionRequestStatus.REJECTED);
        assertThat(state.decisionReason()).isEqualTo("Primero regularizá la cuota de marzo");
        assertThat(requestAsStudent(learner).authorizationRequestId()).isNotEqualTo(requestId);
    }

    @Test
    void studentOnlySeesTheStateOfTheirOwnRequests() {
        newTermEndingAt(TERM_END);
        becomeOverdue(learner);
        requestAsStudent(learner);
        IssuingScenarioFactory.Learner another = newPlainLearner();

        assertThat(stateOf(another).status()).isEqualTo(DebtBlockExceptionRequestStatus.NONE);
        assertThat(stateOf(learner).status()).isEqualTo(DebtBlockExceptionRequestStatus.PENDING);
    }
}

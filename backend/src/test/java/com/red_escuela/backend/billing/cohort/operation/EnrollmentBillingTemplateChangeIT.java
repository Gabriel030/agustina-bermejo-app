package com.red_escuela.backend.billing.cohort.operation;

import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.billing.authorization.usecase.ApproveAuthorizationRequestUseCase;
import com.red_escuela.backend.billing.authorization.usecase.WithdrawAuthorizationRequestUseCase;
import com.red_escuela.backend.billing.cohort.exception.ProgramYearBillingTemplateNotNextYearException;
import com.red_escuela.backend.billing.discount.operation.AbstractStudentDiscountIssuingIT;
import com.red_escuela.backend.billing.operation.AuthorizationPendingException;
import com.red_escuela.backend.enrollment.api.EnrollmentBillingTemplateChangePort;
import com.red_escuela.backend.shared.domain.Percentage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Tag("D-556")
@Tag("D-560")
class EnrollmentBillingTemplateChangeIT extends AbstractStudentDiscountIssuingIT {

    @Autowired
    private EnrollmentBillingTemplateChangePort changePort;
    @Autowired
    private ApproveAuthorizationRequestUseCase approveAuthorization;
    @Autowired
    private WithdrawAuthorizationRequestUseCase withdrawAuthorization;

    private Long yearTwoTemplateId;
    private Long yearThreeTemplateId;

    @AfterEach
    void removeAuditRows() {
        jdbc.update("delete from audit_log where action = 'ENROLLMENT_BILLING_TEMPLATE_CHANGED' and entity_id = ?", learner.programEnrollmentId());
    }

    private void givenAnEnrollmentInYearOneWithTheNextTwoYearsPublished() {
        useCohortLearner(Percentage.ofPoints(BigDecimal.ZERO));
        yearTwoTemplateId = factory.newTemplate(offering, 2028);
        yearThreeTemplateId = factory.newTemplate(offering, 2029);
    }

    private Long currentTemplateOfEnrollment() {
        return jdbc.queryForObject("select current_billing_template_id from program_enrollment where id = ?", Long.class, learner.programEnrollmentId());
    }

    private List<Map<String, Object>> auditRowsOfEnrollment() {
        return jdbc.queryForList("select actor_person_id, before_value, after_value from audit_log where action = 'ENROLLMENT_BILLING_TEMPLATE_CHANGED' and entity_id = ?",
                learner.programEnrollmentId());
    }

    private long authorizationRequestsOf(Long personId) {
        return jdbc.queryForObject("select count(*) from authorization_request where operation_type = 'CHANGE_ENROLLMENT_BILLING_TEMPLATE' and requested_by_id = ?", Long.class, personId);
    }

    @Test
    void delegatedRoleCannotChangeToATemplateOfAnotherYearAndNoRequestIsOpened() {
        givenAnEnrollmentInYearOneWithTheNextTwoYearsPublished();
        authenticateAs(administrative);

        assertThatThrownBy(() -> changePort.changeBillingTemplate(learner.programEnrollmentId(), yearThreeTemplateId))
                .isInstanceOf(ProgramYearBillingTemplateNotNextYearException.class);
        assertThatThrownBy(() -> changePort.changeBillingTemplate(learner.programEnrollmentId(), templateId))
                .isInstanceOf(ProgramYearBillingTemplateNotNextYearException.class);

        assertThat(authorizationRequestsOf(administrative.getId())).isZero();
        assertThat(currentTemplateOfEnrollment()).isNotEqualTo(yearThreeTemplateId);
        assertThat(auditRowsOfEnrollment()).isEmpty();
    }

    @Test
    void delegatedRoleChangeWaitsForTheDirectorAndIsAuditedWhenApproved() {
        givenAnEnrollmentInYearOneWithTheNextTwoYearsPublished();
        authenticateAs(administrative);

        AuthorizationPendingException pending = org.junit.jupiter.api.Assertions.assertThrows(AuthorizationPendingException.class,
                () -> changePort.changeBillingTemplate(learner.programEnrollmentId(), yearTwoTemplateId));

        assertThat(authorizationRequestsOf(administrative.getId())).isEqualTo(1L);
        assertThat(currentTemplateOfEnrollment()).isNotEqualTo(yearTwoTemplateId);
        assertThat(auditRowsOfEnrollment()).isEmpty();

        authenticateAs(director);
        approveAuthorization.approve(pending.authorizationRequestId(), "ok");

        assertThat(currentTemplateOfEnrollment()).isEqualTo(yearTwoTemplateId);
        assertThat(auditRowsOfEnrollment()).singleElement().satisfies(row -> {
            assertThat(row.get("before_value")).isEqualTo(String.valueOf(templateId));
            assertThat(row.get("after_value")).isEqualTo(String.valueOf(yearTwoTemplateId));
            assertThat(row.get("actor_person_id")).isEqualTo(director.getId());
        });
    }

    @Test
    void delegatedRoleWithdrawsItsPendingChangeAndTheDirectorCanNoLongerApproveIt() {
        givenAnEnrollmentInYearOneWithTheNextTwoYearsPublished();
        authenticateAs(administrative);
        AuthorizationPendingException pending = assertThrows(AuthorizationPendingException.class,
                () -> changePort.changeBillingTemplate(learner.programEnrollmentId(), yearTwoTemplateId));
        Long requestId = pending.authorizationRequestId();

        withdrawAuthorization.withdraw(requestId);

        assertThat(jdbc.queryForObject("select status from authorization_request where id = ?", String.class, requestId)).isEqualTo("WITHDRAWN");
        authenticateAs(director);
        assertThatThrownBy(() -> approveAuthorization.approve(requestId, "ok")).isInstanceOf(RuntimeException.class);
        assertThat(currentTemplateOfEnrollment()).isNotEqualTo(yearTwoTemplateId);
        assertThat(auditRowsOfEnrollment()).isEmpty();
    }

    @Test
    void directorChangesDirectlyWithoutARequestAndTheChangeIsAudited() {
        givenAnEnrollmentInYearOneWithTheNextTwoYearsPublished();
        authenticateAs(director);

        changePort.changeBillingTemplate(learner.programEnrollmentId(), yearTwoTemplateId);

        assertThat(currentTemplateOfEnrollment()).isEqualTo(yearTwoTemplateId);
        assertThat(authorizationRequestsOf(director.getId())).isZero();
        assertThat(auditRowsOfEnrollment()).singleElement().satisfies(row -> {
            assertThat(row.get("before_value")).isEqualTo(String.valueOf(templateId));
            assertThat(row.get("after_value")).isEqualTo(String.valueOf(yearTwoTemplateId));
            assertThat(row.get("actor_person_id")).isEqualTo(director.getId());
        });
    }

    @Test
    void subdirectorChangesDirectlyWithoutARequestAndTheChangeIsAuditedWithTheirActor() {
        givenAnEnrollmentInYearOneWithTheNextTwoYearsPublished();
        Person subdirector = persistPerson("sdi.subdirector", "SUBDIRECTOR");
        authenticateAs(subdirector);

        changePort.changeBillingTemplate(learner.programEnrollmentId(), yearTwoTemplateId);

        assertThat(currentTemplateOfEnrollment()).isEqualTo(yearTwoTemplateId);
        assertThat(authorizationRequestsOf(subdirector.getId())).isZero();
        assertThat(auditRowsOfEnrollment()).singleElement().satisfies(row -> assertThat(row.get("actor_person_id")).isEqualTo(subdirector.getId()));
    }

    @Test
    void directorCannotSkipAYearEitherAndTheNextYearFollowsTheCurrentOne() {
        givenAnEnrollmentInYearOneWithTheNextTwoYearsPublished();
        authenticateAs(director);

        assertThatThrownBy(() -> changePort.changeBillingTemplate(learner.programEnrollmentId(), yearThreeTemplateId))
                .isInstanceOf(ProgramYearBillingTemplateNotNextYearException.class);
        changePort.changeBillingTemplate(learner.programEnrollmentId(), yearTwoTemplateId);
        changePort.changeBillingTemplate(learner.programEnrollmentId(), yearThreeTemplateId);

        assertThat(currentTemplateOfEnrollment()).isEqualTo(yearThreeTemplateId);
        assertThat(auditRowsOfEnrollment()).hasSize(2);
    }
}

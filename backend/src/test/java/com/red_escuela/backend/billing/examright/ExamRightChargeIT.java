package com.red_escuela.backend.billing.examright;

import com.red_escuela.backend.billing.note.service.ExamRightSettlementListener;
import com.red_escuela.backend.evaluation.specialist.ExamBoardCanceler;
import com.red_escuela.backend.shared.domain.statemachine.StatusChangeActor;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.billing.invoice.domain.FeeType;
import com.red_escuela.backend.billing.invoice.domain.Invoice;
import com.red_escuela.backend.billing.invoice.domain.InvoicePaymentStatus;
import com.red_escuela.backend.billing.invoice.repository.InvoiceRepository;
import com.red_escuela.backend.billing.pricing.domain.Price;
import com.red_escuela.backend.billing.pricing.exception.NoEffectivePriceException;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardInstructor;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;
import com.red_escuela.backend.evaluation.entity.ExamBoardStatus;
import com.red_escuela.backend.evaluation.dto.MyExamFeeResponse;
import com.red_escuela.backend.evaluation.specialist.ExamBoardRegistrationManager;
import com.red_escuela.backend.evaluation.usecase.examboard.GetMyExamFeesUseCase;
import com.red_escuela.backend.shared.domain.NonNegativeMoney;
import com.red_escuela.backend.shared.module.ExamRightStatus;
import com.red_escuela.backend.e34b.ReproductionFixture;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("D-578")
class ExamRightChargeIT extends ReproductionFixture {

    private static final LocalDateTime FUTURE_EXAM = LocalDateTime.of(2030, 3, 4, 10, 0);

    @Autowired
    private ExamBoardRegistrationManager registrationManager;
    @Autowired
    private InvoiceRepository invoiceRepository;
    @Autowired
    private GetMyExamFeesUseCase getMyExamFees;

    @Autowired
    private ExamRightSettlementListener settlement;
    @Autowired
    private ExamBoardCanceler examBoardCanceler;

    private void configureRule(int freeMonths) {
        entityManager.createNativeQuery("delete from configuration_version_status_change where configuration_version_id in "
                + "(select id from configuration_version where scope = 'EXAM_RIGHT')").executeUpdate();
        entityManager.createNativeQuery("delete from configuration_version where scope = 'EXAM_RIGHT'").executeUpdate();
        Long actor = person().getId();
        entityManager.flush();
        entityManager.createNativeQuery("insert into configuration_version (scope, topic_key, config_values, status, effective_from, change_reason, "
                        + "proposed_by_id, proposed_at, decided_by_id, decided_at, direct_publication) values ('EXAM_RIGHT', 'EXAM_RIGHT', cast(:values as jsonb), "
                        + "'EFFECTIVE', date '2020-01-01', 'test', :actor, now(), :actor, now(), true)")
                .setParameter("values", "{\"type\":\"EXAM_RIGHT\",\"issuanceEnabled\":true,\"freeMonths\":" + freeMonths + "}")
                .setParameter("actor", actor)
                .executeUpdate();
    }

    private void publishPrice(Long programId) {
        Price price = Price.forProgram(programId, FeeType.EXAM_FEE, com.red_escuela.backend.shared.domain.Currency.ARS, "Derecho de examen");
        LocalDate today = LocalDate.now();
        price.publishPriceVersion(NonNegativeMoney.of(new java.math.BigDecimal("15000.00"), com.red_escuela.backend.shared.domain.Currency.ARS), null, today, "inicial",
                person().getId(), true, today, Instant.now());
        entityManager.persist(price);
    }

    private SubjectSectionEnrollment regularEnrollment(Subject subject, Term term) {
        return sectionEnrollment(programEnrollment(student(), program(4), ProgramEnrollmentStatus.ENROLLED), section(subject, term),
                EnrollmentStatus.REGULAR);
    }

    private ExamBoard examBoard(Subject subject, Term term) {
        ExamBoard board = new ExamBoard();
        board.setSubject(subject);
        board.setTerm(term);
        board.setExamDate(FUTURE_EXAM);
        board.setStatus(ExamBoardStatus.SCHEDULED);
        entityManager.persist(board);
        Instructor instructor = new Instructor();
        instructor.setPerson(person());
        entityManager.persist(instructor);
        ExamBoardInstructor assignment = new ExamBoardInstructor();
        assignment.setExamBoard(board);
        assignment.setInstructor(instructor);
        entityManager.persist(assignment);
        return board;
    }

    private List<Invoice> examFeesOf(ExamBoardRegistration registration) {
        flushAndClear();
        return invoiceRepository.findByExamBoardRegistration(registration.getId(), FeeType.EXAM_FEE);
    }

    private Term termEnding(LocalDate end) {
        return term(end.minusMonths(4).atStartOfDay(), end.atStartOfDay());
    }

    @Test
    void registrationInsideTheFreePeriodIsNotCharged() {
        configureRule(12);
        Subject subject = subject("Algebra");
        Term term = termEnding(LocalDate.now().minusMonths(11));
        SubjectSectionEnrollment enrollment = regularEnrollment(subject, term);
        ExamBoard board = examBoard(subject, term);
        flushAndClear();

        ExamBoardRegistration registration = registrationManager.registerProgramEnrollment(board.getId(), enrollment.getId());

        assertThat(examFeesOf(registration)).isEmpty();
    }

    @Test
    void registrationAfterTheFreePeriodIsChargedAndWithdrawingCancelsTheUnpaidFee() {
        configureRule(12);
        Subject subject = subject("Algebra");
        Term term = termEnding(LocalDate.now().minusMonths(13));
        SubjectSectionEnrollment enrollment = regularEnrollment(subject, term);
        ExamBoard board = examBoard(subject, term);
        publishPrice(enrollment.getProgramEnrollment().getProgram().getId());
        flushAndClear();

        ExamBoardRegistration registration = registrationManager.registerProgramEnrollment(board.getId(), enrollment.getId());

        assertThat(examFeesOf(registration)).singleElement()
                .satisfies(invoice -> assertThat(invoice.getPaymentStatus()).isEqualTo(InvoicePaymentStatus.PENDING));
        assertThat(registrationManager.issuedExamFees(enrollment.getStudent().getId()).get(registration.getId())).isNotNull();

        registrationManager.withdraw(registration.getId());

        assertThat(examFeesOf(registration)).singleElement()
                .satisfies(invoice -> assertThat(invoice.getPaymentStatus()).isEqualTo(InvoicePaymentStatus.CANCELLED));
        assertThat(registrationManager.issuedExamFees(enrollment.getStudent().getId()).get(registration.getId())).isNull();

        registrationManager.registerProgramEnrollment(board.getId(), enrollment.getId());

        assertThat(examFeesOf(registration)).hasSize(2)
                .filteredOn(invoice -> invoice.getPaymentStatus() != InvoicePaymentStatus.CANCELLED).hasSize(1);
    }

    @Test
    void eachStudentOnlySeesTheirOwnExamFees() {
        configureRule(0);
        Subject subject = subject("Algebra");
        Term term = termEnding(LocalDate.now().minusMonths(1));
        SubjectSectionEnrollment owner = regularEnrollment(subject, term);
        SubjectSectionEnrollment other = regularEnrollment(subject, term);
        ExamBoard board = examBoard(subject, term);
        publishPrice(owner.getProgramEnrollment().getProgram().getId());
        flushAndClear();

        ExamBoardRegistration registration = registrationManager.registerProgramEnrollment(board.getId(), owner.getId());
        flushAndClear();

        assertThat(getMyExamFees.get(owner.getStudent().getId())).extracting(MyExamFeeResponse::registrationId)
                .containsExactly(registration.getId());
        assertThat(getMyExamFees.get(other.getStudent().getId())).isEmpty();
    }

    @Test
    void registrationIsRejectedWhenTheFeeHasNoPrice() {
        configureRule(0);
        Subject subject = subject("Algebra");
        Term term = termEnding(LocalDate.now().minusMonths(1));
        SubjectSectionEnrollment enrollment = regularEnrollment(subject, term);
        ExamBoard board = examBoard(subject, term);
        flushAndClear();

        assertThatThrownBy(() -> registrationManager.registerProgramEnrollment(board.getId(), enrollment.getId()))
                .isInstanceOf(NoEffectivePriceException.class);
    }

    @Test
    void quoteTellsUntilWhenTheExamIsFree() {
        configureRule(12);
        Subject subject = subject("Algebra");
        LocalDate termEnd = LocalDate.now().minusMonths(2);
        SubjectSectionEnrollment enrollment = regularEnrollment(subject, termEnding(termEnd));
        flushAndClear();

        var quote = registrationManager.quoteExamRight(enrollment.getStudent().getId(), enrollment.getId());

        assertThat(quote.status()).isEqualTo(ExamRightStatus.FREE);
        assertThat(quote.freeUntil()).isEqualTo(termEnd.plusMonths(12));
    }

    private ExamBoardRegistration chargedRegistration() {
        configureRule(0);
        Subject subject = subject("Algebra");
        Term term = termEnding(LocalDate.now().minusMonths(1));
        SubjectSectionEnrollment enrollment = regularEnrollment(subject, term);
        ExamBoard board = examBoard(subject, term);
        publishPrice(enrollment.getProgramEnrollment().getProgram().getId());
        flushAndClear();
        ExamBoardRegistration registration = registrationManager.registerProgramEnrollment(board.getId(), enrollment.getId());
        flushAndClear();
        return registration;
    }

    private Invoice feeOf(ExamBoardRegistration registration) {
        return examFeesOf(registration).getFirst();
    }

    private void submitReceipt(ExamBoardRegistration registration) {
        feeOf(registration).markPaymentUnderReview(LocalDate.now(), actor(), "comprobante");
        flushAndClear();
    }

    private void rejectReceipt(ExamBoardRegistration registration) {
        feeOf(registration).releasePaymentReview(LocalDate.now(), 0, actor(), "rechazado");
        flushAndClear();
    }

    private void pay(ExamBoardRegistration registration) {
        Invoice invoice = feeOf(registration);
        invoice.allocateFullInvoicePayment(invoice.getAmounts().outstandingAmount(), LocalDate.now(), actor());
        flushAndClear();
    }

    private StatusChangeActor actor() {
        return new StatusChangeActor(person().getId(), null);
    }

    private long refundCreditNoteRequests() {
        flushAndClear();
        return ((Number) entityManager.createNativeQuery("select count(*) from authorization_request where reason like '%EXAM_BOARD_CANCELLED%'")
                .getSingleResult()).longValue();
    }

    private void cancelBoard(ExamBoardRegistration registration) {
        Long boardId = entityManager.find(ExamBoardRegistration.class, registration.getId()).getExamBoard().getId();
        examBoardCanceler.cancel(boardId, "Sin tribunal");
        flushAndClear();
    }

    @Test
    void feeUnderReviewAtWithdrawalIsCancelledWhenTheReceiptIsRejected() {
        ExamBoardRegistration registration = chargedRegistration();
        submitReceipt(registration);
        registrationManager.withdraw(registration.getId());
        rejectReceipt(registration);

        assertThat(settlement.cancelIfReleased(feeOf(registration).getId())).isTrue();

        assertThat(feeOf(registration).getPaymentStatus()).isEqualTo(InvoicePaymentStatus.CANCELLED);
    }

    @Test
    void feeOfAnActiveRegistrationStaysWhenTheReceiptIsRejected() {
        ExamBoardRegistration registration = chargedRegistration();
        submitReceipt(registration);
        registrationManager.withdraw(registration.getId());
        registrationManager.registerProgramEnrollment(
                entityManager.find(ExamBoardRegistration.class, registration.getId()).getExamBoard().getId(),
                entityManager.find(ExamBoardRegistration.class, registration.getId()).getProgramSubjectSectionEnrollment().getId());
        flushAndClear();
        rejectReceipt(registration);

        assertThat(settlement.cancelIfReleased(feeOf(registration).getId())).isFalse();
    }

    @Test
    @Tag("D-579")
    void cancellingTheBoardRequestsTheRefundOfAPaidFee() {
        ExamBoardRegistration registration = chargedRegistration();
        pay(registration);
        cancelBoard(registration);

        assertThat(settlement.requestRefundIfBoardCancelled(feeOf(registration).getId())).isTrue();

        assertThat(refundCreditNoteRequests()).isEqualTo(1);
    }

    @Test
    @Tag("D-579")
    void receiptApprovedAfterTheBoardWasCancelledRequestsTheRefund() {
        ExamBoardRegistration registration = chargedRegistration();
        submitReceipt(registration);
        cancelBoard(registration);

        assertThat(settlement.requestRefundIfBoardCancelled(feeOf(registration).getId())).isFalse();
        pay(registration);

        assertThat(settlement.requestRefundIfBoardCancelled(feeOf(registration).getId())).isTrue();
        assertThat(refundCreditNoteRequests()).isEqualTo(1);
    }

    @Test
    @Tag("D-579")
    void feePaidByAStudentWhoWithdrewIsNotRefunded() {
        ExamBoardRegistration registration = chargedRegistration();
        submitReceipt(registration);
        registrationManager.withdraw(registration.getId());
        cancelBoard(registration);
        pay(registration);

        assertThat(settlement.requestRefundIfBoardCancelled(feeOf(registration).getId())).isFalse();
        assertThat(refundCreditNoteRequests()).isZero();
    }
}

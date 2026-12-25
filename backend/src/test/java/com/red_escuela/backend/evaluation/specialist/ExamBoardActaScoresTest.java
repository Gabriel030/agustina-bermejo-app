package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.entity.GradePublicationCircuit;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.evaluation.dto.ExamBoardFinalGradeEntryRequest;
import com.red_escuela.backend.evaluation.dto.ExamBoardFinalGradesResponse;
import com.red_escuela.backend.evaluation.dto.ExamBoardGradeChangeResponse;
import com.red_escuela.backend.evaluation.dto.ExamBoardRegistrationSummaryResponse;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardGradeChangeStatus;
import com.red_escuela.backend.evaluation.entity.ExamBoardGradeField;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistrationStatus;
import com.red_escuela.backend.evaluation.entity.GradeAggregationMethod;
import com.red_escuela.backend.evaluation.entity.GradeItem;
import com.red_escuela.backend.evaluation.exception.ExamBoardGradeChangeNotPendingException;
import com.red_escuela.backend.evaluation.exception.ExamBoardGradeChangePendingException;
import com.red_escuela.backend.evaluation.exception.ExamBoardHasPendingGradeChangesException;
import com.red_escuela.backend.evaluation.exception.ExamBoardNotClosedException;
import com.red_escuela.backend.evaluation.exception.GradeCorrectionNoChangeException;
import com.red_escuela.backend.evaluation.exception.InvalidExamBoardFinalGradeEntryException;
import com.red_escuela.backend.evaluation.exception.InvalidGradeCorrectionReasonException;
import com.red_escuela.backend.evaluation.exception.NotExamBoardTribunalMemberException;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.shared.domain.Grade;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.TestingAuthenticationToken;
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
class ExamBoardActaScoresTest extends ExamBoardChangeFixture {

    @Autowired
    private ExamBoardFinalGradesRecorder finalGradesRecorder;

    @Autowired
    private GradeItemRecorder gradeItemRecorder;

    @Autowired
    private ExamBoardManager examBoardManager;

    @Autowired
    private ExamBoardGradeChangeReader changeReader;

    @Autowired
    private ExamBoardGradeChangeResolver changeResolver;

    @Autowired
    private ExamBoardClosedFinalCorrector closedFinalCorrector;

    private record Board(ExamBoard board, Instructor tribunal, Subject subject, Term term) {
    }

    private record Row(SubjectSectionEnrollment enrollment, ExamBoardRegistration registration) {
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    private Board board(String dni, GradePublicationCircuit circuit) {
        Subject subject = subject("Materia acta " + dni, null);
        subject.setGradePublicationCircuit(circuit);
        Term term = term();
        ExamBoard board = examBoard(subject, term, LocalDateTime.now().minusDays(1));
        Instructor tribunal = tribunalMember(board, dni);
        return new Board(board, tribunal, subject, term);
    }

    private Board directBoard(String dni) {
        return board(dni, GradePublicationCircuit.DIRECT);
    }

    private Board authorizedBoard(String dni) {
        return board(dni, GradePublicationCircuit.SECRETARIAT_AUTHORIZATION);
    }

    private Row row(Board board, String dni) {
        SubjectSectionEnrollment enrollment = regularEnrollment(board.subject(), board.term(), dni, "Carrera " + dni);
        EvaluationScheme scheme = new EvaluationScheme();
        scheme.setName("Esquema " + dni);
        scheme.setExamCountExpected(0);
        scheme.setTpCountExpected(0);
        scheme.setHasFinal(true);
        scheme.setAggregationMethod(GradeAggregationMethod.SIMPLE_AVERAGE);
        scheme.setMinRegularGrade(Grade.of(BigDecimal.valueOf(4.0)));
        scheme.setMinApprovalGrade(Grade.of(BigDecimal.valueOf(6.0)));
        entityManager.persist(scheme);
        enrollment.getSubjectSection().setEvaluationSchemeId(scheme.getId());
        ExamBoardRegistration registration = registration(board.board(), enrollment);
        entityManager.flush();
        return new Row(enrollment, registration);
    }

    private ExamBoardFinalGradeEntryRequest scores(Row row, String written, String oral, String finalScore) {
        return new ExamBoardFinalGradeEntryRequest(row.registration().getId(), gradeOrNull(finalScore), null, "Carga del acta",
                gradeOrNull(written), gradeOrNull(oral));
    }

    private Grade gradeOrNull(String value) {
        return value == null ? null : Grade.of(new BigDecimal(value));
    }

    private ExamBoardFinalGradesResponse record(Board board, ExamBoardFinalGradeEntryRequest... entries) {
        return finalGradesRecorder.record(board.board().getId(), board.tribunal().getId(), List.of(entries));
    }

    private List<GradeItem> items(Row row) {
        entityManager.flush();
        return gradeItemRecorder.listByProgramEnrollment(row.enrollment().getId());
    }

    private List<ExamBoardGradeChangeResponse> history(Board board) {
        entityManager.flush();
        return changeReader.read(board.board().getId());
    }

    private Person authenticateAsDirector(String dni) {
        Person director = person(dni);
        entityManager.flush();
        SecurityContextHolder.getContext().setAuthentication(
                new TestingAuthenticationToken(director.getId().toString(), null, "ROLE_DIRECTOR"));
        return director;
    }

    private ExamBoardRegistrationSummaryResponse summaryOf(ExamBoardFinalGradesResponse response) {
        return response.registrations().get(0);
    }

    @Test
    void writtenOralAndFinalScoresAreStoredAndReportedInTheSummary() {
        Board board = directBoard("75000001");
        Row student = row(board, "75000002");

        ExamBoardRegistrationSummaryResponse summary = summaryOf(record(board, scores(student, "6.50", "7", "7")));

        assertThat(summary.writtenScore()).isEqualTo(Grade.of(new BigDecimal("6.50")));
        assertThat(summary.oralScore()).isEqualTo(Grade.of(new BigDecimal("7")));
        assertThat(summary.finalScore()).isEqualByComparingTo("7");
        assertThat(summary.pendingFinalScore()).isNull();
        assertThat(items(student)).hasSize(1);
    }

    @Test
    void aRowWithOnlyAWrittenScoreLeavesTheFinalGradeUnloaded() {
        Board board = directBoard("75000011");
        Row student = row(board, "75000012");

        ExamBoardRegistrationSummaryResponse summary = summaryOf(record(board, scores(student, "5", null, null)));

        assertThat(summary.writtenScore()).isEqualTo(Grade.of(new BigDecimal("5")));
        assertThat(summary.finalScore()).isNull();
        assertThat(summary.result()).isNull();
        assertThat(items(student)).isEmpty();
        assertThat(student.registration().getStatus()).isEqualTo(ExamBoardRegistrationStatus.REGISTERED);
    }

    @Test
    void aCorrectionOfAScoreKeepsPreviousAndNewValueWithWhoAndWhen() {
        Board board = directBoard("75000021");
        Row student = row(board, "75000022");
        record(board, scores(student, "5", null, null));

        record(board, scores(student, "6", null, null));

        List<ExamBoardGradeChangeResponse> written = history(board).stream()
                .filter(change -> change.field() == ExamBoardGradeField.WRITTEN)
                .toList();
        assertThat(written).hasSize(2);
        assertThat(written.get(0).previousScore()).isNull();
        assertThat(written.get(0).newScore()).isEqualTo(Grade.of(new BigDecimal("5")));
        assertThat(written.get(1).previousScore()).isEqualTo(Grade.of(new BigDecimal("5")));
        assertThat(written.get(1).newScore()).isEqualTo(Grade.of(new BigDecimal("6")));
        assertThat(written.get(1).actorPersonId()).isEqualTo(board.tribunal().getPerson().getId());
        assertThat(written.get(1).actorName()).contains(board.tribunal().getPerson().getName());
        assertThat(written.get(1).changedAt()).isNotNull();
        assertThat(written.get(1).studentName()).contains("75000022");
        assertThat(written.get(1).status()).isEqualTo(ExamBoardGradeChangeStatus.APPLIED);
    }

    @Test
    void reloadingTheSameScoreLeavesNoNewHistoryEntry() {
        Board board = directBoard("75000031");
        Row student = row(board, "75000032");
        record(board, scores(student, "5", "6", "6"));
        int entriesAfterFirstLoad = history(board).size();

        record(board, scores(student, "5", "6", "6"));

        assertThat(history(board)).hasSize(entriesAfterFirstLoad);
    }

    @Test
    void markingAbsentClearsThePartialScoresAndAbsentStudentsAreNotRequiredToHaveScoresWhenClosing() {
        Board board = directBoard("75000041");
        Row absent = row(board, "75000042");
        Row graded = row(board, "75000043");
        record(board, scores(absent, "5", null, null), scores(graded, "7", "8", "8"));

        record(board, new ExamBoardFinalGradeEntryRequest(absent.registration().getId(), null, true, "No se presentó", null, null));
        examBoardManager.close(board.board().getId());
        entityManager.flush();
        entityManager.refresh(absent.registration());
        entityManager.refresh(graded.registration());

        assertThat(absent.registration().getStatus()).isEqualTo(ExamBoardRegistrationStatus.ABSENT);
        assertThat(absent.registration().getWrittenScore()).isNull();
        assertThat(graded.registration().getStatus()).isEqualTo(ExamBoardRegistrationStatus.GRADED);
        assertThat(history(board)).anySatisfy(change -> {
            assertThat(change.registrationId()).isEqualTo(absent.registration().getId());
            assertThat(change.field()).isEqualTo(ExamBoardGradeField.WRITTEN);
            assertThat(change.newScore()).isNull();
        });
    }

    @Test
    void anEntryCannotMarkAbsentAndCarryAScoreAtTheSameTime() {
        assertThatThrownBy(() -> new ExamBoardFinalGradeEntryRequest(1L, null, true, null, Grade.of(new BigDecimal("5")), null))
                .isInstanceOf(InvalidExamBoardFinalGradeEntryException.class);
    }

    @Test
    void whenTheSubjectUsesAuthorizationTheTeachersFinalScoreWaitsAndNothingIsPublished() {
        Board board = authorizedBoard("75000051");
        Row student = row(board, "75000052");

        ExamBoardRegistrationSummaryResponse summary = summaryOf(record(board, scores(student, "6", "7", "7")));

        assertThat(summary.pendingFinalScore()).isEqualTo(Grade.of(new BigDecimal("7")));
        assertThat(summary.pendingFinalChangeId()).isNotNull();
        assertThat(summary.finalScore()).isNull();
        assertThat(summary.writtenScore()).isEqualTo(Grade.of(new BigDecimal("6")));
        assertThat(items(student)).isEmpty();
        assertThat(history(board)).anySatisfy(change -> {
            assertThat(change.field()).isEqualTo(ExamBoardGradeField.FINAL);
            assertThat(change.status()).isEqualTo(ExamBoardGradeChangeStatus.PENDING_AUTHORIZATION);
        });
    }

    @Test
    void whenTheSubjectUsesAuthorizationAnAuthorizerLoadsTheFinalScoreDirectly() {
        Board board = authorizedBoard("75000061");
        Row student = row(board, "75000062");
        authenticateAsDirector("75000063");

        ExamBoardRegistrationSummaryResponse summary = summaryOf(record(board, scores(student, null, null, "8")));

        assertThat(summary.pendingFinalScore()).isNull();
        assertThat(summary.finalScore()).isEqualByComparingTo("8");
        assertThat(items(student)).hasSize(1);
    }

    @Test
    void authorizingAPendingFinalScorePublishesItAndRecordsWhoResolved() {
        Board board = authorizedBoard("75000071");
        Row student = row(board, "75000072");
        Long changeId = summaryOf(record(board, scores(student, null, null, "7"))).pendingFinalChangeId();
        Person director = authenticateAsDirector("75000073");

        ExamBoardGradeChangeResponse resolved = changeResolver.authorize(board.board().getId(), changeId);
        entityManager.flush();

        assertThat(resolved.status()).isEqualTo(ExamBoardGradeChangeStatus.APPLIED);
        assertThat(resolved.resolvedByPersonId()).isEqualTo(director.getId());
        assertThat(resolved.resolvedAt()).isNotNull();
        assertThat(items(student)).singleElement().satisfies(item -> assertThat(item.getScore()).isEqualTo(Grade.of(new BigDecimal("7"))));
    }

    @Test
    void rejectingAPendingFinalScoreKeepsItUnpublishedAndKeepsTheReason() {
        Board board = authorizedBoard("75000081");
        Row student = row(board, "75000082");
        Long changeId = summaryOf(record(board, scores(student, null, null, "7"))).pendingFinalChangeId();
        authenticateAsDirector("75000083");

        ExamBoardGradeChangeResponse resolved = changeResolver.reject(board.board().getId(), changeId, "La nota no coincide con el acta física");
        entityManager.flush();

        assertThat(resolved.status()).isEqualTo(ExamBoardGradeChangeStatus.REJECTED);
        assertThat(resolved.resolutionReason()).isEqualTo("La nota no coincide con el acta física");
        assertThat(items(student)).isEmpty();
        assertThat(summaryOf(record(board, scores(student, "5", null, null))).pendingFinalScore()).isNull();
    }

    @Test
    void aResolvedChangeCannotBeResolvedAgain() {
        Board board = authorizedBoard("75000091");
        Row student = row(board, "75000092");
        Long changeId = summaryOf(record(board, scores(student, null, null, "7"))).pendingFinalChangeId();
        authenticateAsDirector("75000093");
        changeResolver.authorize(board.board().getId(), changeId);

        assertThatThrownBy(() -> changeResolver.authorize(board.board().getId(), changeId))
                .isInstanceOf(ExamBoardGradeChangeNotPendingException.class);
    }

    @Test
    void aSecondFinalScoreWhileOneIsPendingIsRejectedForThatRow() {
        Board board = authorizedBoard("75000101");
        Row student = row(board, "75000102");
        record(board, scores(student, null, null, "7"));

        assertThatThrownBy(() -> record(board, scores(student, null, null, "8")))
                .hasRootCauseInstanceOf(ExamBoardGradeChangePendingException.class);
    }

    @Test
    void theBoardCannotBeClosedWhileAFinalScoreIsPending() {
        Board board = authorizedBoard("75000111");
        Row student = row(board, "75000112");
        record(board, scores(student, null, null, "7"));

        assertThatThrownBy(() -> examBoardManager.close(board.board().getId()))
                .isInstanceOf(ExamBoardHasPendingGradeChangesException.class);
    }

    @Test
    void aClosedBoardAcceptsACorrectionOfTheFinalScoreWithPreviousAndNewValueInTheHistory() {
        Board board = directBoard("75000121");
        Row student = row(board, "75000122");
        record(board, scores(student, "3", "3", "3"));
        examBoardManager.close(board.board().getId());

        ExamBoardGradeChangeResponse change = closedFinalCorrector.correct(board.board().getId(), student.registration().getId(),
                board.tribunal().getId(), Grade.of(new BigDecimal("4")), "Error de carga: la oral era 4");
        entityManager.flush();

        assertThat(change.status()).isEqualTo(ExamBoardGradeChangeStatus.APPLIED);
        assertThat(change.previousScore()).isEqualTo(Grade.of(new BigDecimal("3")));
        assertThat(change.newScore()).isEqualTo(Grade.of(new BigDecimal("4")));
        assertThat(items(student)).singleElement().satisfies(item -> assertThat(item.getScore()).isEqualTo(Grade.of(new BigDecimal("4"))));
        assertThat(history(board)).last().satisfies(entry -> {
            assertThat(entry.reason()).isEqualTo("Error de carga: la oral era 4");
            assertThat(entry.actorPersonId()).isEqualTo(board.tribunal().getPerson().getId());
        });
    }

    @Test
    void aCorrectionByATeacherOnASubjectWithAuthorizationWaitsAndTheLoadedGradeStaysUntilAuthorized() {
        Board board = authorizedBoard("75000131");
        Row student = row(board, "75000132");
        authenticateAsDirector("75000133");
        record(board, scores(student, null, null, "3"));
        examBoardManager.close(board.board().getId());
        SecurityContextHolder.clearContext();

        ExamBoardGradeChangeResponse change = closedFinalCorrector.correct(board.board().getId(), student.registration().getId(),
                board.tribunal().getId(), Grade.of(new BigDecimal("5")), "Error de carga del tribunal");
        entityManager.flush();

        assertThat(change.status()).isEqualTo(ExamBoardGradeChangeStatus.PENDING_AUTHORIZATION);
        assertThat(items(student)).singleElement().satisfies(item -> assertThat(item.getScore()).isEqualTo(Grade.of(new BigDecimal("3"))));

        authenticateAsDirector("75000134");
        changeResolver.authorize(board.board().getId(), change.id());
        entityManager.flush();

        assertThat(items(student)).singleElement().satisfies(item -> assertThat(item.getScore()).isEqualTo(Grade.of(new BigDecimal("5"))));
    }

    @Test
    void aCorrectionNeedsAClosedBoardATribunalMemberARealChangeAndAReason() {
        Board board = directBoard("75000141");
        Row student = row(board, "75000142");
        record(board, scores(student, null, null, "3"));
        Long boardId = board.board().getId();
        Long registrationId = student.registration().getId();
        Long tribunalId = board.tribunal().getId();

        assertThatThrownBy(() -> closedFinalCorrector.correct(boardId, registrationId, tribunalId, Grade.of(new BigDecimal("4")), "Motivo válido"))
                .isInstanceOf(ExamBoardNotClosedException.class);

        examBoardManager.close(boardId);
        Instructor outsider = tribunalMember(examBoard(board.subject(), board.term(), LocalDateTime.now().minusDays(2)), "75000143");
        assertThatThrownBy(() -> closedFinalCorrector.correct(boardId, registrationId, outsider.getId(), Grade.of(new BigDecimal("4")), "Motivo válido"))
                .isInstanceOf(NotExamBoardTribunalMemberException.class);
        assertThatThrownBy(() -> closedFinalCorrector.correct(boardId, registrationId, tribunalId, Grade.of(new BigDecimal("3")), "Motivo válido"))
                .isInstanceOf(GradeCorrectionNoChangeException.class);
        assertThatThrownBy(() -> closedFinalCorrector.correct(boardId, registrationId, tribunalId, Grade.of(new BigDecimal("4")), "no"))
                .isInstanceOf(InvalidGradeCorrectionReasonException.class);
    }
}

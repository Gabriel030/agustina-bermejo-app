package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import com.red_escuela.backend.academicstructure.domain.RequirementType;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectPrerequisite;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.enrollment.entity.DirectorApprovalRequest;
import com.red_escuela.backend.enrollment.entity.DirectorApprovalRequestStatus;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ExceptionType;
import com.red_escuela.backend.evaluation.dto.CreateGradeItemRequest;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.evaluation.dto.ExamBoardFinalGradeEntryRequest;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.ExamBoard;
import com.red_escuela.backend.evaluation.entity.ExamBoardRegistration;
import com.red_escuela.backend.evaluation.entity.GradeAggregationMethod;
import com.red_escuela.backend.evaluation.exception.ExamBoardFinalGradeRowRejectedException;
import com.red_escuela.backend.evaluation.exception.FinalExamPrerequisitesNotApprovedException;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.evaluation.entity.GradeItemAuditKind;
import com.red_escuela.backend.enrollment.entity.FinalGradeType;
import com.red_escuela.backend.evaluation.events.SubjectApprovalRevertedEvent;
import com.red_escuela.backend.evaluation.events.SubjectApprovalStandingChangedEvent;
import com.red_escuela.backend.evaluation.repository.GradeItemAuditRepository;
import com.red_escuela.backend.graduation.entity.GraduationRequest;
import com.red_escuela.backend.graduation.entity.GraduationRequestStatus;
import com.red_escuela.backend.graduation.events.GraduationRequestOutdatedEvent;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
@RecordApplicationEvents
class FinalExamApprovedPrerequisitesTest extends ExamBoardChangeFixture {

    private static final String PREREQUISITE_NAME = "Algebra previa";

    @Autowired
    private ExamBoardRegistrationManager registrationManager;

    @Autowired
    private ExamBoardFinalGradesRecorder finalGradesRecorder;

    @Autowired
    private GradeItemRecorder gradeItemRecorder;

    @Autowired
    private GradeItemAuditRepository auditRepository;

    @Autowired
    private ApplicationEvents applicationEvents;

    private record Setup(ExamBoard board, Instructor tribunal, SubjectSectionEnrollment enrollment, Subject subject,
                         SubjectSectionEnrollment prerequisiteTaken) {
    }

    private Setup setup(String dni, EnrollmentStatus prerequisiteStatus, LocalDateTime examDate) {
        return setup(dni, prerequisiteStatus, examDate, RequirementType.PASSED_COURSEWORK, null, null);
    }

    private Setup setup(String dni, EnrollmentStatus prerequisiteStatus, LocalDateTime examDate,
            RequirementType requirementType, String minGrade, String prerequisiteScore) {
        Subject subject = subject("Materia con correlativa " + dni, null);
        Term term = term();
        ExamBoard board = examBoard(subject, term, examDate);
        Instructor tribunal = tribunalMember(board, dni);
        SubjectSectionEnrollment enrollment = regularEnrollment(subject, term, dni + "1", "Carrera " + dni);
        enrollment.getSubjectSection().setEvaluationSchemeId(scheme(dni).getId());
        Program program = enrollment.getProgramEnrollment().getProgram();
        Subject prerequisite = subject(PREREQUISITE_NAME, null);
        ProgramSubject target = programSubject(program, subject);
        ProgramSubject required = programSubject(program, prerequisite);
        ProgramSubjectPrerequisite link = new ProgramSubjectPrerequisite();
        link.setProgramSubject(target);
        link.setPrerequisiteProgramSubject(required);
        link.setRequirementType(requirementType);
        link.setMinGrade(minGrade == null ? null : Grade.of(new BigDecimal(minGrade)));
        entityManager.persist(link);
        SubjectSectionEnrollment taken = studentTook(enrollment, prerequisite, term, prerequisiteStatus);
        taken.setFinalScore(prerequisiteScore == null ? null : Grade.of(new BigDecimal(prerequisiteScore)));
        entityManager.flush();
        return new Setup(board, tribunal, enrollment, subject, taken);
    }

    private EvaluationScheme scheme(String dni) {
        EvaluationScheme scheme = new EvaluationScheme();
        scheme.setName("Esquema " + dni);
        scheme.setExamCountExpected(0);
        scheme.setTpCountExpected(0);
        scheme.setHasFinal(true);
        scheme.setAggregationMethod(GradeAggregationMethod.SIMPLE_AVERAGE);
        scheme.setMinRegularGrade(Grade.of(BigDecimal.valueOf(4.0)));
        scheme.setMinApprovalGrade(Grade.of(BigDecimal.valueOf(6.0)));
        entityManager.persist(scheme);
        return scheme;
    }

    private ProgramSubject programSubject(Program program, Subject subject) {
        ProgramSubject programSubject = new ProgramSubject();
        programSubject.setProgram(program);
        programSubject.setPlan(com.red_escuela.backend.testsupport.TestCurriculumPlans.planOf(program));
        programSubject.setSubject(subject);
        programSubject.setCredits(10);
        programSubject.setCurricularYear(1);
        programSubject.setCurricularTerm(CurricularTerm.FIRST);
        programSubject.setStatus(StatusType.ACTIVE);
        entityManager.persist(programSubject);
        return programSubject;
    }

    private SubjectSectionEnrollment studentTook(SubjectSectionEnrollment enrollment, Subject prerequisite, Term term, EnrollmentStatus status) {
        SubjectSection section = new SubjectSection();
        section.setName(prerequisite.getName() + " - Com A");
        section.setSubject(prerequisite);
        section.setTerm(term);
        section.setStatus(StatusType.ACTIVE);
        entityManager.persist(section);
        SubjectSectionEnrollment taken = new SubjectSectionEnrollment();
        taken.setStudent(enrollment.getStudent());
        taken.setProgramEnrollment(enrollment.getProgramEnrollment());
        taken.setSubjectSection(section);
        taken.setStatus(status);
        taken.setEnrolledAt(LocalDateTime.now().minusYears(1));
        taken.setAttemptNumber(1);
        entityManager.persist(taken);
        return taken;
    }

    @Test
    void registrationIsRejectedWhenAPrerequisiteIsOnlyRegularAndNamesIt() {
        Setup setup = setup("75000001", EnrollmentStatus.REGULAR, LocalDateTime.now().plusDays(1));

        assertThatThrownBy(() -> registrationManager.registerProgramEnrollment(
                setup.board().getId(), setup.enrollment().getId()))
                .isInstanceOf(FinalExamPrerequisitesNotApprovedException.class)
                .satisfies(failure -> {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> first = (Map<String, Object>) ((List<?>) ((FinalExamPrerequisitesNotApprovedException) failure)
                            .details().get("pendingPrerequisites")).get(0);
                    assertThat(first)
                            .containsEntry("subjectName", PREREQUISITE_NAME)
                            .containsEntry("standing", "REGULAR");
                });
    }

    @Test
    void registrationIsRejectedWhenTheApprovedPrerequisiteScoreIsBelowTheMinimumAndExposesBothGrades() {
        Setup setup = setup("75000041", EnrollmentStatus.APPROVED, LocalDateTime.now().plusDays(1),
                RequirementType.APPROVED, "6", "5");

        assertThatThrownBy(() -> registrationManager.registerProgramEnrollment(
                setup.board().getId(), setup.enrollment().getId()))
                .isInstanceOf(FinalExamPrerequisitesNotApprovedException.class)
                .satisfies(failure -> {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> first = (Map<String, Object>) ((List<?>) ((FinalExamPrerequisitesNotApprovedException) failure)
                            .details().get("pendingPrerequisites")).get(0);
                    assertThat(first)
                            .containsEntry("subjectName", PREREQUISITE_NAME)
                            .containsEntry("standing", "APPROVED")
                            .containsEntry("minGrade", new BigDecimal("6.00"))
                            .containsEntry("approvedScore", new BigDecimal("5.00"));
                });
    }

    @Test
    void registrationIsAcceptedWhenTheApprovedPrerequisiteScoreEqualsTheMinimum() {
        Setup setup = setup("75000051", EnrollmentStatus.APPROVED, LocalDateTime.now().plusDays(1),
                RequirementType.APPROVED, "6", "6");

        ExamBoardRegistration registration = registrationManager.registerProgramEnrollment(
                setup.board().getId(), setup.enrollment().getId());

        assertThat(registration.getId()).isNotNull();
    }

    @Test
    void batchRowIsRejectedWhenTheApprovedPrerequisiteScoreIsBelowTheMinimumAndNothingIsSaved() {
        Setup setup = setup("75000061", EnrollmentStatus.APPROVED, LocalDateTime.now().minusDays(1),
                RequirementType.APPROVED, "6", "5");
        ExamBoardRegistration registration = registration(setup.board(), setup.enrollment());
        entityManager.flush();

        assertThatThrownBy(() -> finalGradesRecorder.record(setup.board().getId(), setup.tribunal().getId(),
                List.of(new ExamBoardFinalGradeEntryRequest(registration.getId(), Grade.of(new BigDecimal("8")), null, null, null, null))))
                .isInstanceOf(ExamBoardFinalGradeRowRejectedException.class)
                .satisfies(failure -> assertThat(((ExamBoardFinalGradeRowRejectedException) failure).details())
                        .containsEntry("causeCode", "FINAL_EXAM_PREREQUISITES_NOT_APPROVED"));
        assertThat(gradeItemRecorder.listByProgramEnrollment(setup.enrollment().getId())).isEmpty();
    }

    @Test
    void registrationIsAcceptedWhenThePrerequisiteIsApproved() {
        Setup setup = setup("75000011", EnrollmentStatus.APPROVED, LocalDateTime.now().plusDays(1));

        ExamBoardRegistration registration = registrationManager.registerProgramEnrollment(
                setup.board().getId(), setup.enrollment().getId());

        assertThat(registration.getId()).isNotNull();
    }

    @Test
    void batchRowIsRejectedWhenAPrerequisiteIsOnlyRegularAndNothingIsSaved() {
        Setup setup = setup("75000021", EnrollmentStatus.REGULAR, LocalDateTime.now().minusDays(1));
        ExamBoardRegistration registration = registration(setup.board(), setup.enrollment());
        entityManager.flush();

        assertThatThrownBy(() -> finalGradesRecorder.record(setup.board().getId(), setup.tribunal().getId(),
                List.of(new ExamBoardFinalGradeEntryRequest(registration.getId(), Grade.of(new BigDecimal("8")), null, null, null, null))))
                .isInstanceOf(ExamBoardFinalGradeRowRejectedException.class)
                .satisfies(failure -> assertThat(((ExamBoardFinalGradeRowRejectedException) failure).details())
                        .containsEntry("registrationId", registration.getId())
                        .containsEntry("causeCode", "FINAL_EXAM_PREREQUISITES_NOT_APPROVED"));
        assertThat(gradeItemRecorder.listByProgramEnrollment(setup.enrollment().getId())).isEmpty();
    }

    @Test
    void batchLoadsTheFinalWhenThePrerequisiteIsApproved() {
        Setup setup = setup("75000031", EnrollmentStatus.APPROVED, LocalDateTime.now().minusDays(1));
        ExamBoardRegistration registration = registration(setup.board(), setup.enrollment());
        entityManager.flush();

        finalGradesRecorder.record(setup.board().getId(), setup.tribunal().getId(),
                List.of(new ExamBoardFinalGradeEntryRequest(registration.getId(), Grade.of(new BigDecimal("8")), null, null, null, null)));

        assertThat(gradeItemRecorder.listByProgramEnrollment(setup.enrollment().getId())).hasSize(1);
    }

    private void loadFinal(Setup setup, ExamBoardRegistration registration, String score) {
        finalGradesRecorder.record(setup.board().getId(), setup.tribunal().getId(),
                List.of(new ExamBoardFinalGradeEntryRequest(registration.getId(), Grade.of(new BigDecimal(score)), null, null, null, null)));
    }

    private void correctFinal(Setup setup, double score) {
        gradeItemRecorder.loadProgramEnrollmentGrade(setup.enrollment().getId(), setup.tribunal().getId(),
                new CreateGradeItemRequest(GradeItemType.FINAL, 1, null, LocalDateTime.now(),
                        BigDecimal.valueOf(score), null, setup.board().getId(), "Correccion de nota"));
    }

    private void losePrerequisite(Setup setup) {
        setup.prerequisiteTaken().setStatus(EnrollmentStatus.REGULAR);
        entityManager.flush();
    }

    private EnrollmentStatus statusOf(Setup setup) {
        entityManager.flush();
        entityManager.clear();
        return entityManager.find(SubjectSectionEnrollment.class, setup.enrollment().getId()).getStatus();
    }

    @Test
    void finalIsApprovedWhenPrerequisitesAreApproved() {
        Setup setup = setup("75000041", EnrollmentStatus.APPROVED, LocalDateTime.now().minusDays(1));
        loadFinal(setup, registration(setup.board(), setup.enrollment()), "8");

        assertThat(statusOf(setup)).isEqualTo(EnrollmentStatus.APPROVED);
    }

    @Test
    void finalIsApprovedWhenTheOnlyPendingPrerequisiteIsWaived() {
        Setup setup = setup("75000051", EnrollmentStatus.REGULAR, LocalDateTime.now().minusDays(1));
        ExamBoardRegistration registration = registration(setup.board(), setup.enrollment());
        Person person = setup.enrollment().getStudent().getPerson();
        DirectorApprovalRequest waiver = DirectorApprovalRequest.open(ExceptionType.PREREQUISITE_WAIVER,
                setup.enrollment().getProgramEnrollment(), setup.subject(), "Equivalencia acordada", person, LocalDateTime.now());
        waiver.decide(DirectorApprovalRequestStatus.APPROVED, person, "Aprobada", LocalDateTime.now());
        entityManager.persist(waiver);
        entityManager.flush();
        loadFinal(setup, registration, "8");

        assertThat(statusOf(setup)).isEqualTo(EnrollmentStatus.APPROVED);
    }

    @Test
    void correctingAFinalWhilePrerequisitesAreUnmetLeavesTheEnrollmentRegularAndKeepsTheFinal() {
        Setup setup = setup("75000061", EnrollmentStatus.APPROVED, LocalDateTime.now().minusDays(1));
        loadFinal(setup, registration(setup.board(), setup.enrollment()), "3");
        losePrerequisite(setup);

        correctFinal(setup, 9.0);

        assertThat(statusOf(setup)).isEqualTo(EnrollmentStatus.REGULAR);
        assertThat(gradeItemRecorder.listByProgramEnrollment(setup.enrollment().getId()))
                .singleElement().satisfies(item -> assertThat(item.getScore()).isEqualTo(Grade.of(BigDecimal.valueOf(9.0))));
    }

    @Test
    void correctingAFinalWhilePrerequisitesAreApprovedApprovesTheEnrollment() {
        Setup setup = setup("75000071", EnrollmentStatus.APPROVED, LocalDateTime.now().minusDays(1));
        loadFinal(setup, registration(setup.board(), setup.enrollment()), "3");

        correctFinal(setup, 9.0);

        assertThat(statusOf(setup)).isEqualTo(EnrollmentStatus.APPROVED);
    }

    @Test
    void recalculationRevertsAnApprovalWhosePrerequisiteIsNoLongerApproved() {
        Setup setup = setup("75000081", EnrollmentStatus.APPROVED, LocalDateTime.now().minusDays(1));
        loadFinal(setup, registration(setup.board(), setup.enrollment()), "8");
        losePrerequisite(setup);

        gradeItemRecorder.recalculateProgramEnrollmentCondition(setup.enrollment().getId());

        assertThat(statusOf(setup)).isEqualTo(EnrollmentStatus.APPROVAL_PENDING);
        assertThat(gradeItemRecorder.listByProgramEnrollment(setup.enrollment().getId())).hasSize(1);
    }

    @Test
    void recalculationKeepsAnApprovalWhilePrerequisitesRemainApproved() {
        Setup setup = setup("75000091", EnrollmentStatus.APPROVED, LocalDateTime.now().minusDays(1));
        loadFinal(setup, registration(setup.board(), setup.enrollment()), "8");

        gradeItemRecorder.recalculateProgramEnrollmentCondition(setup.enrollment().getId());

        assertThat(statusOf(setup)).isEqualTo(EnrollmentStatus.APPROVED);
    }

    @Test
    void repeatedRecalculationKeepsTheEnrollmentApprovalPendingWhileAnApprovingFinalExistsAndPrerequisitesAreUnmet() {
        Setup setup = setup("75000101", EnrollmentStatus.APPROVED, LocalDateTime.now().minusDays(1));
        loadFinal(setup, registration(setup.board(), setup.enrollment()), "8");
        losePrerequisite(setup);
        gradeItemRecorder.recalculateProgramEnrollmentCondition(setup.enrollment().getId());
        gradeItemRecorder.recalculateProgramEnrollmentCondition(setup.enrollment().getId());

        assertThat(statusOf(setup)).isEqualTo(EnrollmentStatus.APPROVAL_PENDING);
    }

    private GraduationRequest graduationRequest(Setup setup, GraduationRequestStatus status) {
        GraduationRequest request = new GraduationRequest();
        request.setProgramEnrollment(setup.enrollment().getProgramEnrollment());
        request.setStatus(status);
        request.setRequestedAt(LocalDateTime.now());
        entityManager.persist(request);
        entityManager.flush();
        return request;
    }

    private long outdatedEvents() {
        return applicationEvents.stream(GraduationRequestOutdatedEvent.class).count();
    }

    private Setup approvedByFinalThenLosingPrerequisite(String dni) {
        Setup setup = setup(dni, EnrollmentStatus.APPROVED, LocalDateTime.now().minusDays(1));
        loadFinal(setup, registration(setup.board(), setup.enrollment()), "8");
        losePrerequisite(setup);
        return setup;
    }

    @Test
    void approvalPendingByFinalApprovesAgainWithTheSameGradeAndRequestsGraduationWhenThePrerequisiteIsRecovered() {
        Setup setup = approvedByFinalThenLosingPrerequisite("75000171");
        setup.enrollment().getProgramEnrollment().getPlan().setTotalCreditsRequired(20);
        gradeItemRecorder.recalculateProgramEnrollmentCondition(setup.enrollment().getId());
        entityManager.flush();
        entityManager.refresh(setup.enrollment());
        LocalDate scoreDate = setup.enrollment().getFinalScoreDate();
        assertThat(setup.enrollment().getStatus()).isEqualTo(EnrollmentStatus.APPROVAL_PENDING);
        assertThat(graduationRequestsOf(setup)).isZero();

        setup.prerequisiteTaken().setStatus(EnrollmentStatus.APPROVED);
        entityManager.flush();
        gradeItemRecorder.recalculateProgramEnrollmentCondition(setup.enrollment().getId());
        entityManager.flush();
        entityManager.refresh(setup.enrollment());

        assertThat(setup.enrollment().getStatus()).isEqualTo(EnrollmentStatus.APPROVED);
        assertThat(setup.enrollment().getFinalGradeType()).isEqualTo(FinalGradeType.FINAL_EXAM);
        assertThat(setup.enrollment().getFinalScore().value()).isEqualByComparingTo("8");
        assertThat(setup.enrollment().getFinalScoreDate()).isEqualTo(scoreDate);
        assertThat(graduationRequestsOf(setup)).isEqualTo(1);
        assertThat(applicationEvents.stream(SubjectApprovalStandingChangedEvent.class))
                .anyMatch(event -> event.approved() && event.subjectId().equals(setup.subject().getId()));
    }

    private long graduationRequestsOf(Setup setup) {
        entityManager.flush();
        return entityManager.createQuery("select count(e) from GraduationRequest e where e.programEnrollment.id = :id", Long.class)
                .setParameter("id", setup.enrollment().getProgramEnrollment().getId())
                .getSingleResult();
    }

    @Test
    void recalculationRevertsWithASystemAuditRowAndFlagsAPendingGraduationRequest() {
        Setup setup = approvedByFinalThenLosingPrerequisite("75000111");
        graduationRequest(setup, GraduationRequestStatus.REQUESTED);

        gradeItemRecorder.recalculateProgramEnrollmentCondition(setup.enrollment().getId());

        assertThat(statusOf(setup)).isEqualTo(EnrollmentStatus.APPROVAL_PENDING);
        assertThat(outdatedEvents()).isEqualTo(1);
        assertThat(auditRepository.findAll()).filteredOn(audit -> audit.getKind() == GradeItemAuditKind.SYSTEM_REVERT)
                .singleElement().satisfies(audit -> {
                    assertThat(audit.getChangedById()).isNull();
                    assertThat(audit.getEnrollmentId()).isEqualTo(setup.enrollment().getId());
                    assertThat(audit.getReason()).contains(PREREQUISITE_NAME);
                });
    }

    @Test
    void recalculationDoesNotRevertWhenTheGraduationRequestIsApprovedAndAlertsTheDirector() {
        Setup setup = approvedByFinalThenLosingPrerequisite("75000121");
        GraduationRequest request = graduationRequest(setup, GraduationRequestStatus.APPROVED);

        gradeItemRecorder.recalculateProgramEnrollmentCondition(setup.enrollment().getId());

        assertThat(statusOf(setup)).isEqualTo(EnrollmentStatus.APPROVED);
        assertThat(entityManager.find(GraduationRequest.class, request.getId()).getStatus()).isEqualTo(GraduationRequestStatus.APPROVED);
        assertThat(outdatedEvents()).isEqualTo(1);
        assertThat(applicationEvents.stream(SubjectApprovalRevertedEvent.class).count()).isZero();
        assertThat(auditRepository.findAll()).noneMatch(audit -> audit.getKind() == GradeItemAuditKind.SYSTEM_REVERT);
    }

    @Test
    void recalculationDoesNotRevertWhenTheProgramEnrollmentIsAlreadyCompleted() {
        Setup setup = approvedByFinalThenLosingPrerequisite("75000131");
        graduationRequest(setup, GraduationRequestStatus.REQUESTED);
        setup.enrollment().getProgramEnrollment().setStatus(ProgramEnrollmentStatus.COMPLETED);
        setup.enrollment().getProgramEnrollment().setCompletionDate(java.time.LocalDateTime.now());
        entityManager.flush();

        gradeItemRecorder.recalculateProgramEnrollmentCondition(setup.enrollment().getId());

        assertThat(statusOf(setup)).isEqualTo(EnrollmentStatus.APPROVED);
        assertThat(outdatedEvents()).isEqualTo(1);
        assertThat(applicationEvents.stream(SubjectApprovalRevertedEvent.class).count()).isZero();
    }

    @Test
    void revertNotifiesTheStudentNamingTheMissingPrerequisite() {
        Setup setup = approvedByFinalThenLosingPrerequisite("75000161");

        gradeItemRecorder.recalculateProgramEnrollmentCondition(setup.enrollment().getId());

        assertThat(applicationEvents.stream(SubjectApprovalRevertedEvent.class))
                .singleElement().satisfies(event -> {
                    assertThat(event.missingPrerequisiteNames()).containsExactly(PREREQUISITE_NAME);
                    assertThat(event.studentPersonId()).isEqualTo(setup.enrollment().getStudent().getPerson().getId());
                });
    }

    @Test
    void correctingAnApprovingFinalIntoAFailingOneFlagsTheGraduationRequest() {
        Setup setup = setup("75000141", EnrollmentStatus.APPROVED, LocalDateTime.now().minusDays(1));
        loadFinal(setup, registration(setup.board(), setup.enrollment()), "8");
        graduationRequest(setup, GraduationRequestStatus.REQUESTED);

        correctFinal(setup, 3.0);

        assertThat(statusOf(setup)).isNotEqualTo(EnrollmentStatus.APPROVED);
        assertThat(outdatedEvents()).isEqualTo(1);
    }

    @Test
    void recalculationLeavesAnApprovalAloneWhenNoPrerequisiteWasLost() {
        Setup setup = setup("75000151", EnrollmentStatus.APPROVED, LocalDateTime.now().minusDays(1));
        loadFinal(setup, registration(setup.board(), setup.enrollment()), "8");
        graduationRequest(setup, GraduationRequestStatus.REQUESTED);

        gradeItemRecorder.recalculateProgramEnrollmentCondition(setup.enrollment().getId());

        assertThat(statusOf(setup)).isEqualTo(EnrollmentStatus.APPROVED);
        assertThat(outdatedEvents()).isZero();
    }
}

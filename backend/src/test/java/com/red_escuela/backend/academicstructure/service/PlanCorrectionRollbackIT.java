package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.CycleTestFixtures;
import com.red_escuela.backend.academicstructure.domain.PlanCorrectionType;
import com.red_escuela.backend.academicstructure.domain.RequirementType;
import com.red_escuela.backend.academicstructure.dto.PlanCorrectionPreviewResponse;
import com.red_escuela.backend.academicstructure.dto.PlanCorrectionRequest;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanStatus;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectPrerequisite;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.exception.PlanCorrectionStalePreviewException;
import com.red_escuela.backend.academicstructure.exception.PlanHasOpenTransferBatchException;
import com.red_escuela.backend.config.AbstractIntegrationTest;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.identity.entity.Institution;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.identity.entity.StudentOnboardingStatus;
import com.red_escuela.backend.shared.domain.StatusType;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class PlanCorrectionRollbackIT extends AbstractIntegrationTest {

    private static final String VALID_REASON = "Correlativa cargada por error";

    @Autowired
    private PlanCorrectionPreviewer previewer;
    @Autowired
    private PlanCorrectionConfirmer confirmer;
    @Autowired
    private EntityManager entityManager;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private PlatformTransactionManager transactionManager;
    @Autowired
    private PlanStructureFingerprinter fingerprinter;

    private Long actorPersonId;
    private Long studentPersonId;
    private Long institutionId;
    private Long programId;
    private Long planId;
    private Long otherPlanId;
    private Long subjectAId;
    private Long subjectBId;
    private Long prerequisiteId;
    private Long enrollmentId;

    @BeforeEach
    void seedPlanWithPrerequisiteAndStudent() {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            var fixtures = new CycleTestFixtures(entityManager);
            Person actor = fixtures.person();
            Person studentPerson = fixtures.person();
            Program program = fixtures.program();
            CurriculumPlan plan = CurriculumPlan.initialVersionOf(program, LocalDate.of(2020, 1, 1));
            entityManager.persist(plan);
            CurriculumPlan otherPlan = CurriculumPlan.draftVersionOf(program, 2, "Plan v2", LocalDate.of(2030, 1, 1),
                    3, 0, null);
            entityManager.persist(otherPlan);
            ProgramSubject subjectA = programSubject(program, plan, fixtures.subject(), 1);
            ProgramSubject subjectB = programSubject(program, plan, fixtures.subject(), 2);
            ProgramSubjectPrerequisite prerequisite = new ProgramSubjectPrerequisite();
            prerequisite.setProgramSubject(subjectB);
            prerequisite.setPrerequisiteProgramSubject(subjectA);
            prerequisite.setRequirementType(RequirementType.APPROVED);
            entityManager.persist(prerequisite);
            Institution institution = new Institution();
            institution.setName("Instituto de prueba");
            entityManager.persist(institution);
            Student student = new Student();
            student.setPerson(studentPerson);
            student.setInstitution(institution);
            student.setOnboardingStatus(StudentOnboardingStatus.CONFIRMADO);
            entityManager.persist(student);
            ProgramEnrollment programEnrollment = new ProgramEnrollment();
            programEnrollment.setStudent(student);
            programEnrollment.setProgram(program);
            programEnrollment.setPlan(plan);
            programEnrollment.setStatus(ProgramEnrollmentStatus.ENROLLED);
            programEnrollment.setEnrollmentDate(LocalDateTime.now());
            entityManager.persist(programEnrollment);
            entityManager.flush();
            actorPersonId = actor.getId();
            studentPersonId = studentPerson.getId();
            institutionId = institution.getId();
            programId = program.getId();
            planId = plan.getId();
            otherPlanId = otherPlan.getId();
            subjectAId = subjectA.getId();
            subjectBId = subjectB.getId();
            prerequisiteId = prerequisite.getId();
            enrollmentId = programEnrollment.getId();
        });
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(String.valueOf(actorPersonId), "n/a", List.of()));
    }

    @AfterEach
    void cleanUp() {
        SecurityContextHolder.clearContext();
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            jdbc.update("delete from plan_structure_correction where plan_id = ?", planId);
            jdbc.update("delete from plan_transition_batch where from_plan_id = ? or to_plan_id = ?", planId, planId);
            jdbc.update("delete from curriculum_plan_mapping where from_plan_id = ? or to_plan_id = ?", planId,
                    planId);
            jdbc.update("delete from program_enrollment where id = ?", enrollmentId);
            jdbc.update("delete from student where person_id = ?", studentPersonId);
            jdbc.update("delete from program_subject_prerequisite where program_subject_id in (?, ?)", subjectAId,
                    subjectBId);
            jdbc.update("delete from program_subject where plan_id = ?", planId);
            jdbc.update("delete from curriculum_plan where program_id = ?", programId);
            jdbc.update("delete from program where id = ?", programId);
            jdbc.update("delete from institution where id = ?", institutionId);
        });
    }

    @Test
    void previewRemovingPrerequisiteReportsStudentAndRollsBackEverything() {
        PlanCorrectionPreviewResponse response = previewer.preview(planId, removePrerequisite(null, null));

        assertThat(response.canNowEnroll().count()).isEqualTo(1);
        assertThat(response.canNowEnroll().all().get(0).programEnrollmentId()).isEqualTo(enrollmentId);
        assertThat(prerequisiteRowsCount()).isEqualTo(1);
        assertThat(correctionRowsCount()).isZero();
    }

    @Test
    void confirmWithPreviewFingerprintRemovesPrerequisiteAndRecordsTheCorrection() {
        String fingerprint = previewer.preview(planId, removePrerequisite(null, null)).fingerprint();

        confirmer.confirm(planId, removePrerequisite(VALID_REASON, fingerprint));

        assertThat(prerequisiteRowsCount()).isZero();
        assertThat(correctionRowsCount()).isEqualTo(1);
        var row = jdbc.queryForMap("select hardens, actor_person_id, can_now_enroll_count, reason "
                + "from plan_structure_correction where plan_id = ?", planId);
        assertThat(row.get("hardens")).isEqualTo(false);
        assertThat(row.get("actor_person_id")).isEqualTo(actorPersonId);
        assertThat(row.get("can_now_enroll_count")).isEqualTo(1);
        assertThat(row.get("reason")).isEqualTo(VALID_REASON);
    }

    @Test
    void confirmWithStaleFingerprintFailsAndChangesNothing() {
        String staleFingerprint = previewer.preview(planId, removePrerequisite(null, null)).fingerprint();
        jdbc.update("update curriculum_plan set name = 'Plan renombrado' where id = ?", planId);
        assertThat(fingerprinter.of(planId)).isNotEqualTo(staleFingerprint);

        assertThatThrownBy(() -> confirmer.confirm(planId, removePrerequisite(VALID_REASON, staleFingerprint)))
                .isInstanceOf(PlanCorrectionStalePreviewException.class);

        assertThat(prerequisiteRowsCount()).isEqualTo(1);
        assertThat(correctionRowsCount()).isZero();
    }

    @Test
    void confirmWithSubmittedTransferBatchFailsAndChangesNothing() {
        String fingerprint = previewer.preview(planId, removePrerequisite(null, null)).fingerprint();
        insertSubmittedTransferBatch();

        assertThatThrownBy(() -> confirmer.confirm(planId, removePrerequisite(VALID_REASON, fingerprint)))
                .isInstanceOf(PlanHasOpenTransferBatchException.class);

        assertThat(prerequisiteRowsCount()).isEqualTo(1);
        assertThat(correctionRowsCount()).isZero();
    }

    private PlanCorrectionRequest removePrerequisite(String reason, String fingerprint) {
        return new PlanCorrectionRequest(PlanCorrectionType.REMOVE_PREREQUISITE, prerequisiteId, null, null, null,
                null, null, null, null, null, reason, fingerprint);
    }

    private ProgramSubject programSubject(Program program, CurriculumPlan plan, Subject subject, int sortOrder) {
        ProgramSubject programSubject = new ProgramSubject();
        programSubject.setProgram(program);
        programSubject.setPlan(plan);
        programSubject.setSubject(subject);
        programSubject.setCredits(4);
        programSubject.setCurricularYear(1);
        programSubject.setSortOrder(sortOrder);
        programSubject.setStatus(StatusType.ACTIVE);
        entityManager.persist(programSubject);
        return programSubject;
    }

    private void insertSubmittedTransferBatch() {
        Long mappingId = jdbc.queryForObject("""
                insert into curriculum_plan_mapping (from_plan_id, to_plan_id, version, status, created_at)
                values (?, ?, 1, 'DRAFT', now()) returning id
                """, Long.class, planId, otherPlanId);
        jdbc.update("""
                insert into plan_transition_batch (from_plan_id, to_plan_id, mapping_id, status, created_by_id,
                    created_at)
                values (?, ?, ?, 'SUBMITTED', ?, now())
                """, planId, otherPlanId, mappingId, actorPersonId);
    }

    private int prerequisiteRowsCount() {
        return jdbc.queryForObject("select count(*) from program_subject_prerequisite where id = ?", Integer.class,
                prerequisiteId);
    }

    private int correctionRowsCount() {
        return jdbc.queryForObject("select count(*) from plan_structure_correction where plan_id = ?", Integer.class,
                planId);
    }
}

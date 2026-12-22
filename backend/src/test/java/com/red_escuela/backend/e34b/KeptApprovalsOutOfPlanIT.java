package com.red_escuela.backend.e34b;

import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.enrollment.api.ApprovedSubjectView;
import com.red_escuela.backend.enrollment.api.ProgramProgressReader;
import com.red_escuela.backend.enrollment.api.ProgramProgressView;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollment;
import com.red_escuela.backend.enrollment.entity.ProgramEnrollmentStatus;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.shared.domain.Grade;
import com.red_escuela.backend.shared.domain.StatusType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class KeptApprovalsOutOfPlanIT extends ReproductionFixture {

    @Autowired
    private ProgramProgressReader programProgressReader;

    private ProgramEnrollment enrollment;

    @BeforeEach
    void enrollmentMovedToAPlanWithoutAnApprovedSubject() {
        Program program = program(4);
        Subject algebra = subject("Algebra");
        programSubject(program, algebra, 4, StatusType.ACTIVE);
        enrollment = programEnrollment(student(), program, ProgramEnrollmentStatus.ENROLLED);
        Term term = term(LocalDateTime.of(2026, 3, 1, 0, 0), LocalDateTime.of(2026, 7, 1, 0, 0));
        SubjectSectionEnrollment approved = sectionEnrollment(enrollment, section(algebra, term), EnrollmentStatus.APPROVED);
        approved.setFinalScore(Grade.of(new BigDecimal("8.00")));
        approved.setFinalScoreDate(LocalDate.of(2026, 7, 1));
        entityManager.flush();

        enrollment.getPlan().expire(LocalDate.of(2026, 7, 31), null);
        entityManager.flush();
        CurriculumPlan planTwo = CurriculumPlan.draftVersionOf(program, 2, "Plan 2", LocalDate.of(2026, 8, 1), 3, 10, null);
        planTwo.activate();
        entityManager.persist(planTwo);
        ProgramSubject replacement = new ProgramSubject();
        replacement.setProgram(program);
        replacement.setPlan(planTwo);
        replacement.setSubject(subject("Geometria"));
        replacement.setCredits(6);
        replacement.setCurricularYear(1);
        replacement.setStatus(StatusType.ACTIVE);
        entityManager.persist(replacement);
        enrollment.setPlan(planTwo);
        flushAndClear();
    }

    @Test
    void approvalOfASubjectMissingFromTheCurrentPlanStaysListedWithoutCredits() {
        List<ApprovedSubjectView> approved = programProgressReader.listApprovedSubjectsWithSource(enrollment.getId());

        assertThat(approved).hasSize(1);
        assertThat(approved.get(0).keptOutOfPlan()).isTrue();
        assertThat(approved.get(0).subject().subjectName()).isEqualTo("Algebra");
        assertThat(approved.get(0).subject().credits()).isZero();
    }

    @Test
    void approvalOutsideTheCurrentPlanAddsNoCreditsAndDoesNotCompleteTheProgram() {
        ProgramProgressView progress = programProgressReader.calculateProgress(enrollment.getId());

        assertThat(progress.accumulatedCredits()).isZero();
        assertThat(progress.eligibleToComplete()).isFalse();
        assertThat(programProgressReader.listApprovedSubjects(enrollment.getId())).isEmpty();
    }
}

package com.red_escuela.backend.evaluation.entity;

import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.evaluation.dto.SectionEvaluationConfigResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EvaluationConfigSubmissionWindowReproductionTest {

    private static final LocalDateTime TERM_START = LocalDateTime.of(2027, 3, 1, 0, 0);
    private static final int DUE_DAYS = 15;

    private static SectionEvaluationConfig draftConfig() {
        Term term = new Term();
        term.setStartDate(TERM_START);
        term.setEndDate(TERM_START.plusMonths(4));
        Subject subject = new Subject();
        subject.setName("Matematica");
        SubjectSection section = new SubjectSection();
        section.setTerm(term);
        section.setSubject(subject);
        section.setName("A");
        SectionEvaluationConfig config = new SectionEvaluationConfig();
        config.setSubjectSection(section);
        config.setStatus(SectionEvaluationConfigStatus.DRAFT);
        return config;
    }

    @Test
    void submissionIsOnTimeUntilTheAnnouncedEvaluationConfigDeadline() {
        SectionEvaluationConfig config = draftConfig();
        LocalDate announcedDeadline = SectionEvaluationConfigResponse.from(config, null, List.of())
                .withEvaluationConfigDueDays(DUE_DAYS).evaluationConfigDeadline();
        LocalDateTime insideAnnouncedWindow = TERM_START.plusDays(5).withHour(10);

        assertThat(announcedDeadline).isEqualTo(TERM_START.toLocalDate().plusDays(DUE_DAYS));
        assertThat(insideAnnouncedWindow.toLocalDate()).isBeforeOrEqualTo(announcedDeadline);
        assertThat(config.withEvaluationConfigDueDays(DUE_DAYS).wouldBeMarkedLate(insideAnnouncedWindow)).isFalse();
    }

    @Test
    void submissionBecomesLateTheDayAfterTheAnnouncedDeadline() {
        SectionEvaluationConfig config = draftConfig().withEvaluationConfigDueDays(DUE_DAYS);
        LocalDateTime lastDay = TERM_START.plusDays(DUE_DAYS).withHour(23).withMinute(59);

        assertThat(config.wouldBeMarkedLate(lastDay)).isFalse();
        assertThat(config.wouldBeMarkedLate(lastDay.plusMinutes(1))).isTrue();
    }

    @Test
    void lateMarkSetOnSubmissionIsNotRecalculatedWhenTheDeadlineChanges() {
        SectionEvaluationConfig config = draftConfig().withEvaluationConfigDueDays(DUE_DAYS);

        config.submitForApproval(TERM_START.plusDays(DUE_DAYS + 1));
        config.withEvaluationConfigDueDays(100);

        assertThat(config.isSubmittedAfterDeadline()).isTrue();
        assertThat(config.wouldBeMarkedLate(TERM_START)).isTrue();
    }

    @Test
    void resubmissionAfterARejectionKeepsTheMarkOfTheDraftSubmission() {
        SectionEvaluationConfig onTime = draftConfig().withEvaluationConfigDueDays(DUE_DAYS);
        onTime.submitForApproval(TERM_START);
        onTime.setStatus(SectionEvaluationConfigStatus.REJECTED);
        SectionEvaluationConfig late = draftConfig().withEvaluationConfigDueDays(DUE_DAYS);
        late.submitForApproval(TERM_START.plusDays(DUE_DAYS + 1));
        late.setStatus(SectionEvaluationConfigStatus.REJECTED);

        onTime.submitForApproval(TERM_START.plusDays(DUE_DAYS + 30));
        late.withEvaluationConfigDueDays(100).submitForApproval(TERM_START.plusDays(DUE_DAYS + 30));

        assertThat(onTime.isSubmittedAfterDeadline()).isFalse();
        assertThat(late.isSubmittedAfterDeadline()).isTrue();
    }
}

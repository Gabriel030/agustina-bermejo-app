package com.red_escuela.backend.evaluation.api;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.SectionEvaluationConfig;
import com.red_escuela.backend.evaluation.entity.SectionEvaluationConfigStatus;
import com.red_escuela.backend.evaluation.repository.SectionEvaluationConfigRepository;
import com.red_escuela.backend.evaluation.repository.EvaluationSchemeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;

@ExtendWith(MockitoExtension.class)
class SectionEvaluationDatesFinderTest {

    @Mock
    private SectionEvaluationConfigRepository configRepository;

    @Mock
    private EvaluationSchemeRepository schemeRepository;

    private SectionEvaluationDatesFinder finder;

    @BeforeEach
    void setUp() {
        finder = new SectionEvaluationDatesFinder(configRepository, schemeRepository);
    }

    private SectionEvaluationConfig programConfig(Long sectionId) {
        SubjectSection section = mock(SubjectSection.class);
        when(section.getId()).thenReturn(sectionId);
        lenient().when(section.getEvaluationSchemeId()).thenReturn(3L);
        SectionEvaluationConfig config = new SectionEvaluationConfig();
        config.setSubjectSection(section);
        config.setStatus(SectionEvaluationConfigStatus.APPROVED);
        return config;
    }

    private EvaluationScheme scheme(int exams, boolean hasFinal) {
        EvaluationScheme scheme = mock(EvaluationScheme.class);
        when(scheme.getExamCountExpected()).thenReturn(exams);
        when(scheme.getHasFinal()).thenReturn(hasFinal);
        return scheme;
    }

    @Test
    void sectionWithoutApprovedConfigIsUnpublished() {
        when(configRepository.findBySubjectSectionIdInAndStatus(List.of(5L), SectionEvaluationConfigStatus.APPROVED))
                .thenReturn(List.of());

        SectionEvaluationDatesView view = finder.findPublished(SectionKind.PROGRAM, 5L);

        assertThat(view.published()).isFalse();
        assertThat(view.dates()).isEmpty();
        verify(configRepository, never()).findByCourseSectionIdInAndStatus(any(), any());
    }

    @Test
    void approvedConfigListsTpsExamsAndFinalsInChronologicalOrder() {
        SectionEvaluationConfig config = programConfig(5L);
        config.setTpCount(2);
        config.setTp1DueDate(LocalDate.of(2027, 3, 12));
        config.setTp2DueDate(LocalDate.of(2027, 4, 16));
        config.setExam1Date(LocalDate.of(2027, 3, 26));
        config.setExam2Date(LocalDate.of(2027, 4, 30));
        config.setFinalCall1Date(LocalDate.of(2027, 7, 2));
        config.setFinalCall2Date(LocalDate.of(2027, 7, 16));
        when(configRepository.findBySubjectSectionIdInAndStatus(List.of(5L), SectionEvaluationConfigStatus.APPROVED))
                .thenReturn(List.of(config));
        EvaluationScheme scheme = scheme(2, true);
        when(schemeRepository.findById(3L)).thenReturn(Optional.of(scheme));

        SectionEvaluationDatesView view = finder.findPublished(SectionKind.PROGRAM, 5L);

        assertThat(view.published()).isTrue();
        assertThat(view.dates()).extracting(EvaluationDateView::kind, EvaluationDateView::sequence)
                .containsExactly(
                        org.assertj.core.api.Assertions.tuple("TP", 1), org.assertj.core.api.Assertions.tuple("EXAM", 1),
                        org.assertj.core.api.Assertions.tuple("TP", 2), org.assertj.core.api.Assertions.tuple("EXAM", 2),
                        org.assertj.core.api.Assertions.tuple("FINAL", 1), org.assertj.core.api.Assertions.tuple("FINAL", 2));
    }

    @Test
    void expectedEvaluationWithoutDateIsKeptWithNullDateAtTheEnd() {
        SectionEvaluationConfig config = programConfig(5L);
        config.setTpCount(0);
        config.setExam1Date(LocalDate.of(2027, 3, 26));
        when(configRepository.findBySubjectSectionIdInAndStatus(List.of(5L), SectionEvaluationConfigStatus.APPROVED))
                .thenReturn(List.of(config));
        EvaluationScheme scheme = scheme(2, true);
        when(schemeRepository.findById(3L)).thenReturn(Optional.of(scheme));

        List<EvaluationDateView> dates = finder.findPublished(SectionKind.PROGRAM, 5L).dates();

        assertThat(dates).hasSize(3);
        assertThat(dates.get(0).date()).isEqualTo(LocalDate.of(2027, 3, 26));
        assertThat(dates.subList(1, 3)).extracting(EvaluationDateView::date).containsOnlyNulls();
    }

    @Test
    void courseSectionsAreResolvedThroughTheCourseRepository() {
        CourseSubjectSection section = mock(CourseSubjectSection.class);
        when(section.getId()).thenReturn(9L);
        SectionEvaluationConfig config = new SectionEvaluationConfig();
        config.setCourseSection(section);
        config.setStatus(SectionEvaluationConfigStatus.APPROVED);
        config.setTpCount(1);
        config.setTp1DueDate(LocalDate.of(2027, 5, 5));
        when(configRepository.findByCourseSectionIdInAndStatus(List.of(9L), SectionEvaluationConfigStatus.APPROVED))
                .thenReturn(List.of(config));
        when(section.getEvaluationSchemeId()).thenReturn(null);

        Map<Long, SectionEvaluationDatesView> result = finder.findPublishedOfCourseSections(List.of(9L));

        assertThat(result.get(9L).dates()).hasSize(1);
    }
}

package com.red_escuela.backend.evaluation.api;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.SectionEvaluationConfig;
import com.red_escuela.backend.evaluation.entity.SectionEvaluationConfigStatus;
import com.red_escuela.backend.evaluation.repository.SectionEvaluationConfigRepository;
import com.red_escuela.backend.evaluation.repository.EvaluationSchemeRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
@Transactional(readOnly = true)
public class SectionEvaluationDatesFinder {

    private static final int MAX_EXAMS = 4;
    private static final int MAX_TPS = 3;

    private static final Comparator<EvaluationDateView> CHRONOLOGICAL = Comparator
            .comparing(EvaluationDateView::date, Comparator.nullsLast(Comparator.naturalOrder()))
            .thenComparing(EvaluationDateView::kind)
            .thenComparing(EvaluationDateView::sequence);

    private final SectionEvaluationConfigRepository configRepository;
    private final EvaluationSchemeRepository schemeRepository;

    public SectionEvaluationDatesFinder(SectionEvaluationConfigRepository configRepository,
                                        EvaluationSchemeRepository schemeRepository) {
        this.configRepository = configRepository;
        this.schemeRepository = schemeRepository;
    }

    public SectionEvaluationDatesView findPublished(SectionKind kind, Long sectionId) {
        Map<Long, SectionEvaluationDatesView> found = kind == SectionKind.COURSE
                ? findPublishedOfCourseSections(List.of(sectionId))
                : findPublishedOfProgramSections(List.of(sectionId));
        return found.getOrDefault(sectionId, SectionEvaluationDatesView.unpublished());
    }

    public Map<Long, SectionEvaluationDatesView> findPublishedOfProgramSections(Collection<Long> sectionIds) {
        Map<Long, SectionEvaluationDatesView> result = new HashMap<>();
        if (!sectionIds.isEmpty()) {
            configRepository.findBySubjectSectionIdInAndStatus(sectionIds, SectionEvaluationConfigStatus.APPROVED)
                    .forEach(config -> result.put(config.getSubjectSection().getId(), viewOf(config)));
        }
        return result;
    }

    public Map<Long, SectionEvaluationDatesView> findPublishedOfCourseSections(Collection<Long> sectionIds) {
        Map<Long, SectionEvaluationDatesView> result = new HashMap<>();
        if (!sectionIds.isEmpty()) {
            configRepository.findByCourseSectionIdInAndStatus(sectionIds, SectionEvaluationConfigStatus.APPROVED)
                    .forEach(config -> result.put(config.getCourseSection().getId(), viewOf(config)));
        }
        return result;
    }

    private EvaluationScheme schemeOf(SectionEvaluationConfig config) {
        Long schemeId = config.isOwnedByCourseSection()
                ? config.getCourseSection().getEvaluationSchemeId()
                : config.getSubjectSection().getEvaluationSchemeId();
        return schemeId == null ? null : schemeRepository.findById(schemeId).orElse(null);
    }

    private SectionEvaluationDatesView viewOf(SectionEvaluationConfig config) {
        EvaluationScheme scheme = schemeOf(config);
        List<EvaluationDateView> dates = new ArrayList<>();
        List<LocalDate> tpDates = Arrays.asList(config.getTp1DueDate(), config.getTp2DueDate(), config.getTp3DueDate());
        int tpCount = Math.min(config.getTpCount() == null ? 0 : config.getTpCount(), MAX_TPS);
        for (int index = 0; index < tpCount; index++) {
            dates.add(new EvaluationDateView(EvaluationDateView.TP, index + 1, tpDates.get(index)));
        }
        List<LocalDate> examDates = Arrays.asList(
                config.getExam1Date(), config.getExam2Date(), config.getExam3Date(), config.getExam4Date());
        int examCount = scheme == null || scheme.getExamCountExpected() == null
                ? (int) examDates.stream().filter(date -> date != null).count()
                : Math.min(scheme.getExamCountExpected(), MAX_EXAMS);
        for (int index = 0; index < examCount; index++) {
            dates.add(new EvaluationDateView(EvaluationDateView.EXAM, index + 1, examDates.get(index)));
        }
        boolean hasFinal = scheme != null && Boolean.TRUE.equals(scheme.getHasFinal());
        if (hasFinal || config.getFinalCall1Date() != null) {
            dates.add(new EvaluationDateView(EvaluationDateView.FINAL, 1, config.getFinalCall1Date()));
        }
        if (config.getFinalCall2Date() != null) {
            dates.add(new EvaluationDateView(EvaluationDateView.FINAL, 2, config.getFinalCall2Date()));
        }
        dates.sort(CHRONOLOGICAL);
        return new SectionEvaluationDatesView(true, List.copyOf(dates));
    }
}

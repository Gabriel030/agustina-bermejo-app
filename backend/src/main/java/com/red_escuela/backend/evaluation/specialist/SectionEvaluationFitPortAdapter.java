package com.red_escuela.backend.evaluation.specialist;

import com.red_escuela.backend.academicstructure.domain.EvaluationSchemeShape;
import com.red_escuela.backend.academicstructure.domain.LoadedGradesProfile;
import com.red_escuela.backend.academicstructure.api.SectionEvaluationFitPort;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.evaluation.entity.ClosureStatus;
import com.red_escuela.backend.evaluation.entity.EvaluationScheme;
import com.red_escuela.backend.evaluation.entity.GradeItemType;
import com.red_escuela.backend.evaluation.exception.EvaluationSchemeNotFoundException;
import com.red_escuela.backend.evaluation.repository.CommissionClosureRepository;
import com.red_escuela.backend.evaluation.repository.EvaluationSchemeRepository;
import com.red_escuela.backend.evaluation.repository.GradeItemRepository;
import java.util.Collection;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class SectionEvaluationFitPortAdapter implements SectionEvaluationFitPort {

    private final EvaluationSchemeRepository evaluationSchemeRepository;
    private final GradeItemRepository gradeItemRepository;
    private final CommissionClosureRepository commissionClosureRepository;

    public SectionEvaluationFitPortAdapter(EvaluationSchemeRepository evaluationSchemeRepository,
                                           GradeItemRepository gradeItemRepository,
                                           CommissionClosureRepository commissionClosureRepository) {
        this.evaluationSchemeRepository = evaluationSchemeRepository;
        this.gradeItemRepository = gradeItemRepository;
        this.commissionClosureRepository = commissionClosureRepository;
    }

    @Override
    public EvaluationSchemeShape requireEvaluationSchemeShape(Long evaluationSchemeId) {
        EvaluationScheme scheme = evaluationSchemeRepository.findById(evaluationSchemeId)
                .orElseThrow(() -> new EvaluationSchemeNotFoundException(evaluationSchemeId));
        int courseworkCount = Optional.ofNullable(scheme.getTpCountExpected()).orElse(0);
        return new EvaluationSchemeShape(scheme.getExamCountExpected(), courseworkCount, Boolean.TRUE.equals(scheme.getHasFinal()));
    }

    @Override
    public LoadedGradesProfile findLoadedGradesOfProgramSections(Collection<Long> sectionIds) {
        if (sectionIds.isEmpty()) {
            return LoadedGradesProfile.none();
        }
        int highestExam = highestGradedNumber(sectionIds, GradeItemType.EXAM);
        int highestCoursework = highestGradedNumber(sectionIds, GradeItemType.TP);
        boolean finalLoaded = gradeItemRepository.existsGradedOfTypeByProgramSections(sectionIds, GradeItemType.FINAL);
        return new LoadedGradesProfile(highestExam, highestCoursework, finalLoaded);
    }

    @Override
    public boolean anyProgramSectionClosed(Collection<Long> sectionIds) {
        if (sectionIds.isEmpty()) {
            return false;
        }
        return commissionClosureRepository.existsBySectionKindAndSectionIdInAndStatus(SectionKind.PROGRAM, sectionIds,
                ClosureStatus.CLOSED);
    }

    private int highestGradedNumber(Collection<Long> sectionIds, GradeItemType type) {
        return Optional.ofNullable(gradeItemRepository.findHighestGradedSequenceNumberByProgramSections(sectionIds, type)).orElse(0);
    }
}

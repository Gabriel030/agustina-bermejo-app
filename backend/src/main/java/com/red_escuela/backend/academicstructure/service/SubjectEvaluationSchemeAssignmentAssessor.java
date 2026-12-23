package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.EvaluationSchemeShape;
import com.red_escuela.backend.academicstructure.domain.LoadedGradesProfile;
import com.red_escuela.backend.academicstructure.api.SectionEvaluationFitPort;
import com.red_escuela.backend.academicstructure.domain.SubjectEvaluationAssignmentBlockReason;
import com.red_escuela.backend.academicstructure.dto.SubjectEvaluationAssignmentItem;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.SubjectStatus;
import com.red_escuela.backend.academicstructure.repository.SubjectRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectSectionRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class SubjectEvaluationSchemeAssignmentAssessor {

    private final SubjectRepository subjectRepository;
    private final SubjectSectionRepository subjectSectionRepository;
    private final SectionEvaluationFitPort evaluationFitPort;

    public SubjectEvaluationSchemeAssignmentAssessor(SubjectRepository subjectRepository,
                                                     SubjectSectionRepository subjectSectionRepository,
                                                     SectionEvaluationFitPort evaluationFitPort) {
        this.subjectRepository = subjectRepository;
        this.subjectSectionRepository = subjectSectionRepository;
        this.evaluationFitPort = evaluationFitPort;
    }

    @Transactional(readOnly = true)
    public EvaluationSchemeShape requireSchemeShape(Long evaluationSchemeId) {
        return evaluationFitPort.requireEvaluationSchemeShape(evaluationSchemeId);
    }

    @Transactional(readOnly = true)
    public SubjectEvaluationAssignmentItem assess(Long subjectId, Long evaluationSchemeId, EvaluationSchemeShape shape) {
        Optional<Subject> found = subjectRepository.findById(subjectId);
        if (found.isEmpty()) {
            return SubjectEvaluationAssignmentItem.notFound(subjectId);
        }
        Subject subject = found.get();
        List<Long> sectionIds = subjectSectionRepository.findBySubjectId(subjectId).stream().map(SubjectSection::getId).toList();
        LoadedGradesProfile profile = evaluationFitPort.findLoadedGradesOfProgramSections(sectionIds);
        return blockReasonOf(subject, evaluationSchemeId, sectionIds, profile, shape)
                .map(reason -> SubjectEvaluationAssignmentItem.blocked(subject, reason, profile))
                .orElseGet(() -> SubjectEvaluationAssignmentItem.assignable(subject, profile));
    }

    private Optional<SubjectEvaluationAssignmentBlockReason> blockReasonOf(Subject subject, Long evaluationSchemeId,
                                                                           List<Long> sectionIds, LoadedGradesProfile profile,
                                                                           EvaluationSchemeShape shape) {
        if (subject.getStatus() == SubjectStatus.PENDING_APPROVAL) {
            return Optional.of(SubjectEvaluationAssignmentBlockReason.SUBJECT_UNDER_REVIEW);
        }
        if (evaluationSchemeId.equals(subject.getEvaluationSchemeId())) {
            return Optional.of(SubjectEvaluationAssignmentBlockReason.SCHEME_ALREADY_ASSIGNED);
        }
        if (evaluationFitPort.anyProgramSectionClosed(sectionIds)) {
            return Optional.of(SubjectEvaluationAssignmentBlockReason.SECTIONS_CLOSED);
        }
        if (!profile.admittedBy(shape)) {
            return Optional.of(SubjectEvaluationAssignmentBlockReason.INCOMPATIBLE_GRADES);
        }
        return Optional.empty();
    }
}

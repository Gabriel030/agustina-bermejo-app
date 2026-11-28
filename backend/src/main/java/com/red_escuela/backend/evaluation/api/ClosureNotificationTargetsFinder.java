package com.red_escuela.backend.evaluation.api;

import com.red_escuela.backend.academicstructure.api.SectionFinder;
import com.red_escuela.backend.academicstructure.api.SectionInstructorFinder;
import com.red_escuela.backend.academicstructure.api.SectionInstructorView;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.enrollment.api.PrerequisiteBatchQuery;
import com.red_escuela.backend.enrollment.api.ProgramPrerequisiteBatchEvaluator;
import com.red_escuela.backend.enrollment.api.SectionEnrollmentFinder;
import com.red_escuela.backend.evaluation.entity.ClosureFinalCondition;
import com.red_escuela.backend.evaluation.entity.CommissionClosure;
import com.red_escuela.backend.evaluation.entity.CommissionClosureStudent;
import com.red_escuela.backend.evaluation.exception.ClosureNotFoundException;
import com.red_escuela.backend.evaluation.repository.CommissionClosureRepository;
import com.red_escuela.backend.evaluation.repository.CommissionClosureStudentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@Transactional(readOnly = true)
public class ClosureNotificationTargetsFinder {

    private final CommissionClosureRepository closureRepository;
    private final CommissionClosureStudentRepository closureStudentRepository;
    private final SectionFinder sectionFinder;
    private final SectionInstructorFinder sectionInstructorFinder;
    private final SectionEnrollmentFinder sectionEnrollmentFinder;
    private final ProgramPrerequisiteBatchEvaluator prerequisiteBatchEvaluator;

    public ClosureNotificationTargetsFinder(CommissionClosureRepository closureRepository,
            CommissionClosureStudentRepository closureStudentRepository, SectionFinder sectionFinder,
            SectionInstructorFinder sectionInstructorFinder, SectionEnrollmentFinder sectionEnrollmentFinder,
            ProgramPrerequisiteBatchEvaluator prerequisiteBatchEvaluator) {
        this.prerequisiteBatchEvaluator = prerequisiteBatchEvaluator;
        this.closureRepository = closureRepository;
        this.closureStudentRepository = closureStudentRepository;
        this.sectionFinder = sectionFinder;
        this.sectionInstructorFinder = sectionInstructorFinder;
        this.sectionEnrollmentFinder = sectionEnrollmentFinder;
    }

    public ClosureNotificationTargets findClosureTargets(Long closureId) {
        CommissionClosure closure = closureRepository.findById(closureId).orElseThrow(() -> new ClosureNotFoundException(closureId));
        SectionKind kind = closure.getSectionKind();
        Map<Long, Long> personByEnrollment = studentPersonsOf(kind, closure.getSectionId());
        List<ClosureStudentNotificationTarget> students = new ArrayList<>();
        List<CommissionClosureStudent> closureStudents = closureStudentRepository.findByClosureId(closureId);
        Map<Long, List<String>> pendingRequirements = pendingRequirementsOf(kind, closure.getSectionId(), closureStudents);
        int promoted = 0;
        int goingToFinal = 0;
        int promotedPendingRequirements = 0;
        for (CommissionClosureStudent row : closureStudents) {
            Long personId = personByEnrollment.get(row.getEnrollmentId());
            if (personId == null || row.getFinalCondition() == null) {
                continue;
            }
            ClosureFinalCondition condition = row.getFinalCondition();
            students.add(new ClosureStudentNotificationTarget(personId, resultLabelOf(condition,
                    pendingRequirements.getOrDefault(row.getEnrollmentId(), List.of()))));
            promoted += condition == ClosureFinalCondition.PROMOTES ? 1 : 0;
            goingToFinal += condition == ClosureFinalCondition.GOES_TO_FINAL ? 1 : 0;
            promotedPendingRequirements += condition == ClosureFinalCondition.PROMOTION_CONDITIONAL ? 1 : 0;
        }
        return new ClosureNotificationTargets(findSectionLabel(kind, closure.getSectionId()), closure.getReportNumber(),
                closure.getReportVersion(), findInstructorPersonIds(kind, closure.getSectionId()), students, promoted, goingToFinal,
                promotedPendingRequirements);
    }

    public String findSectionLabel(SectionKind kind, Long sectionId) {
        if (kind == SectionKind.PROGRAM) {
            var section = sectionFinder.findProgramSectionEntity(sectionId);
            return section.getSubject().getName() + " · " + section.getName();
        }
        var section = sectionFinder.findCourseSectionEntity(sectionId);
        return section.getCourseSubject().getName() + " · " + section.getName();
    }

    public List<Long> findInstructorPersonIds(SectionKind kind, Long sectionId) {
        return (kind == SectionKind.PROGRAM
                ? sectionInstructorFinder.findProgramSectionInstructors(sectionId)
                : sectionInstructorFinder.findCourseSectionInstructors(sectionId)).stream()
                .map(SectionInstructorView::personId)
                .distinct()
                .toList();
    }

    private Map<Long, Long> studentPersonsOf(SectionKind kind, Long sectionId) {
        Map<Long, Long> persons = new HashMap<>();
        if (kind == SectionKind.PROGRAM) {
            sectionEnrollmentFinder.findMembersWithStudentInProgramSection(sectionId)
                    .forEach(enrollment -> persons.put(enrollment.getId(), enrollment.getStudent().getPerson().getId()));
        } else {
            sectionEnrollmentFinder.findMembersWithStudentInCourseSection(sectionId)
                    .forEach(enrollment -> persons.put(enrollment.getId(), enrollment.getStudent().getPerson().getId()));
        }
        return persons;
    }

    private Map<Long, List<String>> pendingRequirementsOf(SectionKind kind, Long sectionId,
            List<CommissionClosureStudent> closureStudents) {
        if (kind != SectionKind.PROGRAM) {
            return Map.of();
        }
        Set<Long> conditionalEnrollmentIds = closureStudents.stream()
                .filter(row -> row.getFinalCondition() == ClosureFinalCondition.PROMOTION_CONDITIONAL)
                .map(CommissionClosureStudent::getEnrollmentId)
                .collect(Collectors.toSet());
        List<PrerequisiteBatchQuery> queries = sectionEnrollmentFinder.findMembersWithStudentInProgramSection(sectionId).stream()
                .filter(enrollment -> conditionalEnrollmentIds.contains(enrollment.getId()))
                .map(enrollment -> new PrerequisiteBatchQuery(
                        enrollment.getId(), enrollment.getProgramEnrollment().getId(), enrollment.subjectId()))
                .toList();
        Map<Long, List<String>> pendingRequirements = new HashMap<>();
        prerequisiteBatchEvaluator.assessAll(queries)
                .forEach((enrollmentId, result) -> pendingRequirements.put(enrollmentId, result.unmetSubjectNames()));
        return pendingRequirements;
    }

    private String resultLabelOf(ClosureFinalCondition condition, List<String> pendingRequirements) {
        return switch (condition) {
            case PROMOTES -> "Promociona";
            case PROMOTION_CONDITIONAL -> pendingRequirements.isEmpty()
                    ? "Va a final" : ApprovalPendingLabel.of(pendingRequirements);
            case GOES_TO_FINAL -> "Va a final";
            case FAILED -> "Desaprobado";
            case FREE -> "Libre";
        };
    }
}

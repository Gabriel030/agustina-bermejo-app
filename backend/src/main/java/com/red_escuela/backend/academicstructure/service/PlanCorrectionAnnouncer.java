package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.PlanCorrectionImpact;
import com.red_escuela.backend.academicstructure.api.PlanCorrectionImpact.StudentImpact;
import com.red_escuela.backend.academicstructure.api.PlanCorrectionImpact.SubjectImpact;
import com.red_escuela.backend.academicstructure.domain.PlanCorrectionType;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.events.PlanCorrectionConfirmedEvent;
import com.red_escuela.backend.academicstructure.events.PlanCorrectionConfirmedEvent.AffectedStudent;
import com.red_escuela.backend.academicstructure.events.PlanCorrectionConfirmedEvent.Effect;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
public class PlanCorrectionAnnouncer {

    private final CurriculumPlanRepository planRepository;
    private final ProgramSubjectRepository programSubjectRepository;
    private final ApplicationEventPublisher eventPublisher;

    public PlanCorrectionAnnouncer(CurriculumPlanRepository planRepository,
            ProgramSubjectRepository programSubjectRepository, ApplicationEventPublisher eventPublisher) {
        this.planRepository = planRepository;
        this.programSubjectRepository = programSubjectRepository;
        this.eventPublisher = eventPublisher;
    }

    public void announce(Long correctionId, Long planId, PlanCorrectionType type, PlanCorrectionImpact impact) {
        List<StudentImpact> affected = Stream.of(impact.nowFailing(), impact.graduationBroken(), impact.canNowEnroll())
                .flatMap(List::stream)
                .toList();
        if (affected.isEmpty()) {
            return;
        }
        String planName = planRepository.findById(planId).map(plan -> plan.getName()).orElse("");
        Map<Long, String> subjectNames = subjectNamesOf(affected);
        Map<Long, AffectedStudent> byEnrollment = new LinkedHashMap<>();
        addAll(byEnrollment, impact.nowFailing(), Effect.NOW_FAILING, subjectNames);
        addAll(byEnrollment, impact.graduationBroken(), Effect.GRADUATION_BROKEN, subjectNames);
        addAll(byEnrollment, impact.canNowEnroll(), Effect.CAN_NOW_ENROLL, subjectNames);
        eventPublisher.publishEvent(PlanCorrectionConfirmedEvent.confirmed(correctionId, planName, type.summary(),
                new ArrayList<>(byEnrollment.values())));
    }

    private static void addAll(Map<Long, AffectedStudent> byEnrollment, List<StudentImpact> impacts, Effect effect,
            Map<Long, String> subjectNames) {
        impacts.forEach(studentImpact -> byEnrollment.computeIfAbsent(studentImpact.programEnrollmentId(),
                enrollmentId -> affectedStudentOf(studentImpact, effect, subjectNames)));
    }

    private static AffectedStudent affectedStudentOf(StudentImpact studentImpact, Effect effect,
            Map<Long, String> subjectNames) {
        SubjectImpact first = studentImpact.subjects().stream().findFirst().orElse(null);
        String subjectName = first == null ? null : subjectNames.get(first.subjectId());
        String missing = first == null ? null : first.missingPrerequisiteNames().stream().findFirst().orElse(null);
        return new AffectedStudent(studentImpact.programEnrollmentId(), studentImpact.programCohortId(), effect,
                subjectName, missing);
    }

    private Map<Long, String> subjectNamesOf(List<StudentImpact> affected) {
        Set<Long> subjectIds = affected.stream()
                .flatMap(studentImpact -> studentImpact.subjects().stream())
                .map(SubjectImpact::subjectId)
                .collect(Collectors.toSet());
        return programSubjectRepository.findAllById(subjectIds).stream()
                .collect(Collectors.toMap(ProgramSubject::getId, programSubject -> programSubject.getSubject().getName(),
                        (first, second) -> first));
    }
}

package com.red_escuela.backend.enrollment.policy;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class PlanTransitionAssessmentPolicy {

    public TransitionAssessment assess(TransitionStudentFacts facts) {
        if (facts.standing() == TransitionEnrollmentStanding.WITHDRAWN) {
            return excluded();
        }
        if (facts.standing() == TransitionEnrollmentStanding.COMPLETED || facts.graduationRequestOpen()) {
            return blockedBy(TransitionCategory.EGRESO_EN_TRAMITE);
        }
        if (facts.cohortStart() == null) {
            return blockedBy(TransitionCategory.DATOS_FALTANTES);
        }
        if (!facts.cohortStart().isBefore(facts.effectiveFrom())) {
            return excluded();
        }
        if (nothingPending(facts)) {
            return excluded();
        }
        if (anySubjectNeedsToBeTakenAgain(facts)) {
            return candidate(facts);
        }
        return protectedStudent(facts);
    }

    private TransitionAssessment excluded() {
        return TransitionAssessment.of(TransitionVerdict.EXCLUDED, Set.of());
    }

    private TransitionAssessment blockedBy(TransitionCategory category) {
        return TransitionAssessment.of(TransitionVerdict.BLOCKED, Set.of(category));
    }

    private boolean nothingPending(TransitionStudentFacts facts) {
        return facts.subjects().stream().allMatch(subject -> subject.status() == TransitionCourseStatus.APPROVED);
    }

    private boolean anySubjectNeedsToBeTakenAgain(TransitionStudentFacts facts) {
        return facts.subjects().stream().anyMatch(subject -> subject.status().needsToBeTakenAgain());
    }

    private TransitionAssessment protectedStudent(TransitionStudentFacts facts) {
        Set<TransitionCategory> categories = EnumSet.of(TransitionCategory.PROTEGIDO_FALTA_FINAL);
        addOverdue(facts, categories);
        return TransitionAssessment.of(TransitionVerdict.PROTECTED, categories);
    }

    private TransitionAssessment candidate(TransitionStudentFacts facts) {
        Set<TransitionCategory> categories = EnumSet.noneOf(TransitionCategory.class);
        addSubjectCategories(facts.subjects(), categories);
        addSimulationCategories(facts.simulation(), categories);
        if (categories.isEmpty()) {
            categories.add(TransitionCategory.SIN_CAMBIOS);
        }
        addOverdue(facts, categories);
        if (facts.hasOtherEnrollment()) {
            categories.add(TransitionCategory.REINGRESO);
        }
        return TransitionAssessment.of(TransitionVerdict.CANDIDATE, categories);
    }

    private void addOverdue(TransitionStudentFacts facts, Set<TransitionCategory> categories) {
        boolean overdue = facts.expectedGraduationOn() != null && facts.today().isAfter(facts.expectedGraduationOn());
        if (overdue) {
            categories.add(TransitionCategory.FUERA_DE_PLAZO);
        }
    }

    private void addSubjectCategories(List<TransitionSubjectFact> subjects, Set<TransitionCategory> categories) {
        for (TransitionSubjectFact subject : subjects) {
            addSubjectCategory(subject, categories);
        }
    }

    private void addSubjectCategory(TransitionSubjectFact subject, Set<TransitionCategory> categories) {
        if (subject.status() == TransitionCourseStatus.IN_PROGRESS) {
            categories.add(TransitionCategory.CON_CURSADA_EN_CURSO);
        }
        if (subject.status() == TransitionCourseStatus.REGULAR_FINAL_PENDING) {
            categories.add(TransitionCategory.CON_REGULAR_SIN_FINAL);
        }
        if (subject.openExamBoard()) {
            categories.add(TransitionCategory.CON_FINAL_PENDIENTE_DE_MESA);
        }
    }

    private void addSimulationCategories(List<PendingSubjectView> simulation, Set<TransitionCategory> categories) {
        for (PendingSubjectView view : simulation) {
            addSimulationCategory(view.state(), categories);
        }
    }

    private void addSimulationCategory(PendingState state, Set<TransitionCategory> categories) {
        switch (state) {
            case NEWLY_REQUIRED -> categories.add(TransitionCategory.CON_MATERIAS_NUEVAS);
            case TRANSFERRED -> categories.add(TransitionCategory.CON_REEMPLAZOS);
            case KEPT_OUT_OF_PLAN -> categories.add(TransitionCategory.CON_APROBADAS_ELIMINADAS);
            default -> {
            }
        }
    }
}

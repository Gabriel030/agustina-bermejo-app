package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.TermType;
import com.red_escuela.backend.academicstructure.api.CurrentCurriculumPlanProvider;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SubjectRecurrence;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.exception.SubjectNotOfferableInProgramPlanException;
import com.red_escuela.backend.academicstructure.exception.SubjectRecurrenceIncompatibleWithTermException;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository;
import com.red_escuela.backend.shared.domain.StatusType;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
public class SubjectOfferingGuard {

    private final ProgramSubjectRepository programSubjectRepository;

    private final CurrentCurriculumPlanProvider currentPlanProvider;
    private final CurriculumPlanRepository curriculumPlanRepository;

    public SubjectOfferingGuard(ProgramSubjectRepository programSubjectRepository,
                                CurrentCurriculumPlanProvider currentPlanProvider,
                                CurriculumPlanRepository curriculumPlanRepository) {
        this.curriculumPlanRepository = curriculumPlanRepository;
        this.programSubjectRepository = programSubjectRepository;
        this.currentPlanProvider = currentPlanProvider;
    }

    public void requireOfferableInProgram(Long programId, Subject subject, Term term) {
        subject.requireOpenableForSections();
        ProgramSubject planEntry = offerablePlansOf(programId, term).stream()
                .map(plan -> programSubjectRepository.findByPlanIdAndSubjectId(plan.getId(), subject.getId()))
                .flatMap(Optional::stream)
                .filter(entry -> entry.getStatus() == null || entry.getStatus() == StatusType.ACTIVE)
                .findFirst()
                .orElseThrow(() -> new SubjectNotOfferableInProgramPlanException(subject.getId(), programId));
        requireRecurrenceCompatible(subject, planEntry.getSubjectRecurrence(), term.getType());
    }

    private List<CurriculumPlan> offerablePlansOf(Long programId, Term term) {
        Optional<CurriculumPlan> current = currentPlanProvider.findCurrentPlanOf(programId);
        if (current.isEmpty()) {
            return List.of();
        }
        LocalDate firstTermDay = term.getStartDate().toLocalDate();
        LocalDate lastTermDay = term.getEndDate().minusNanos(1).toLocalDate();
        List<CurriculumPlan> plans = new ArrayList<>();
        plans.add(current.get());
        plans.addAll(curriculumPlanRepository.findPublishedAfterVersionStartingBy(
                programId, current.get().getVersionNumber(), lastTermDay));
        return plans.stream().filter(plan -> plan.isNotExpiredBefore(firstTermDay)).toList();
    }

    private void requireRecurrenceCompatible(Subject subject, SubjectRecurrence recurrence, TermType termType) {
        if (recurrence == SubjectRecurrence.ANNUAL && termType != TermType.ANNUAL) {
            throw new SubjectRecurrenceIncompatibleWithTermException(subject.getId(), recurrence, termType);
        }
    }
}

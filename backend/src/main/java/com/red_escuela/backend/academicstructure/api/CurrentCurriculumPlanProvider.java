package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.entity.CurriculumPlan;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramRepository;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Optional;

@Component
public class CurrentCurriculumPlanProvider {

    private final CurriculumPlanRepository curriculumPlanRepository;
    private final ProgramRepository programRepository;
    private final PlanResolutionAssigner resolutionAssigner;
    private final Clock clock;

    public CurrentCurriculumPlanProvider(CurriculumPlanRepository curriculumPlanRepository,
                                         ProgramRepository programRepository,
                                         PlanResolutionAssigner resolutionAssigner, Clock clock) {
        this.curriculumPlanRepository = curriculumPlanRepository;
        this.programRepository = programRepository;
        this.resolutionAssigner = resolutionAssigner;
        this.clock = clock;
    }

    public CurriculumPlan currentPlanOf(Program program) {
        return findCurrentPlanOf(program.getId())
                .orElseGet(() -> createInitialPlanOf(program));
    }

    public Optional<CurriculumPlan> findCurrentPlanOf(Long programId) {
        return curriculumPlanRepository.findCurrentByProgramId(programId, LocalDate.now(clock));
    }

    public CurriculumPlan currentPlanOfAdoptingItsTotals(Program program) {
        CurriculumPlan plan = currentPlanOf(program);
        if (plan.isOpenForNewStudents(LocalDate.now(clock)) && !program.hasCurriculumTotalsOf(plan)) {
            program.adoptCurriculumTotals(plan);
        }
        return plan;
    }

    public CurriculumPlan currentPlanOfProgramId(Long programId) {
        return currentPlanOf(programRepository.getReferenceById(programId));
    }

    public CurriculumPlan planInForceOn(Long programId, LocalDate date) {
        return curriculumPlanRepository.findCurrentByProgramId(programId, date)
                .orElseGet(() -> currentPlanOfProgramId(programId));
    }

    public CurriculumPlan createInitialPlanOf(Program program) {
        LocalDate today = LocalDate.now(clock);
        return curriculumPlanRepository.save(resolutionAssigner.assign(
                CurriculumPlan.initialVersionOf(program, today), null, program.getId(), 1, today));
    }
}

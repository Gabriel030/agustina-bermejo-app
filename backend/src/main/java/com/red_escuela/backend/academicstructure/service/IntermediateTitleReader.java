package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.CurriculumPlanNotFoundException;
import com.red_escuela.backend.academicstructure.dto.IntermediateTitleResponse;
import com.red_escuela.backend.academicstructure.dto.IntermediateTitleResponse.IntermediateTitleSubjectResponse;
import com.red_escuela.backend.academicstructure.entity.CurriculumPlanIntermediateTitle;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.exception.IntermediateTitleNotFoundException;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanIntermediateTitleRepository;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@Transactional(readOnly = true)
public class IntermediateTitleReader {

    private final CurriculumPlanIntermediateTitleRepository titleRepository;
    private final CurriculumPlanRepository curriculumPlanRepository;
    private final ProgramSubjectRepository programSubjectRepository;

    public IntermediateTitleReader(CurriculumPlanIntermediateTitleRepository titleRepository,
                                   CurriculumPlanRepository curriculumPlanRepository,
                                   ProgramSubjectRepository programSubjectRepository) {
        this.titleRepository = titleRepository;
        this.curriculumPlanRepository = curriculumPlanRepository;
        this.programSubjectRepository = programSubjectRepository;
    }

    public List<IntermediateTitleResponse> listOfPlan(Long planId) {
        requirePlan(planId);
        Map<Long, ProgramSubject> entries = entriesOf(planId);
        return titleRepository.findByPlanIdAndActiveTrueOrderById(planId).stream()
                .map(title -> toResponse(title, entries))
                .toList();
    }

    public IntermediateTitleResponse read(Long planId, Long titleId) {
        CurriculumPlanIntermediateTitle title = titleRepository.findByIdAndPlanIdAndActiveTrue(titleId, planId)
                .orElseThrow(() -> new IntermediateTitleNotFoundException(titleId));
        return toResponse(title, entriesOf(planId));
    }

    private void requirePlan(Long planId) {
        if (!curriculumPlanRepository.existsById(planId)) {
            throw new CurriculumPlanNotFoundException(planId);
        }
    }

    private Map<Long, ProgramSubject> entriesOf(Long planId) {
        return programSubjectRepository.findByPlanIdOrderById(planId).stream()
                .collect(Collectors.toMap(ProgramSubject::getId, Function.identity()));
    }

    private IntermediateTitleResponse toResponse(CurriculumPlanIntermediateTitle title,
                                                 Map<Long, ProgramSubject> entries) {
        List<IntermediateTitleSubjectResponse> subjects = title.getProgramSubjectIds().stream()
                .map(entries::get)
                .filter(entry -> entry != null)
                .map(entry -> new IntermediateTitleSubjectResponse(entry.getId(), entry.getSubject().getId(),
                        entry.getSubject().getName(), entry.getCredits()))
                .toList();
        return new IntermediateTitleResponse(title.getId(), title.getPlan().getId(), title.getName(),
                title.getValidFrom(), title.getValidTo(), title.getMinCredits(), title.getResolution(), subjects);
    }
}

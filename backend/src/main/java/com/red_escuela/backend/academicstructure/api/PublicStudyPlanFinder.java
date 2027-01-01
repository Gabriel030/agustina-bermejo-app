package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.domain.CurricularTerm;
import com.red_escuela.backend.academicstructure.entity.ProgramSubject;
import com.red_escuela.backend.academicstructure.entity.ProgramSubjectPrerequisite;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.SyllabusVersion;
import com.red_escuela.backend.academicstructure.repository.CurriculumPlanRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Component
@Transactional(readOnly = true)
class PublicStudyPlanFinder {

    private static final Comparator<Integer> UNSET_LAST = Comparator.nullsLast(Comparator.naturalOrder());

    private final CurriculumPlanRepository curriculumPlanRepository;
    private final ProgramSubjectRepository programSubjectRepository;

    PublicStudyPlanFinder(CurriculumPlanRepository curriculumPlanRepository,
                          ProgramSubjectRepository programSubjectRepository) {
        this.curriculumPlanRepository = curriculumPlanRepository;
        this.programSubjectRepository = programSubjectRepository;
    }

    List<PublicStudyPlanEntry> findStudyPlan(Long programId) {
        return curriculumPlanRepository.findActiveByProgramId(programId)
                .map(plan -> programSubjectRepository.findActiveByPlanId(plan.getId()).stream()
                        .sorted(Comparator
                                .comparing(ProgramSubject::getCurricularYear, UNSET_LAST)
                                .thenComparing(ProgramSubject::getCurricularTerm,
                                        Comparator.nullsLast(Comparator.naturalOrder()))
                                .thenComparing(ProgramSubject::getSortOrder, UNSET_LAST)
                                .thenComparing(ProgramSubject::getId))
                        .map(PublicStudyPlanFinder::entryOf)
                        .toList())
                .orElseGet(List::of);
    }

    private static PublicStudyPlanEntry entryOf(ProgramSubject programSubject) {
        List<String> requires = programSubject.getPrerequisites() == null ? List.of()
                : programSubject.getPrerequisites().stream()
                .map(ProgramSubjectPrerequisite::getPrerequisiteProgramSubject)
                .map(required -> required.getSubject().getName())
                .sorted()
                .toList();
        return new PublicStudyPlanEntry(programSubject.getCurricularYear(),
                termNumberOf(programSubject.getCurricularTerm()), programSubject.getSubject().getName(),
                resolutionHoursOf(programSubject.getSubject()), requires);
    }

    private static Integer termNumberOf(CurricularTerm term) {
        if (term == null || term == CurricularTerm.ANNUAL) {
            return null;
        }
        return term == CurricularTerm.FIRST ? 1 : 2;
    }

    private static Integer resolutionHoursOf(Subject subject) {
        if (subject.getSyllabus() == null) {
            return null;
        }
        return subject.getSyllabus().currentVersion().map(SyllabusVersion::getResolutionHours).orElse(null);
    }
}

package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.SubjectStatus;
import com.red_escuela.backend.academicstructure.repository.AcademicOfferingCycleRepository;
import com.red_escuela.backend.academicstructure.repository.ClassroomRepository;
import com.red_escuela.backend.academicstructure.repository.HolidayRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramCohortRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramSubjectRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectSectionRepository;
import com.red_escuela.backend.academicstructure.repository.TermRepository;
import com.red_escuela.backend.identity.api.PreceptorCoverageFinder;
import com.red_escuela.backend.shared.domain.StatusType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@Transactional(readOnly = true)
public class SetupProgressReader {

    private final HolidayYearCoverage holidayYearCoverage;
    private final HolidayRepository holidayRepository;
    private final SubjectRepository subjectRepository;
    private final ProgramRepository programRepository;
    private final ProgramSubjectRepository programSubjectRepository;
    private final TermRepository termRepository;
    private final ClassroomRepository classroomRepository;
    private final ProgramCohortRepository cohortRepository;
    private final AcademicOfferingCycleRepository cycleRepository;
    private final SubjectSectionRepository sectionRepository;
    private final SectionEvaluationApprovalPort evaluationApprovalPort;
    private final PreceptorCoverageFinder preceptorCoverageFinder;
    private final Clock clock;

    public SetupProgressReader(HolidayYearCoverage holidayYearCoverage, HolidayRepository holidayRepository,
                               SubjectRepository subjectRepository, ProgramRepository programRepository,
                               ProgramSubjectRepository programSubjectRepository, TermRepository termRepository,
                               ClassroomRepository classroomRepository, ProgramCohortRepository cohortRepository,
                               AcademicOfferingCycleRepository cycleRepository, SubjectSectionRepository sectionRepository,
                               SectionEvaluationApprovalPort evaluationApprovalPort,
                               PreceptorCoverageFinder preceptorCoverageFinder, Clock clock) {
        this.holidayYearCoverage = holidayYearCoverage;
        this.holidayRepository = holidayRepository;
        this.subjectRepository = subjectRepository;
        this.programRepository = programRepository;
        this.programSubjectRepository = programSubjectRepository;
        this.termRepository = termRepository;
        this.classroomRepository = classroomRepository;
        this.cohortRepository = cohortRepository;
        this.cycleRepository = cycleRepository;
        this.sectionRepository = sectionRepository;
        this.evaluationApprovalPort = evaluationApprovalPort;
        this.preceptorCoverageFinder = preceptorCoverageFinder;
        this.clock = clock;
    }

    public SetupMeasure holidays() {
        LocalDate today = LocalDate.now(clock);
        return new SetupMeasure(holidayYearCoverage.hasMinimumHolidays(today.getYear()),
                holidayRepository.countByDateGreaterThanEqual(LocalDate.of(today.getYear(), 1, 1)));
    }

    public SetupMeasure activeSubjects() {
        return atLeastOne(subjectRepository.countByStatus(SubjectStatus.ACTIVE));
    }

    public SetupMeasure activePrograms() {
        return atLeastOne(programRepository.countByStatus(StatusType.ACTIVE));
    }

    public SetupMeasure subjectsInActivePlans() {
        return atLeastOne(programSubjectRepository.countActiveInActivePlans());
    }

    public SetupMeasure activeTerms() {
        return atLeastOne(termRepository.countByStatus(StatusType.ACTIVE));
    }

    public SetupMeasure activeClassrooms() {
        return atLeastOne(classroomRepository.countByStatus(StatusType.ACTIVE));
    }

    public SetupMeasure cohorts() {
        return atLeastOne(cohortRepository.count());
    }

    public SetupMeasure offeringCycles() {
        return atLeastOne(cycleRepository.count());
    }

    public SetupMeasure approvedOfferingCycles() {
        return atLeastOne(cycleRepository.countByStatus(AcademicOfferingCycleStatus.APPROVED));
    }

    public SetupMeasure approvedSectionsWithApprovedEvaluation() {
        Set<Long> sectionIds = approvedSectionIds();
        if (sectionIds.isEmpty()) {
            return new SetupMeasure(false, 0);
        }
        long approved = evaluationApprovalPort.programSectionIdsWithApprovedEvaluation(sectionIds).size();
        return new SetupMeasure(approved == sectionIds.size(), approved);
    }

    public SetupMeasure approvedSectionsWithoutPreceptor() {
        Set<Long> sectionIds = approvedSectionIds();
        if (sectionIds.isEmpty()) {
            return new SetupMeasure(false, 0);
        }
        long withoutPreceptor = preceptorCoverageFinder.subjectSectionIdsWithoutActivePreceptor(sectionIds).size();
        return new SetupMeasure(withoutPreceptor == 0, withoutPreceptor);
    }

    public SetupMeasure openedCohorts() {
        return atLeastOne(cohortRepository.countByOpenedAtIsNotNull());
    }

    private Set<Long> approvedSectionIds() {
        return sectionRepository.findAll().stream()
                .filter(section -> section.getStatus() == StatusType.ACTIVE && section.isOfferingApproved())
                .map(SubjectSection::getId)
                .collect(Collectors.toUnmodifiableSet());
    }

    private SetupMeasure atLeastOne(long count) {
        return new SetupMeasure(count > 0, count);
    }
}

package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.dto.AcademicOfferingCycleResponse;
import com.red_escuela.backend.academicstructure.dto.UpdateCoursePeriodRequest;
import com.red_escuela.backend.academicstructure.exception.CourseEditionDatesNotAllowedException;
import com.red_escuela.backend.academicstructure.exception.CycleNotFoundException;
import com.red_escuela.backend.academicstructure.repository.AcademicOfferingCycleRepository;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChangeCoursePeriodTransaction {

    private final AcademicOfferingCycleRepository cycleRepository;
    private final CourseSubjectSectionRepository courseSectionRepository;

    private final SectionReactivationAvailabilityChecker availabilityChecker;

    public ChangeCoursePeriodTransaction(AcademicOfferingCycleRepository cycleRepository,
                                         CourseSubjectSectionRepository courseSectionRepository,
                                         SectionReactivationAvailabilityChecker availabilityChecker) {
        this.cycleRepository = cycleRepository;
        this.courseSectionRepository = courseSectionRepository;
        this.availabilityChecker = availabilityChecker;
    }

    @Transactional
    public AcademicOfferingCycleResponse change(Long cycleId, UpdateCoursePeriodRequest request) {
        var cycle = cycleRepository.findById(cycleId)
                .orElseThrow(() -> new CycleNotFoundException(cycleId));
        if (cycle.getCourse() == null) {
            throw new CourseEditionDatesNotAllowedException();
        }
        cycle.ensureEditable();
        var editionPeriod = CourseEditionPeriodResolver.resolve(request.startDate(), request.endDate(),
                request.registrationStart(), request.registrationEnd(), cycle.getCourse(), cycle.getTerm());
        var sections = courseSectionRepository.findByAcademicOfferingCycleId(cycleId);
        var period = SchedulePeriods.of(cycle.getTerm(), editionPeriod);
        sections.forEach(section -> availabilityChecker.checkCourseSectionFitsPeriod(section, period));
        cycle.setCoursePeriod(editionPeriod);
        return AcademicOfferingCycleResponse.from(cycle, sections.size());
    }
}

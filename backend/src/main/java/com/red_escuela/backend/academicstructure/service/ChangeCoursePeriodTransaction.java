package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.dto.AcademicOfferingCycleResponse;
import com.red_escuela.backend.academicstructure.dto.UpdateCoursePeriodRequest;
import com.red_escuela.backend.academicstructure.entity.CourseEditionPeriod;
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

    public ChangeCoursePeriodTransaction(AcademicOfferingCycleRepository cycleRepository,
                                         CourseSubjectSectionRepository courseSectionRepository) {
        this.cycleRepository = cycleRepository;
        this.courseSectionRepository = courseSectionRepository;
    }

    @Transactional
    public AcademicOfferingCycleResponse change(Long cycleId, UpdateCoursePeriodRequest request) {
        var cycle = cycleRepository.findById(cycleId)
                .orElseThrow(() -> new CycleNotFoundException(cycleId));
        if (cycle.getCourse() == null) {
            throw new CourseEditionDatesNotAllowedException();
        }
        cycle.ensureEditable();
        cycle.setCoursePeriod(CourseEditionPeriod.resolve(request.startDate(), request.endDate(),
                request.registrationStart(), request.registrationEnd(), cycle.getCourse(), cycle.getTerm()));
        return AcademicOfferingCycleResponse.from(cycle,
                courseSectionRepository.findByAcademicOfferingCycleId(cycleId).size());
    }
}

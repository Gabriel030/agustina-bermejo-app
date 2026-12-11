package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.domain.CohortIntake;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.Program;
import com.red_escuela.backend.academicstructure.entity.ProgramCohort;
import com.red_escuela.backend.academicstructure.repository.CourseRepository;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramCohortRepository;
import com.red_escuela.backend.academicstructure.repository.ProgramRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectSectionRepository;
import com.red_escuela.backend.identity.api.PreceptorCoverageTargetDescription;
import com.red_escuela.backend.identity.api.PreceptorCoverageTargetPort;
import com.red_escuela.backend.identity.events.PreceptorTargetKind;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class PreceptorCoverageTargetLookup implements PreceptorCoverageTargetPort {

    private final SubjectSectionRepository subjectSectionRepository;
    private final CourseSubjectSectionRepository courseSectionRepository;
    private final CourseRepository courseRepository;
    private final ProgramCohortRepository programCohortRepository;
    private final ProgramRepository programRepository;

    public PreceptorCoverageTargetLookup(SubjectSectionRepository subjectSectionRepository,
                                         CourseSubjectSectionRepository courseSectionRepository,
                                         CourseRepository courseRepository,
                                         ProgramCohortRepository programCohortRepository,
                                         ProgramRepository programRepository) {
        this.subjectSectionRepository = subjectSectionRepository;
        this.courseSectionRepository = courseSectionRepository;
        this.courseRepository = courseRepository;
        this.programCohortRepository = programCohortRepository;
        this.programRepository = programRepository;
    }

    @Override
    public Map<Long, PreceptorCoverageTargetDescription> describe(PreceptorTargetKind kind, Collection<Long> targetIds) {
        return switch (kind) {
            case SUBJECT_SECTION -> describeSubjectSections(targetIds);
            case COURSE_SECTION -> describeCourseSections(targetIds);
            case PROGRAM_COHORT -> describeCohorts(targetIds);
            case COURSE -> describeCourses(targetIds);
        };
    }

    private Map<Long, PreceptorCoverageTargetDescription> describeSubjectSections(Collection<Long> ids) {
        Map<Long, PreceptorCoverageTargetDescription> descriptions = new HashMap<>();
        subjectSectionRepository.findAllById(ids).forEach(section -> descriptions.put(section.getId(),
                new PreceptorCoverageTargetDescription(section.getName(), section.getSubject().getName(), section.getCode())));
        return descriptions;
    }

    private Map<Long, PreceptorCoverageTargetDescription> describeCourseSections(Collection<Long> ids) {
        Map<Long, PreceptorCoverageTargetDescription> descriptions = new HashMap<>();
        courseSectionRepository.findAllById(ids).forEach(section -> descriptions.put(section.getId(),
                new PreceptorCoverageTargetDescription(section.getName(),
                        section.getCourseSubject().getCourse().getName() + " - " + section.getCourseSubject().getName(),
                        section.getCode())));
        return descriptions;
    }

    private Map<Long, PreceptorCoverageTargetDescription> describeCourses(Collection<Long> ids) {
        Map<Long, PreceptorCoverageTargetDescription> descriptions = new HashMap<>();
        for (Course course : courseRepository.findAllById(ids)) {
            descriptions.put(course.getId(), new PreceptorCoverageTargetDescription(course.getName(), null));
        }
        return descriptions;
    }

    private Map<Long, PreceptorCoverageTargetDescription> describeCohorts(Collection<Long> ids) {
        Collection<ProgramCohort> cohorts = programCohortRepository.findAllById(ids);
        Map<Long, String> programNames = programRepository
                .findAllById(cohorts.stream().map(ProgramCohort::getProgramId).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(Program::getId, Program::getName));
        return cohorts.stream().collect(Collectors.toMap(ProgramCohort::getId,
                cohort -> new PreceptorCoverageTargetDescription(
                        programNames.getOrDefault(cohort.getProgramId(), ""), intakeLabel(cohort.getIntake()))));
    }

    private String intakeLabel(CohortIntake intake) {
        return intake == CohortIntake.FIRST ? "Primer ingreso" : "Segundo ingreso";
    }
}

package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.dto.CreateCourseSubjectRequest;
import com.red_escuela.backend.academicstructure.dto.UpdateCourseSubjectRequest;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.CourseSubject;
import com.red_escuela.backend.shared.domain.StatusType;
import com.red_escuela.backend.academicstructure.api.SectionEvaluationSetupPort;
import com.red_escuela.backend.academicstructure.domain.CourseNotFoundException;
import com.red_escuela.backend.academicstructure.dto.ChangeGradePublicationCircuitRequest;
import com.red_escuela.backend.academicstructure.dto.CourseSubjectResponse;
import com.red_escuela.backend.academicstructure.exception.SubjectEvaluationSchemeLockedException;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionRepository;
import com.red_escuela.backend.academicstructure.exception.CourseSubjectNotFoundException;
import com.red_escuela.backend.academicstructure.repository.CourseRepository;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CourseSubjectService {

    private final CourseSubjectRepository courseSubjectRepository;
    private final CourseRepository courseRepository;

    private final CourseSubjectSectionRepository courseSectionRepository;
    private final SectionEvaluationSetupPort evaluationSetupPort;

    public CourseSubjectService(CourseSubjectRepository courseSubjectRepository, CourseRepository courseRepository,
                                CourseSubjectSectionRepository courseSectionRepository,
                                SectionEvaluationSetupPort evaluationSetupPort) {
        this.courseSubjectRepository = courseSubjectRepository;
        this.courseRepository = courseRepository;
        this.courseSectionRepository = courseSectionRepository;
        this.evaluationSetupPort = evaluationSetupPort;
    }

    @Transactional
    public CourseSubject addModule(Long courseId, CreateCourseSubjectRequest request) {
        Course course = courseRepository.findById(courseId)
                .orElseThrow(() -> new CourseNotFoundException(courseId));

        if (request.evaluationSchemeId() != null) {
            evaluationSetupPort.requireEvaluationSchemeExists(request.evaluationSchemeId());
        }
        CourseSubject courseSubject = new CourseSubject();
        courseSubject.setCourse(course);
        courseSubject.setEvaluationSchemeId(request.evaluationSchemeId());
        courseSubject.setPeriodType(request.periodType());
        courseSubject.setName(request.name());
        courseSubject.setSortOrder(request.sortOrder());
        courseSubject.setWeeklyWorkload(request.weeklyWorkload());
        courseSubject.setSubjectRecurrence(request.subjectRecurrence());
        courseSubject.setQualificationType(request.qualificationType());
        courseSubject.setStatus(StatusType.ACTIVE);
        return courseSubjectRepository.save(courseSubject);
    }

    @Transactional
    public CourseSubject update(Long id, UpdateCourseSubjectRequest request) {
        CourseSubject courseSubject = findOrThrow(id);
        if (request.name() != null) {
            courseSubject.setName(request.name());
        }
        if (request.sortOrder() != null) {
            courseSubject.setSortOrder(request.sortOrder());
        }
        if (request.weeklyWorkload() != null) {
            courseSubject.setWeeklyWorkload(request.weeklyWorkload());
        }
        if (request.subjectRecurrence() != null) {
            courseSubject.setSubjectRecurrence(request.subjectRecurrence());
        }
        if (request.qualificationType() != null) {
            courseSubject.setQualificationType(request.qualificationType());
        }
        if (request.evaluationSchemeId() != null && !request.evaluationSchemeId().equals(courseSubject.getEvaluationSchemeId())) {
            requireEvaluationSchemeReassignable(courseSubject);
            evaluationSetupPort.requireEvaluationSchemeExists(request.evaluationSchemeId());
            courseSubject.setEvaluationSchemeId(request.evaluationSchemeId());
        }
        if (request.periodType() != null) {
            courseSubject.setPeriodType(request.periodType());
        }
        return courseSubjectRepository.save(courseSubject);
    }

    private void requireEvaluationSchemeReassignable(CourseSubject courseSubject) {
        boolean hasGrades = courseSectionRepository.findByCourseSubjectId(courseSubject.getId()).stream()
                .anyMatch(section -> evaluationSetupPort.hasGradesLoadedInCourseSection(section.getId()));
        if (hasGrades) {
            throw new SubjectEvaluationSchemeLockedException(courseSubject.getId());
        }
    }

    @Transactional
    public CourseSubjectResponse changeGradePublicationCircuit(Long id, ChangeGradePublicationCircuitRequest request) {
        CourseSubject courseSubject = findOrThrow(id);
        courseSubject.setGradePublicationCircuit(request.gradePublicationCircuit());
        return CourseSubjectResponse.from(courseSubjectRepository.save(courseSubject));
    }

    public List<CourseSubject> listByCourse(Long courseId, StatusType status) {
        return status == null
                ? courseSubjectRepository.findByCourseIdOrderBySortOrder(courseId)
                : courseSubjectRepository.findByCourseIdAndStatusOrderBySortOrder(courseId, status);
    }

    public CourseSubject get(Long id) {
        return findOrThrow(id);
    }

    @Transactional
    public void deactivate(Long id) {
        CourseSubject courseSubject = findOrThrow(id);
        courseSubject.setStatus(StatusType.INACTIVE);
        courseSubjectRepository.save(courseSubject);
    }

    @Transactional
    public void reactivate(Long id) {
        CourseSubject courseSubject = findOrThrow(id);
        courseSubject.setStatus(StatusType.ACTIVE);
        courseSubjectRepository.save(courseSubject);
    }

    private CourseSubject findOrThrow(Long id) {
        return courseSubjectRepository.findById(id)
                .orElseThrow(() -> new CourseSubjectNotFoundException(id));
    }
}

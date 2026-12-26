package com.red_escuela.backend.academicstructure.service;

import com.red_escuela.backend.academicstructure.api.SubjectNotFoundException;
import com.red_escuela.backend.academicstructure.domain.SyllabusOwnerReference;
import com.red_escuela.backend.academicstructure.entity.CourseSubject;
import com.red_escuela.backend.academicstructure.entity.Subject;
import com.red_escuela.backend.academicstructure.entity.Syllabus;
import com.red_escuela.backend.academicstructure.domain.SyllabusOriginKind;
import com.red_escuela.backend.academicstructure.exception.CourseSubjectNotFoundException;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectRepository;
import org.springframework.stereotype.Component;

@Component
public class SyllabusHolderDirectory {

    public record Holder(SyllabusOwnerReference reference, String name, Long syllabusId) {
    }

    private final SubjectRepository subjectRepository;
    private final CourseSubjectRepository courseSubjectRepository;

    public SyllabusHolderDirectory(SubjectRepository subjectRepository, CourseSubjectRepository courseSubjectRepository) {
        this.subjectRepository = subjectRepository;
        this.courseSubjectRepository = courseSubjectRepository;
    }

    public Holder resolve(SyllabusOwnerReference reference) {
        return switch (reference.kind()) {
            case SUBJECT -> resolveSubject(reference);
            case COURSE_SUBJECT -> resolveCourseSubject(reference);
        };
    }

    public void pointTo(SyllabusOwnerReference reference, Syllabus syllabus) {
        switch (reference.kind()) {
            case SUBJECT -> loadSubject(reference.id()).setSyllabus(syllabus);
            case COURSE_SUBJECT -> loadCourseSubject(reference.id()).setSyllabus(syllabus);
        }
    }

    public long countPointingTo(SyllabusOriginKind kind, Long syllabusId) {
        return switch (kind) {
            case SUBJECT -> subjectRepository.countBySyllabus_Id(syllabusId);
            case COURSE_SUBJECT -> courseSubjectRepository.countBySyllabus_Id(syllabusId);
        };
    }

    public String nameOf(SyllabusOriginKind kind, Long id) {
        return resolve(SyllabusOwnerReference.of(kind, id)).name();
    }

    private Holder resolveSubject(SyllabusOwnerReference reference) {
        Subject subject = loadSubject(reference.id());
        return new Holder(reference, subject.getName(), subject.getSyllabusId());
    }

    private Holder resolveCourseSubject(SyllabusOwnerReference reference) {
        CourseSubject courseSubject = loadCourseSubject(reference.id());
        return new Holder(reference, courseSubject.getName(), courseSubject.getSyllabusId());
    }

    private Subject loadSubject(Long id) {
        return subjectRepository.findById(id).orElseThrow(() -> new SubjectNotFoundException(id));
    }

    private CourseSubject loadCourseSubject(Long id) {
        return courseSubjectRepository.findById(id).orElseThrow(() -> new CourseSubjectNotFoundException(id));
    }
}

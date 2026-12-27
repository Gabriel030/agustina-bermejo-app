package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSectionInstructor;
import com.red_escuela.backend.academicstructure.entity.Instructor;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.entity.SubjectSectionInstructor;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionInstructorRepository;
import com.red_escuela.backend.academicstructure.repository.InstructorRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectSectionInstructorRepository;
import com.red_escuela.backend.shared.domain.StatusType;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Stream;

@Component
@Transactional(readOnly = true)
public class InstructorActiveSectionsFinder {
    private final InstructorRepository instructorRepository;
    private final SubjectSectionInstructorRepository programInstructorRepository;
    private final CourseSubjectSectionInstructorRepository courseInstructorRepository;

    public InstructorActiveSectionsFinder(InstructorRepository instructorRepository,
                                          SubjectSectionInstructorRepository programInstructorRepository,
                                          CourseSubjectSectionInstructorRepository courseInstructorRepository) {
        this.instructorRepository = instructorRepository;
        this.programInstructorRepository = programInstructorRepository;
        this.courseInstructorRepository = courseInstructorRepository;
    }

    public List<CycleSectionRef> findActiveSectionsOfPerson(Long personId, LocalDateTime now) {
        return instructorRepository.findByPerson_Id(personId)
                .map(instructor -> activeSectionsOf(instructor, now))
                .orElse(List.of());
    }

    public List<CycleSectionRef> findAllSectionsOfPerson(Long personId) {
        return instructorRepository.findByPerson_Id(personId)
                .map(this::allSectionsOf)
                .orElse(List.of());
    }

    public List<InstructorSectionView> findCalendarSectionsOfInstructor(Long instructorId, LocalDateTime now) {
        Stream<InstructorSectionView> programSections = programInstructorRepository
                .findDetailedByInstructorId(instructorId).stream()
                .filter(assignment -> isTeachingNow(assignment.getSection().getStatus(), assignment.getEndAt(), now))
                .map(assignment -> new InstructorSectionView(SectionKind.PROGRAM, assignment.getSection().getId(),
                        assignment.getSection().getName(), assignment.getSection().getSubject().getName(),
                        assignment.getSection().getTerm().getId()));
        Stream<InstructorSectionView> courseSections = courseInstructorRepository
                .findDetailedByInstructorId(instructorId).stream()
                .filter(assignment -> isTeachingNow(assignment.getSection().getStatus(), assignment.getEndAt(), now))
                .map(assignment -> new InstructorSectionView(SectionKind.COURSE, assignment.getSection().getId(),
                        assignment.getSection().getName(), assignment.getSection().getCourseSubject().getName(),
                        assignment.getSection().getTerm().getId()));
        return Stream.concat(programSections, courseSections).distinct().toList();
    }

    private boolean isTeachingNow(StatusType sectionStatus, LocalDateTime assignmentEnd, LocalDateTime now) {
        return sectionStatus == StatusType.ACTIVE && (assignmentEnd == null || assignmentEnd.isAfter(now));
    }

    private List<CycleSectionRef> allSectionsOf(Instructor instructor) {
        Stream<CycleSectionRef> programSections = programInstructorRepository
                .findDetailedByInstructorId(instructor.getId()).stream()
                .map(assignment -> new CycleSectionRef(SectionKind.PROGRAM, assignment.getSection().getId(),
                        assignment.getSection().getName(), null));
        Stream<CycleSectionRef> courseSections = courseInstructorRepository
                .findDetailedByInstructorId(instructor.getId()).stream()
                .map(assignment -> new CycleSectionRef(SectionKind.COURSE, assignment.getSection().getId(),
                        assignment.getSection().getName(), null));
        return Stream.concat(programSections, courseSections).toList();
    }

    private List<CycleSectionRef> activeSectionsOf(Instructor instructor, LocalDateTime now) {
        Stream<CycleSectionRef> programSections = programInstructorRepository
                .findDetailedByInstructorId(instructor.getId()).stream()
                .filter(assignment -> isProgramAssignmentActive(assignment, now))
                .map(assignment -> new CycleSectionRef(SectionKind.PROGRAM, assignment.getSection().getId(),
                        assignment.getSection().getName(), null));
        Stream<CycleSectionRef> courseSections = courseInstructorRepository
                .findDetailedByInstructorId(instructor.getId()).stream()
                .filter(assignment -> isCourseAssignmentActive(assignment, now))
                .map(assignment -> new CycleSectionRef(SectionKind.COURSE, assignment.getSection().getId(),
                        assignment.getSection().getName(), null));
        return Stream.concat(programSections, courseSections).toList();
    }

    private boolean isProgramAssignmentActive(SubjectSectionInstructor assignment, LocalDateTime now) {
        SubjectSection section = assignment.getSection();
        return isActive(section.getStatus(), section.getTerm().getEndDate(), assignment.getEndAt(), now);
    }

    private boolean isCourseAssignmentActive(CourseSubjectSectionInstructor assignment, LocalDateTime now) {
        CourseSubjectSection section = assignment.getSection();
        return isActive(section.getStatus(), section.getTerm().getEndDate(), assignment.getEndAt(), now);
    }

    private boolean isActive(StatusType sectionStatus, LocalDateTime termEnd, LocalDateTime assignmentEnd,
                             LocalDateTime now) {
        boolean sectionIsActive = sectionStatus == StatusType.ACTIVE;
        boolean termIsRunning = termEnd == null || termEnd.isAfter(now);
        boolean assignmentIsRunning = assignmentEnd == null || assignmentEnd.isAfter(now);
        return sectionIsActive && termIsRunning && assignmentIsRunning;
    }
}

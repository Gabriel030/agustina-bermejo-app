package com.red_escuela.backend.academicstructure.service;

import java.time.LocalDateTime;
import com.red_escuela.backend.academicstructure.api.SectionClosureStatusPort;
import com.red_escuela.backend.academicstructure.api.SectionHeadcount;
import com.red_escuela.backend.academicstructure.api.SectionHeadcountPort;
import com.red_escuela.backend.academicstructure.api.SectionScheduleFinder;
import com.red_escuela.backend.academicstructure.api.SectionSlotView;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.dto.TeachingSectionResponse;
import com.red_escuela.backend.academicstructure.dto.TeachingSectionSlotResponse;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.CourseSubjectSection;
import com.red_escuela.backend.academicstructure.domain.InstructorRole;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionInstructorRepository;
import com.red_escuela.backend.academicstructure.repository.SubjectSectionInstructorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class TeachingSectionService {

    private final SubjectSectionInstructorRepository subjectSectionInstructorRepository;
    private final CourseSubjectSectionInstructorRepository courseSubjectSectionInstructorRepository;
    private final SectionScheduleFinder sectionScheduleFinder;
    private final SectionHeadcountPort sectionHeadcountPort;
    private final SectionClosureStatusPort sectionClosureStatusPort;

    public TeachingSectionService(
            SubjectSectionInstructorRepository subjectSectionInstructorRepository,
            CourseSubjectSectionInstructorRepository courseSubjectSectionInstructorRepository,
            SectionScheduleFinder sectionScheduleFinder,
            SectionHeadcountPort sectionHeadcountPort,
            SectionClosureStatusPort sectionClosureStatusPort) {
        this.subjectSectionInstructorRepository = subjectSectionInstructorRepository;
        this.courseSubjectSectionInstructorRepository = courseSubjectSectionInstructorRepository;
        this.sectionScheduleFinder = sectionScheduleFinder;
        this.sectionHeadcountPort = sectionHeadcountPort;
        this.sectionClosureStatusPort = sectionClosureStatusPort;
    }

    public List<TeachingSectionResponse> listByInstructor(Long instructorId) {
        List<TeachingSectionResponse> sections = new ArrayList<>();
        subjectSectionInstructorRepository.findByInstructorId(instructorId).stream()
                .filter(link -> link.getSection().isOfferingApproved())
                .forEach(link -> sections.add(describeProgramSection(link.getSection(), link.getRole())));
        courseSubjectSectionInstructorRepository.findByInstructorId(instructorId).stream()
                .filter(link -> link.getSection().isOfferingApproved())
                .forEach(link -> sections.add(describeCourseSection(link.getSection(), link.getRole())));
        return sections;
    }

    private TeachingSectionResponse describeProgramSection(SubjectSection section, InstructorRole role) {
        AcademicOfferingCycle cycle = section.getAcademicOfferingCycle();
        return describe(SectionKind.PROGRAM, section.getId(), section.getSubject().getName(), section.getName(),
                section.getTerm() == null ? null : section.getTerm().getStartDate(),
                section.getTerm() == null ? null : section.getTerm().getEndDate(), section.getCode(), role,
                cycle == null || cycle.getProgram() == null ? null : cycle.getProgram().getName(),
                sectionScheduleFinder.findProgramSectionSlots(section.getId()));
    }

    private TeachingSectionResponse describeCourseSection(CourseSubjectSection section, InstructorRole role) {
        AcademicOfferingCycle cycle = section.getAcademicOfferingCycle();
        return describe(SectionKind.COURSE, section.getId(), section.getCourseSubject().getName(), section.getName(),
                section.periodStart(), section.periodEnd(), section.getCode(), role,
                cycle == null || cycle.getCourse() == null ? null : cycle.getCourse().getName(),
                sectionScheduleFinder.findCourseSectionSlots(section.getId()));
    }

    private TeachingSectionResponse describe(SectionKind kind, Long sectionId, String subjectName, String sectionName,
                                             LocalDateTime startsAt, LocalDateTime endsAt, String code, InstructorRole role, String offeringName,
                                             List<SectionSlotView> slots) {
        SectionHeadcount headcount = sectionHeadcountPort.countHeadcount(kind, sectionId);
        return new TeachingSectionResponse(sectionId, kind.name(), subjectName, sectionName,
                startsAt, endsAt,
                code, role.name(), offeringName,
                slots.stream()
                        .map(slot -> new TeachingSectionSlotResponse(
                                slot.dayOfWeek(), slot.startTime(), slot.endTime(), slot.classroomName()))
                        .toList(),
                headcount.students(), headcount.repeatingStudents(),
                sectionClosureStatusPort.isClosed(kind, sectionId));
    }
}

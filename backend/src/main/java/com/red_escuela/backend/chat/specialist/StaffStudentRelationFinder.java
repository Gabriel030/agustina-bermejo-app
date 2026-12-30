package com.red_escuela.backend.chat.specialist;

import com.red_escuela.backend.academicstructure.api.CycleSectionRef;
import com.red_escuela.backend.academicstructure.api.InstructorActiveSectionsFinder;
import com.red_escuela.backend.enrollment.api.ActiveSectionView;
import com.red_escuela.backend.enrollment.api.EnrollmentPreceptorScopeChecker;
import com.red_escuela.backend.enrollment.api.EnrollmentStudentFinder;
import com.red_escuela.backend.enrollment.api.ProgramEnrollmentFinder;
import com.red_escuela.backend.enrollment.api.StudentActiveSectionsReader;
import com.red_escuela.backend.identity.api.PreceptorScopeFinder;
import com.red_escuela.backend.identity.api.StudentFinder;
import com.red_escuela.backend.shared.time.ApplicationTime;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class StaffStudentRelationFinder {

    private final StudentFinder studentFinder;
    private final InstructorActiveSectionsFinder instructorActiveSectionsFinder;
    private final StudentActiveSectionsReader studentActiveSectionsReader;
    private final PreceptorScopeFinder preceptorScopeFinder;
    private final ProgramEnrollmentFinder programEnrollmentFinder;
    private final EnrollmentStudentFinder enrollmentStudentFinder;
    private final EnrollmentPreceptorScopeChecker enrollmentPreceptorScopeChecker;

    public StaffStudentRelationFinder(StudentFinder studentFinder, InstructorActiveSectionsFinder instructorActiveSectionsFinder,
                                      StudentActiveSectionsReader studentActiveSectionsReader, PreceptorScopeFinder preceptorScopeFinder,
                                      ProgramEnrollmentFinder programEnrollmentFinder, EnrollmentStudentFinder enrollmentStudentFinder,
                                      EnrollmentPreceptorScopeChecker enrollmentPreceptorScopeChecker) {
        this.studentFinder = studentFinder;
        this.instructorActiveSectionsFinder = instructorActiveSectionsFinder;
        this.studentActiveSectionsReader = studentActiveSectionsReader;
        this.preceptorScopeFinder = preceptorScopeFinder;
        this.programEnrollmentFinder = programEnrollmentFinder;
        this.enrollmentStudentFinder = enrollmentStudentFinder;
        this.enrollmentPreceptorScopeChecker = enrollmentPreceptorScopeChecker;
    }

    public boolean isStudent(Long personId) {
        return studentFinder.findIdByPersonId(personId).isPresent();
    }

    public boolean staffServesStudent(Long staffPersonId, Long studentPersonId) {
        Optional<Long> studentId = studentFinder.findIdByPersonId(studentPersonId);
        if (studentId.isEmpty()) {
            return false;
        }
        return teachesStudent(staffPersonId, studentId.get()) || precepts(staffPersonId, studentId.get());
    }

    private boolean teachesStudent(Long staffPersonId, Long studentId) {
        List<CycleSectionRef> taughtSections = instructorActiveSectionsFinder.findActiveSectionsOfPerson(staffPersonId, ApplicationTime.now());
        if (taughtSections.isEmpty()) {
            return false;
        }
        Set<String> taughtKeys = taughtSections.stream()
                .map(section -> sectionKey(section.kind().name(), section.id()))
                .collect(Collectors.toSet());
        List<ActiveSectionView> attendedSections = studentActiveSectionsReader.listActiveSectionsOfStudent(studentId);
        return attendedSections.stream().anyMatch(section -> taughtKeys.contains(sectionKey(section.kind().name(), section.sectionId())));
    }

    private boolean precepts(Long staffPersonId, Long studentId) {
        Set<Long> subjectSectionIds = preceptorScopeFinder.assignedSubjectSectionIds(staffPersonId);
        Set<Long> courseSectionIds = preceptorScopeFinder.assignedCourseSectionIds(staffPersonId);
        Set<Long> programCohortIds = preceptorScopeFinder.assignedProgramCohortIds(staffPersonId);
        boolean inProgramScope = programEnrollmentFinder.findIdsByStudentId(studentId).stream()
                .anyMatch(enrollmentId -> enrollmentPreceptorScopeChecker.isProgramEnrollmentInScope(enrollmentId, subjectSectionIds, programCohortIds));
        if (inProgramScope) {
            return true;
        }
        return enrollmentStudentFinder.findCourseEnrollmentIdsByStudentId(studentId).stream()
                .anyMatch(enrollmentId -> enrollmentPreceptorScopeChecker.isCourseEnrollmentInScope(enrollmentId, courseSectionIds));
    }

    private static String sectionKey(String kind, Long sectionId) {
        return kind + ":" + sectionId;
    }
}

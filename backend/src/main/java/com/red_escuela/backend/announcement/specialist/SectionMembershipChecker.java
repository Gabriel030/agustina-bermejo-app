package com.red_escuela.backend.announcement.specialist;

import java.util.Set;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.academicstructure.api.CurrentInstructorIdFinder;
import com.red_escuela.backend.academicstructure.api.SectionTeachingFinder;
import com.red_escuela.backend.enrollment.api.EnrollmentPreceptorScopeChecker;
import com.red_escuela.backend.announcement.exception.NotOwnAnnouncementException;
import com.red_escuela.backend.announcement.entity.Announcement;
import com.red_escuela.backend.academicstructure.api.SectionFinder;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.announcement.entity.SectionType;
import com.red_escuela.backend.announcement.exception.NotSectionInstructorException;
import com.red_escuela.backend.enrollment.api.SectionEnrollmentFinder;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.shared.scope.DataScope;
import com.red_escuela.backend.shared.scope.DataScopeResolver;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SectionMembershipChecker {

    public static final String ACCESS_ALL_SECTIONS_PERMISSION = "announcement.access_all_sections";

    public static final String PUBLISH_ALL_SECTIONS_PERMISSION = "announcement.publish_all_sections";

    private final SectionEnrollmentFinder sectionEnrollmentFinder;
    private final SectionFinder sectionFinder;
    private final DataScopeResolver dataScopeResolver;
    private final EnrollmentPreceptorScopeChecker enrollmentScopeChecker;
    private final SectionTeachingFinder sectionTeachingFinder;
    private final CurrentInstructorIdFinder currentInstructorIdFinder;
    private final CurrentActorFinder currentActorFinder;

    public SectionMembershipChecker(SectionEnrollmentFinder sectionEnrollmentFinder,
                             SectionFinder sectionFinder,
                             DataScopeResolver dataScopeResolver,
                             EnrollmentPreceptorScopeChecker enrollmentScopeChecker,
                             SectionTeachingFinder sectionTeachingFinder,
                             CurrentInstructorIdFinder currentInstructorIdFinder,
                             CurrentActorFinder currentActorFinder) {
        this.sectionEnrollmentFinder = sectionEnrollmentFinder;
        this.sectionFinder = sectionFinder;
        this.dataScopeResolver = dataScopeResolver;
        this.enrollmentScopeChecker = enrollmentScopeChecker;
        this.sectionTeachingFinder = sectionTeachingFinder;
        this.currentInstructorIdFinder = currentInstructorIdFinder;
        this.currentActorFinder = currentActorFinder;
    }

    public void requireCanPublishIn(SectionType type, Long sectionId) {
        sectionFinder.requireExists(kindOf(type), sectionId);
        if (!canPublishIn(type, sectionId)) {
            throw new NotSectionInstructorException(sectionId);
        }
    }

    public void requireCanModify(Announcement announcement) {
        requireCanPublishIn(announcement.getSectionType(), announcement.getSectionId());
        if (!canModify(announcement)) {
            throw new NotOwnAnnouncementException(announcement.getId());
        }
    }

    public boolean canModify(Announcement announcement) {
        SectionType type = announcement.getSectionType();
        Long sectionId = announcement.getSectionId();
        if (!canPublishIn(type, sectionId)) {
            return false;
        }
        return dataScopeResolver.hasUnrestrictedAccess(PUBLISH_ALL_SECTIONS_PERMISSION)
                || teaches(type, sectionId)
                || announcement.getCreatedBy().getId().equals(currentActorFinder.currentPersonId());
    }

    private boolean canPublishIn(SectionType type, Long sectionId) {
        DataScope scope = dataScopeResolver.resolveForCurrentUser(PUBLISH_ALL_SECTIONS_PERMISSION);
        return scope.unrestricted() || scopeCovers(scope, type, sectionId)
                || hasStudentOfCoveredCohort(scope, type, sectionId);
    }

    private boolean teaches(SectionType type, Long sectionId) {
        return currentInstructorIdFinder.findCurrentInstructorId()
                .filter(instructorId -> sectionTeachingFinder.teaches(kindOf(type), sectionId, instructorId))
                .isPresent();
    }

    private boolean hasStudentOfCoveredCohort(DataScope scope, SectionType type, Long sectionId) {
        return type == SectionType.PROGRAM && !scope.programCohortIds().isEmpty()
                && sectionEnrollmentFinder.findActiveInProgramSection(sectionId).stream()
                .anyMatch(enrollment -> enrollmentScopeChecker.isProgramEnrollmentInScope(
                        enrollment.getProgramEnrollment().getId(), Set.of(), scope.programCohortIds()));
    }

    public void requireCurrentInstructorOf(SectionType type, Long sectionId) {
        DataScope scope = dataScopeResolver.resolveForCurrentUser(ACCESS_ALL_SECTIONS_PERMISSION);
        if (scope.unrestricted()) {
            sectionFinder.requireExists(kindOf(type), sectionId);
            return;
        }
        if (!scopeCovers(scope, type, sectionId)) {
            throw new NotSectionInstructorException(sectionId);
        }
    }

    private static boolean scopeCovers(DataScope scope, SectionType type, Long sectionId) {
        return type == SectionType.PROGRAM ? scope.coversSubjectSection(sectionId) : scope.coversCourseSection(sectionId);
    }

    private static SectionKind kindOf(SectionType type) {
        return type == SectionType.PROGRAM ? SectionKind.PROGRAM : SectionKind.COURSE;
    }

    public List<Student> studentsOf(SectionType type, Long sectionId) {
        if (type == SectionType.PROGRAM) {
            return sectionEnrollmentFinder
                    .findMembersOfProgramSection(sectionId)
                    .stream()
                    .map(e -> e.getStudent())
                    .toList();
        }
        return sectionEnrollmentFinder
                .findMembersOfCourseSection(sectionId)
                .stream()
                .map(e -> e.getStudent())
                .toList();
    }
}

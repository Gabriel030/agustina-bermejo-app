package com.red_escuela.backend.announcement.specialist;

import com.red_escuela.backend.announcement.entity.Announcement;
import com.red_escuela.backend.announcement.exception.AnnouncementNotFoundException;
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

    private final SectionEnrollmentFinder sectionEnrollmentFinder;
    private final SectionFinder sectionFinder;
    private final DataScopeResolver dataScopeResolver;

    public SectionMembershipChecker(SectionEnrollmentFinder sectionEnrollmentFinder,
                             SectionFinder sectionFinder,
                             DataScopeResolver dataScopeResolver) {
        this.sectionEnrollmentFinder = sectionEnrollmentFinder;
        this.sectionFinder = sectionFinder;
        this.dataScopeResolver = dataScopeResolver;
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

    public boolean isInstructorOf(SectionType type, Long sectionId) {
        return scopeCovers(dataScopeResolver.ownScopeForCurrentUser(), type, sectionId);
    }

    public void requireDraftAccess(Announcement announcement) {
        if (announcement.isDraft() && !isInstructorOf(announcement.getSectionType(), announcement.getSectionId())) {
            throw new AnnouncementNotFoundException(announcement.getId());
        }
    }

    public List<Announcement> visibleTo(SectionType type, Long sectionId, List<Announcement> announcements) {
        if (isInstructorOf(type, sectionId)) {
            return announcements;
        }
        return announcements.stream().filter(announcement -> !announcement.isDraft()).toList();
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

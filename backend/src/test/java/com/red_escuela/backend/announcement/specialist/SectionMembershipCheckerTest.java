package com.red_escuela.backend.announcement.specialist;

import java.util.Optional;
import com.red_escuela.backend.academicstructure.entity.SubjectSection;
import com.red_escuela.backend.identity.entity.Person;
import com.red_escuela.backend.identity.api.CurrentActorFinder;
import com.red_escuela.backend.academicstructure.api.CurrentInstructorIdFinder;
import com.red_escuela.backend.academicstructure.api.SectionTeachingFinder;
import com.red_escuela.backend.enrollment.api.EnrollmentPreceptorScopeChecker;
import com.red_escuela.backend.announcement.exception.NotOwnAnnouncementException;
import com.red_escuela.backend.announcement.entity.Announcement;
import com.red_escuela.backend.academicstructure.api.SectionFinder;
import com.red_escuela.backend.academicstructure.domain.SectionKind;
import com.red_escuela.backend.academicstructure.exception.SectionNotFoundException;
import com.red_escuela.backend.announcement.entity.SectionType;
import com.red_escuela.backend.announcement.exception.NotSectionInstructorException;
import com.red_escuela.backend.enrollment.api.SectionEnrollmentFinder;
import com.red_escuela.backend.enrollment.entity.CourseSubjectSectionEnrollment;
import com.red_escuela.backend.enrollment.entity.SubjectSectionEnrollment;
import com.red_escuela.backend.identity.entity.Student;
import com.red_escuela.backend.shared.scope.DataScope;
import com.red_escuela.backend.shared.scope.DataScopeLinks;
import com.red_escuela.backend.shared.scope.DataScopeResolver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SectionMembershipCheckerTest {

    @Mock
    private SectionEnrollmentFinder sectionEnrollmentFinder;
    @Mock
    private SectionFinder sectionFinder;
    @Mock
    private DataScopeResolver dataScopeResolver;
    @Mock
    private EnrollmentPreceptorScopeChecker enrollmentScopeChecker;
    @Mock
    private SectionTeachingFinder sectionTeachingFinder;
    @Mock
    private CurrentInstructorIdFinder currentInstructorIdFinder;
    @Mock
    private CurrentActorFinder currentActorFinder;

    private SectionMembershipChecker membership() {
        return new SectionMembershipChecker(sectionEnrollmentFinder, sectionFinder, dataScopeResolver,
                enrollmentScopeChecker, sectionTeachingFinder, currentInstructorIdFinder, currentActorFinder);
    }

    private void scopeIs(DataScope scope) {
        when(dataScopeResolver.resolveForCurrentUser(SectionMembershipChecker.ACCESS_ALL_SECTIONS_PERMISSION)).thenReturn(scope);
    }

    private static DataScope limitedTo(Set<Long> subjectSectionIds, Set<Long> courseSectionIds) {
        return DataScope.limitedTo(new DataScopeLinks(subjectSectionIds, courseSectionIds, Set.of()));
    }

    @Test
    void givenUnrestrictedScope_whenRequiringSectionAccess_thenOnlyTheExistenceIsChecked() {
        scopeIs(DataScope.unrestrictedScope());

        assertThatCode(() -> membership().requireCurrentInstructorOf(SectionType.COURSE, 1L)).doesNotThrowAnyException();
        verify(sectionFinder).requireExists(SectionKind.COURSE, 1L);
    }

    @Test
    void givenUnrestrictedScopeAndMissingSection_whenRequiringSectionAccess_thenTheSectionIsReportedMissing() {
        scopeIs(DataScope.unrestrictedScope());
        doThrow(new SectionNotFoundException(1L)).when(sectionFinder).requireExists(SectionKind.PROGRAM, 1L);

        assertThatThrownBy(() -> membership().requireCurrentInstructorOf(SectionType.PROGRAM, 1L))
                .isInstanceOf(SectionNotFoundException.class);
    }

    @Test
    void givenScopeWithNoLinks_whenRequiringSectionAccess_thenAccessIsDenied() {
        scopeIs(DataScope.limitedTo(DataScopeLinks.none()));

        assertThatThrownBy(() -> membership().requireCurrentInstructorOf(SectionType.COURSE, 1L))
                .isInstanceOf(NotSectionInstructorException.class);
        verifyNoInteractions(sectionFinder);
    }

    @Test
    void givenScopeLinkedToAProgramSection_whenRequiringAccessToThatSection_thenAccessIsGranted() {
        scopeIs(limitedTo(Set.of(3L), Set.of()));

        assertThatCode(() -> membership().requireCurrentInstructorOf(SectionType.PROGRAM, 3L)).doesNotThrowAnyException();
    }

    @Test
    void givenScopeLinkedToACourseSection_whenRequiringAccessToThatSection_thenAccessIsGranted() {
        scopeIs(limitedTo(Set.of(), Set.of(3L)));

        assertThatCode(() -> membership().requireCurrentInstructorOf(SectionType.COURSE, 3L)).doesNotThrowAnyException();
    }

    @Test
    void givenScopeLinkedToAProgramSectionWithTheSameId_whenRequiringACourseSection_thenAccessIsDenied() {
        scopeIs(limitedTo(Set.of(3L), Set.of()));

        assertThatThrownBy(() -> membership().requireCurrentInstructorOf(SectionType.COURSE, 3L))
                .isInstanceOf(NotSectionInstructorException.class);
    }

    @Test
    void givenScopeLinkedToAnotherSection_whenRequiringAccess_thenAccessIsDenied() {
        scopeIs(limitedTo(Set.of(4L), Set.of(4L)));

        assertThatThrownBy(() -> membership().requireCurrentInstructorOf(SectionType.PROGRAM, 3L))
                .isInstanceOf(NotSectionInstructorException.class);
    }

    private Announcement announcementOf(Long authorId) {
        Person author = new Person();
        author.setId(authorId);
        SubjectSection section = new SubjectSection();
        section.setId(3L);
        Announcement announcement = Announcement.builder().createdBy(author).build();
        announcement.setSubjectSection(section);
        return announcement;
    }

    private void publishScopeIs(DataScope scope) {
        when(dataScopeResolver.resolveForCurrentUser(SectionMembershipChecker.PUBLISH_ALL_SECTIONS_PERMISSION)).thenReturn(scope);
    }

    @Test
    void assignedStaffWhoDoesNotTeachCanModifyOnlyTheirOwnAnnouncements() {
        publishScopeIs(limitedTo(Set.of(3L), Set.of()));
        when(currentInstructorIdFinder.findCurrentInstructorId()).thenReturn(Optional.empty());
        when(currentActorFinder.currentPersonId()).thenReturn(10L);

        assertThat(membership().canModify(announcementOf(10L))).isTrue();
        assertThat(membership().canModify(announcementOf(11L))).isFalse();
        assertThatThrownBy(() -> membership().requireCanModify(announcementOf(11L)))
                .isInstanceOf(NotOwnAnnouncementException.class);
    }

    @Test
    void teacherOfTheSectionCanModifyAnotherAuthorsAnnouncement() {
        publishScopeIs(limitedTo(Set.of(3L), Set.of()));
        when(currentInstructorIdFinder.findCurrentInstructorId()).thenReturn(Optional.of(5L));
        when(sectionTeachingFinder.teaches(SectionKind.PROGRAM, 3L, 5L)).thenReturn(true);

        assertThat(membership().canModify(announcementOf(11L))).isTrue();
    }

    @Test
    void publishingOutsideTheAssignedSectionsIsDenied() {
        publishScopeIs(limitedTo(Set.of(4L), Set.of()));

        assertThatThrownBy(() -> membership().requireCanPublishIn(SectionType.PROGRAM, 3L))
                .isInstanceOf(NotSectionInstructorException.class);
    }

    @Test
    void studentsOfProgramSectionAreTakenFromProgramMembers() {
        Student student = new Student();
        student.setId(7L);
        SubjectSectionEnrollment enrollment = new SubjectSectionEnrollment();
        enrollment.setStudent(student);
        when(sectionEnrollmentFinder.findMembersOfProgramSection(1L)).thenReturn(List.of(enrollment));

        assertThat(membership().studentsOf(SectionType.PROGRAM, 1L)).containsExactly(student);
    }

    @Test
    void studentsOfCourseSectionAreTakenFromCourseMembers() {
        Student student = new Student();
        student.setId(8L);
        CourseSubjectSectionEnrollment enrollment = new CourseSubjectSectionEnrollment();
        enrollment.setStudent(student);
        when(sectionEnrollmentFinder.findMembersOfCourseSection(1L)).thenReturn(List.of(enrollment));

        assertThat(membership().studentsOf(SectionType.COURSE, 1L)).containsExactly(student);
    }
}

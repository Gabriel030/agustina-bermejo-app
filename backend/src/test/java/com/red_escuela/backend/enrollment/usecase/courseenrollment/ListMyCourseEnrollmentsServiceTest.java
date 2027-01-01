package com.red_escuela.backend.enrollment.usecase.courseenrollment;

import com.red_escuela.backend.academicstructure.api.CourseCatalogFinder;
import com.red_escuela.backend.academicstructure.api.CourseEditionDatesView;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.enrollment.dto.MyCourseEnrollmentResponse;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.service.CourseEnrollmentService;
import com.red_escuela.backend.identity.entity.Student;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ListMyCourseEnrollmentsServiceTest {

    private final CourseEnrollmentService courseEnrollmentService = mock(CourseEnrollmentService.class);
    private final CourseCatalogFinder courseCatalogFinder = mock(CourseCatalogFinder.class);
    private final ListMyCourseEnrollmentsService service =
            new ListMyCourseEnrollmentsService(courseEnrollmentService, courseCatalogFinder);

    private CourseEnrollment enrollmentInEdition(Long editionId) {
        CourseEnrollment enrollment = mock(CourseEnrollment.class);
        Student student = mock(Student.class);
        Course course = mock(Course.class);
        when(enrollment.getStudent()).thenReturn(student);
        when(enrollment.getCourse()).thenReturn(course);
        when(enrollment.getAcademicOfferingCycleId()).thenReturn(editionId);
        return enrollment;
    }

    @Test
    void eachEnrollmentCarriesTheDatesOfItsOwnEdition() {
        List<CourseEnrollment> enrollments = List.of(enrollmentInEdition(7L), enrollmentInEdition(8L), enrollmentInEdition(null));
        when(courseEnrollmentService.listByStudent(1L)).thenReturn(enrollments);
        when(courseEnrollmentService.calculateApprovedModulesPercentage(org.mockito.ArgumentMatchers.any()))
                .thenReturn(Optional.empty());
        when(courseCatalogFinder.findEffectiveEditionDates(7L)).thenReturn(Optional.of(
                new CourseEditionDatesView(LocalDate.of(2027, 3, 2), LocalDate.of(2027, 6, 30))));
        when(courseCatalogFinder.findEffectiveEditionDates(8L)).thenReturn(Optional.of(
                new CourseEditionDatesView(LocalDate.of(2027, 4, 5), LocalDate.of(2027, 7, 15))));
        when(courseCatalogFinder.findEffectiveEditionDates(null)).thenReturn(Optional.empty());

        List<MyCourseEnrollmentResponse> responses = service.list(1L);

        assertThat(responses).extracting(MyCourseEnrollmentResponse::startDate)
                .containsExactly(LocalDate.of(2027, 3, 2), LocalDate.of(2027, 4, 5), null);
        assertThat(responses).extracting(MyCourseEnrollmentResponse::endDate)
                .containsExactly(LocalDate.of(2027, 6, 30), LocalDate.of(2027, 7, 15), null);
    }
}

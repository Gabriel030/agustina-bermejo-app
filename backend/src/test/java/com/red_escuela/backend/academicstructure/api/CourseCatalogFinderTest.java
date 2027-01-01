package com.red_escuela.backend.academicstructure.api;

import com.red_escuela.backend.testsupport.TermFixtures;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.academicstructure.domain.CourseNotFoundException;
import com.red_escuela.backend.academicstructure.repository.CourseRepository;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectRepository;
import com.red_escuela.backend.academicstructure.repository.CourseSubjectSectionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycle;
import com.red_escuela.backend.academicstructure.entity.AcademicOfferingCycleStatus;
import com.red_escuela.backend.academicstructure.entity.CourseEditionPeriod;
import com.red_escuela.backend.academicstructure.exception.CycleNotFoundException;
import com.red_escuela.backend.academicstructure.repository.AcademicOfferingCycleRepository;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CourseCatalogFinderTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 5, 10, 12, 0);

    @Mock
    private CourseRepository courseRepository;
    @Mock
    private CourseSubjectRepository courseSubjectRepository;
    @Mock
    private CourseSubjectSectionRepository courseSectionRepository;
    @Mock
    private AcademicOfferingCycleRepository cycleRepository;
    @InjectMocks
    private CourseCatalogFinder finder;

    private Course course(Long id, Integer capacity, LocalDateTime registrationStart, LocalDateTime registrationEnd) {
        Term term = TermFixtures.newTerm();
        term.setId(5L);
        term.setStartDate(NOW.plusDays(30));
        Course course = new Course();
        course.setId(id);
        course.setTerm(term);
        course.setCapacity(capacity);
        course.setRegistrationStart(registrationStart);
        course.setRegistrationEnd(registrationEnd);
        return course;
    }

    private static AcademicOfferingCycle edition(Long id, Integer capacity, LocalDateTime opens, LocalDateTime closes) {
        AcademicOfferingCycle edition = new AcademicOfferingCycle();
        edition.setId(id);
        edition.setCapacity(capacity);
        edition.setCoursePeriod(new CourseEditionPeriod(null, null, opens, closes));
        return edition;
    }

    @Test
    void approvedEditionsCarryTheirOwnCapacityAndRegistrationWindow() {
        when(courseRepository.findById(3L)).thenReturn(Optional.of(course(3L, null, null, null)));
        when(cycleRepository.findByCourseIdAndStatusOrderById(3L, AcademicOfferingCycleStatus.APPROVED)).thenReturn(List.of(
                edition(8L, 2, NOW.minusDays(1), NOW.plusDays(1)),
                edition(9L, null, NOW.minusDays(5), NOW.minusDays(1)),
                edition(10L, null, NOW.plusDays(1), null)));

        assertThat(finder.findApprovedEditions(3L, NOW)).containsExactly(
                new CourseEditionView(8L, 3L, 2, true),
                new CourseEditionView(9L, 3L, null, false),
                new CourseEditionView(10L, 3L, null, false));
    }

    @Test
    void editionCapacityIsExhaustedWhenOccupiedSeatsReachIt() {
        CourseEditionView limited = new CourseEditionView(8L, 3L, 2, true);

        assertThat(limited.hasCapacityFor(1)).isTrue();
        assertThat(limited.hasCapacityFor(2)).isFalse();
        assertThat(new CourseEditionView(9L, 3L, null, true).hasCapacityFor(1000)).isTrue();
    }

    @Test
    void missingCourseFails() {
        when(courseRepository.findById(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> finder.findApprovedEditions(3L, NOW)).isInstanceOf(CourseNotFoundException.class);
    }

    @Test
    void editionLockOfMissingEditionFails() {
        when(cycleRepository.findByIdForUpdate(3L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> finder.lockEdition(3L)).isInstanceOf(CycleNotFoundException.class);
    }

    @Test
    void editionWaitlistDeadlineUsesTheEditionDatesAndFallsBackToItsTerm() {
        Course course = course(1L, null, null, null);
        course.setWaitlistDeadlineOffsetDays(1);
        AcademicOfferingCycle dated = datedEdition(8L, LocalDate.of(2026, 8, 1), null);
        dated.setCourse(course);
        dated.setTerm(course.getTerm());
        AcademicOfferingCycle undated = datedEdition(9L, null, null);
        undated.setCourse(course);
        undated.setTerm(course.getTerm());
        when(cycleRepository.findById(8L)).thenReturn(Optional.of(dated));
        when(cycleRepository.findById(9L)).thenReturn(Optional.of(undated));

        assertThat(finder.hasEditionWaitlistDeadlinePassed(8L, LocalDate.of(2026, 8, 2))).isFalse();
        assertThat(finder.hasEditionWaitlistDeadlinePassed(8L, LocalDate.of(2026, 8, 3))).isTrue();
        assertThat(finder.findEditionWaitlistDeadline(9L)).contains(NOW.plusDays(31).toLocalDate());
    }

    @Test
    void earliestOpenEditionStartIgnoresClosedAndUndatedEditions() {
        AcademicOfferingCycle closed = datedEdition(8L, LocalDate.of(2026, 6, 1), NOW.minusDays(1));
        AcademicOfferingCycle later = datedEdition(9L, LocalDate.of(2026, 10, 1), null);
        AcademicOfferingCycle sooner = datedEdition(10L, LocalDate.of(2026, 8, 1), null);
        AcademicOfferingCycle undated = datedEdition(11L, null, null);
        when(courseRepository.findById(3L)).thenReturn(Optional.of(course(3L, null, null, null)));
        when(cycleRepository.findByCourseIdAndStatusOrderById(3L, AcademicOfferingCycleStatus.APPROVED))
                .thenReturn(List.of(closed, later, sooner, undated));
        List.of(later, sooner, undated).forEach(edition -> when(cycleRepository.findById(edition.getId())).thenReturn(Optional.of(edition)));

        assertThat(finder.findEarliestOpenEdition(3L, NOW)).contains(new CourseEditionStartView(10L, LocalDate.of(2026, 8, 1)));
    }

    private static AcademicOfferingCycle datedEdition(Long id, LocalDate start, LocalDateTime closes) {
        AcademicOfferingCycle edition = edition(id, null, null, closes);
        edition.setCoursePeriod(new CourseEditionPeriod(start, null, null, closes));
        return edition;
    }
}

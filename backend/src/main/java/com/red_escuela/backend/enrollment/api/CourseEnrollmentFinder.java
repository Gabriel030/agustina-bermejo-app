package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.academicstructure.api.CourseCatalogFinder;
import com.red_escuela.backend.academicstructure.api.CourseEditionDatesView;
import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.api.CourseEnrollmentNotFoundException;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

@Component
@Transactional(readOnly = true)
public class CourseEnrollmentFinder {

    private final CourseEnrollmentRepository courseEnrollmentRepository;

    private final CourseCatalogFinder courseCatalogFinder;

    public CourseEnrollmentFinder(CourseEnrollmentRepository courseEnrollmentRepository, CourseCatalogFinder courseCatalogFinder) {
        this.courseEnrollmentRepository = courseEnrollmentRepository;
        this.courseCatalogFinder = courseCatalogFinder;
    }

    public CourseEnrollment requireById(Long id) {
        return courseEnrollmentRepository.findById(id).orElseThrow(() -> new CourseEnrollmentNotFoundException(id));
    }

    public CourseEnrollmentBilling requireBilling(Long id) {
        CourseEnrollment enrollment = requireById(id);
        Course course = enrollment.getCourse();
        Term term = course.getTerm();
        Optional<LocalDate> courseStartDate = courseCatalogFinder.findEditionDates(enrollment.getAcademicOfferingCycleId())
                .map(CourseEditionDatesView::startDate);
        Optional<YearMonth> editionStart = Optional.ofNullable(course.getDurationMonths()).flatMap(months -> courseStartDate.map(YearMonth::from));
        YearMonth firstMonth = editionStart.orElseGet(() -> monthOf(term.getStartDate()));
        YearMonth lastMonth = editionStart.map(start -> lastBillingMonth(start, course.getDurationMonths()))
                .orElseGet(() -> monthOf(term.getEndDate()));
        return new CourseEnrollmentBilling(enrollment.getId(), enrollment.getStudent().getId(), course.getId(), course.getCurrency(),
                enrollment.getStatus(), course.getDurationMonths(), firstMonth, lastMonth,
                enrollment.getEnrollmentDate() == null ? null : enrollment.getEnrollmentDate().toLocalDate(),
                courseStartDate.orElse(null), enrollment.getAcademicOfferingCycleId());
    }

    private Optional<YearMonth> editionStartMonth(CourseEnrollment enrollment) {
        if (enrollment.getCourse().getDurationMonths() == null) {
            return Optional.empty();
        }
        return courseCatalogFinder.findEditionDates(enrollment.getAcademicOfferingCycleId())
                .map(CourseEditionDatesView::startDate)
                .map(YearMonth::from);
    }

    private static YearMonth lastBillingMonth(YearMonth start, int durationMonths) {
        return start.plusMonths(durationMonths - 1L);
    }

    private LocalDate endDateOf(CourseEnrollment enrollment) {
        Optional<CourseEditionDatesView> edition = courseCatalogFinder.findEditionDates(enrollment.getAcademicOfferingCycleId());
        Optional<LocalDate> lastBillingDay = editionStartMonth(enrollment)
                .map(start -> lastBillingMonth(start, enrollment.getCourse().getDurationMonths()).atEndOfMonth());
        return Stream.concat(edition.map(CourseEditionDatesView::endDate).stream(), lastBillingDay.stream())
                .max(Comparator.naturalOrder())
                .orElseGet(() -> courseCatalogFinder.findEffectiveEditionDates(enrollment.getAcademicOfferingCycleId())
                        .map(CourseEditionDatesView::endDate).orElse(null));
    }

    private static YearMonth monthOf(LocalDateTime date) {
        return date == null ? null : YearMonth.from(date);
    }

    public CourseEnrollmentDetailView readDetailOfStudent(Long id, Long studentId) {
        CourseEnrollment enrollment = courseEnrollmentRepository.findById(id)
                .filter(found -> found.getStudent().getId().equals(studentId))
                .orElseThrow(() -> new CourseEnrollmentNotFoundException(id));
        return new CourseEnrollmentDetailView(
                enrollment.getId(), enrollment.getCourse().getId(), enrollment.getCourse().getName(),
                enrollment.getStatus() == null ? null : enrollment.getStatus().name(),
                enrollment.getEnrollmentDate(), enrollment.getCompletionDate(),
                enrollment.isSeatHeld() ? enrollment.getSeatHeldUntil() : null);
    }

    public EnrollmentBillingView requireBillingViewById(Long id) {
        CourseEnrollment enrollment = requireById(id);
        return new EnrollmentBillingView(enrollment.getId(), enrollment.getStudent().getId(), null, enrollment.getCourse().getId(), null,
                null, enrollment.getStatus(), enrollment.getWithdrawalEffectiveDate(), enrollment.getWithdrawalRegisteredOn());
    }

    public List<CourseEnrollmentEndView> findEndViewsByIds(Collection<Long> ids) {
        return courseEnrollmentRepository.findAllById(ids).stream()
                .map(enrollment -> new CourseEnrollmentEndView(enrollment.getId(), enrollment.getStatus(), endDateOf(enrollment)))
                .toList();
    }

    public List<Long> findIdsByEditionId(Long editionId) {
        return courseEnrollmentRepository.findIdsByEditionId(editionId);
    }

    public List<Long> findIdsByStudentId(Long studentId) {
        return courseEnrollmentRepository.findByStudentId(studentId).stream().map(CourseEnrollment::getId).toList();
    }

    public Optional<CourseEnrollment> findById(Long id) {
        return courseEnrollmentRepository.findById(id);
    }

    public List<CourseEnrollment> findByStudent(Long studentId) {
        return courseEnrollmentRepository.findByStudentId(studentId);
    }

    public List<CourseEnrollment> findAllWithStudentAndCourseByIds(Collection<Long> ids) {
        return courseEnrollmentRepository.findAllWithStudentAndCourseByIdIn(ids);
    }

    public List<Long> findDistinctStudentIdsByStatusIn(Collection<EnrollmentStatus> statuses) {
        return courseEnrollmentRepository.findDistinctStudentIdsByStatusIn(statuses);
    }
}

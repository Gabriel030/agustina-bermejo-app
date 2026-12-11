package com.red_escuela.backend.enrollment.api;

import com.red_escuela.backend.academicstructure.entity.Course;
import com.red_escuela.backend.academicstructure.entity.Term;
import com.red_escuela.backend.enrollment.entity.CourseEnrollment;
import com.red_escuela.backend.enrollment.entity.EnrollmentStatus;
import com.red_escuela.backend.enrollment.api.CourseEnrollmentNotFoundException;
import com.red_escuela.backend.enrollment.repository.CourseEnrollmentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.YearMonth;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Component
@Transactional(readOnly = true)
public class CourseEnrollmentFinder {

    private final CourseEnrollmentRepository courseEnrollmentRepository;

    public CourseEnrollmentFinder(CourseEnrollmentRepository courseEnrollmentRepository) {
        this.courseEnrollmentRepository = courseEnrollmentRepository;
    }

    public CourseEnrollment requireById(Long id) {
        return courseEnrollmentRepository.findById(id).orElseThrow(() -> new CourseEnrollmentNotFoundException(id));
    }

    public CourseEnrollmentBilling requireBilling(Long id) {
        CourseEnrollment enrollment = requireById(id);
        Course course = enrollment.getCourse();
        Term term = course.getTerm();
        return new CourseEnrollmentBilling(enrollment.getId(), enrollment.getStudent().getId(), course.getId(), course.getCurrency(),
                enrollment.getStatus(), course.getDurationMonths(), monthOf(term.getStartDate()), monthOf(term.getEndDate()),
                enrollment.getEnrollmentDate() == null ? null : enrollment.getEnrollmentDate().toLocalDate());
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
                enrollment.getEnrollmentDate(), enrollment.getCompletionDate());
    }

    public EnrollmentBillingView requireBillingViewById(Long id) {
        CourseEnrollment enrollment = requireById(id);
        return new EnrollmentBillingView(enrollment.getId(), enrollment.getStudent().getId(), null, enrollment.getCourse().getId(), null,
                null, enrollment.getStatus(), enrollment.getWithdrawalEffectiveDate(), enrollment.getWithdrawalRegisteredOn());
    }

    public List<CourseEnrollmentEndView> findEndViewsByIds(Collection<Long> ids) {
        return courseEnrollmentRepository.findAllById(ids).stream()
                .map(enrollment -> new CourseEnrollmentEndView(enrollment.getId(), enrollment.getStatus(),
                        Optional.ofNullable(enrollment.getCourse().getTerm().getEndDate()).map(LocalDateTime::toLocalDate).orElse(null)))
                .toList();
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
